const { createHmac } = require('node:crypto');
const jwt = require('jsonwebtoken');

const secret = process.env.BANK_JWT_SECRET;
if (!secret || !/^[a-f0-9]{64}$/i.test(secret)) {
    throw new Error('BANK_JWT_SECRET must contain 32 random bytes encoded as hex.');
}
const key = Buffer.from(secret, 'hex');
const issuer = 'dvba-api';
const audience = 'dvba-android';

function passwordVersion(passwordHash) {
    return createHmac('sha256', key).update('password-version:').update(passwordHash).digest('hex');
}

function issueToken(user) {
    return jwt.sign({ version: passwordVersion(user.password) }, key, {
        algorithm: 'HS256', issuer, audience, subject: String(user.id), expiresIn: '15m'
    });
}

function readToken(token) {
    return jwt.verify(token, key, { algorithms: ['HS256'], issuer, audience, maxAge: '15m' });
}

module.exports = { issueToken, readToken, passwordVersion };
