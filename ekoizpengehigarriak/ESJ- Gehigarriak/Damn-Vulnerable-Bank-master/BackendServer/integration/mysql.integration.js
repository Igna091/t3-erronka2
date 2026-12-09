const assert = require('node:assert/strict');
const { randomBytes } = require('node:crypto');
const { once } = require('node:events');
const { test } = require('node:test');

const app = require('../app');
const { users, beneficiaries, transactions, sequelize, Sequelize } = require('../models');
const { hashPassword } = require('../lib/passwords');

test('executes all three SQL forms and commits only one concurrent transfer', async () => {
    const suffix = randomBytes(8).toString('hex');
    const password = await hashPassword('integration-password-only');
    const created = [];
    let server;
    const accountNumbers = [];
    const registeredUsername = `registered-${suffix}`;
    try {
        const [grantRows] = await sequelize.query('SHOW GRANTS');
        const grants = grantRows.map(row => Object.values(row)[0]);
        assert.equal(grants.length, 2);
        assert(grants.some(grant => grant.startsWith('GRANT SELECT, INSERT, UPDATE, DELETE ON ')));
        assert(grants.some(grant => grant.startsWith('GRANT USAGE ON *.*')));
        for (const balance of [100, 10]) {
            const account = 1000000000 + randomBytes(4).readUInt32BE() % 1000000000;
            const user = await users.create({ username: `test-${suffix}-${balance}`, password,
                account_number: account, balance });
            created.push(user);
            accountNumbers.push(account);
        }
        const [sender, receiver] = created;
        await beneficiaries.create({
            account_number: sender.account_number,
            beneficiary_account_number: receiver.account_number,
            approved: true
        });
        // Compare equivalent UPDATE statements on disposable records.
        await users.update({ balance: 101 }, { where: { id: sender.id } });
        assert.equal((await sender.reload()).balance, 101);
        await sequelize.query('UPDATE users SET balance = :balance WHERE id = :id', {
            replacements: { balance: 102, id: sender.id }, type: Sequelize.QueryTypes.UPDATE
        });
        assert.equal((await sender.reload()).balance, 102);
        await sequelize.query('UPDATE users SET balance = $balance WHERE id = $id', {
            bind: { balance: 100, id: sender.id }, type: Sequelize.QueryTypes.UPDATE
        });
        assert.equal((await sender.reload()).balance, 100);

        server = app.listen(0, '127.0.0.1');
        await once(server, 'listening');
        const origin = `http://127.0.0.1:${server.address().port}`;
        const post = (path, body, token) => {
            const headers = { 'Content-Type': 'application/json' };
            if (token) headers.Authorization = `Bearer ${token}`;
            return fetch(origin + '/api' + path, { method: 'POST', headers, body: JSON.stringify(body) });
        };
        const registered = await post('/user/register', {
            username: registeredUsername, password: 'registration-password-only'
        });
        assert.equal(registered.status, 200);
        const login = await post('/user/login', {
            username: sender.username, password: 'integration-password-only'
        });
        assert.equal(login.status, 200);
        const { accessToken: token } = (await login.json()).data;
        const transfer = () => post('/balance/transfer', { to_account: receiver.account_number, amount: 80 }, token);
        const responses = await Promise.all([transfer(), transfer()]);
        assert.deepEqual(responses.map(response => response.status).sort(), [200, 400]);
        assert.equal((await sender.reload()).balance, 20);
        assert.equal((await receiver.reload()).balance, 90);
        assert.equal(await transactions.count({ where: { from_account: sender.account_number } }), 1);

        const pdf = await fetch(origin + '/api/transactions/download', {
            method: 'POST', headers: { Authorization: `Bearer ${token}` }
        });
        assert.equal(pdf.status, 200);
        assert.equal(pdf.headers.get('content-type'), 'application/pdf');
        assert.equal(Buffer.from(await pdf.arrayBuffer()).subarray(0, 5).toString(), '%PDF-');
        const passwordChange = await post('/user/change-password', {
            password: 'integration-password-only', new_password: 'integration-new-password-only'
        }, token);
        assert.equal(passwordChange.status, 200);
        assert.equal((await post('/balance/view', undefined, token)).status, 401);
    } finally {
        if (server) await new Promise(resolve => server.close(resolve));
        if (accountNumbers.length) {
            await transactions.destroy({ where: { from_account: accountNumbers } });
            await beneficiaries.destroy({ where: { account_number: accountNumbers } });
            await users.destroy({ where: { account_number: accountNumbers } });
        }
        await users.destroy({ where: { username: registeredUsername } });
        await sequelize.close();
    }
});
