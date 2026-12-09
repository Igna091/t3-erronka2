const assert = require('node:assert/strict');
const { randomBytes } = require('node:crypto');
const { after, before, test } = require('node:test');
const { once } = require('node:events');

Object.assign(process.env, {
    BANK_JWT_SECRET: randomBytes(32).toString('hex'),
    DB_HOST: '127.0.0.1', DB_USER: 'unit', DB_PASSWORD: 'unit-only', DB_NAME: 'unit'
});

const app = require('../app');
const models = require('../models');
const { hashPassword, verifyPassword } = require('../lib/passwords');
const { issueToken, readToken } = require('../lib/session');
let server;
let origin;
let user;

before(async () => {
    user = { id: 7, account_number: 123456, password: await hashPassword('test-password-only'), is_admin: false };
    server = app.listen(0, '127.0.0.1');
    await once(server, 'listening');
    origin = `http://127.0.0.1:${server.address().port}`;
});

after(async () => {
    if (server) await new Promise(resolve => server.close(resolve));
    await models.sequelize.close();
});

function post(path, token, body) {
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers.Authorization = `Bearer ${token}`;
    return fetch(origin + '/api' + path, { method: 'POST', headers, body: JSON.stringify(body) });
}

test('rejects unauthenticated requests without returning cached data or internals', async () => {
    const response = await post('/balance/view');
    assert.equal(response.status, 401);
    assert.equal(response.headers.get('cache-control'), 'no-store');
    assert.deepEqual((await response.json()).data, { message: 'Not authorized' });
});

test('enforces administrator authorization from the database', async (t) => {
    t.mock.method(models.users, 'findByPk', async () => user);
    const pending = t.mock.method(models.beneficiaries, 'findAll', async () => []);
    const token = issueToken(user);
    assert.equal((await post('/beneficiary/pending', token)).status, 403);
    assert.equal(pending.mock.callCount(), 0);

    user.is_admin = true;
    try {
        assert.equal((await post('/beneficiary/pending', token)).status, 200);
        assert.equal(pending.mock.callCount(), 1);
    } finally {
        user.is_admin = false;
    }
});

test('reads only the authenticated account and rejects old sessions after a password change', async (t) => {
    t.mock.method(models.users, 'findByPk', async () => user);
    const lookup = t.mock.method(models.transactions, 'findAll', async () => []);
    const token = issueToken(user);
    assert.equal((await post('/transactions/view', token, { account_number: 999999 })).status, 200);
    const filter = lookup.mock.calls[0].arguments[0].where[models.Sequelize.Op.or];
    assert.deepEqual(filter, [{ from_account: user.account_number }, { to_account: user.account_number }]);

    const previous = user.password;
    user.password = await hashPassword('updated-password-only');
    try {
        assert.equal((await post('/transactions/view', token)).status, 401);
        assert.equal(lookup.mock.callCount(), 1);
    } finally {
        user.password = previous;
    }
});

test('validates payment fields before opening a database transaction', async (t) => {
    t.mock.method(models.users, 'findByPk', async () => user);
    const transaction = t.mock.method(models.sequelize, 'transaction', async () => null);
    const token = issueToken(user);
    for (const amount of [0, -1, 0.5, 'ten', 2147483648, { value: 10 }]) {
        assert.equal((await post('/balance/transfer', token, { to_account: 456789, amount })).status, 400);
    }
    assert.equal(transaction.mock.callCount(), 0);
});

test('stores salted hashes and gives issued sessions a 15-minute life', async () => {
    assert(await verifyPassword('test-password-only', user.password));
    assert(!await verifyPassword('wrong-password', user.password));
    assert(!await verifyPassword('test-password-only', 'test-password-only'));
    assert.notEqual(await hashPassword('test-password-only'), user.password);
    const claims = readToken(issueToken(user));
    assert.equal(claims.exp - claims.iat, 900);
});
