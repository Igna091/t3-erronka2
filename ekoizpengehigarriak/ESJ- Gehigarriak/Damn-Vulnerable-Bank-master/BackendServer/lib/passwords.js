const { randomBytes, scrypt, timingSafeEqual } = require('node:crypto');
const { promisify } = require('node:util');

const derive = promisify(scrypt);
const options = { N: 32768, r: 8, p: 3, maxmem: 64 * 1024 * 1024 };
const encoding = /^scrypt\$([a-f0-9]{32})\$([a-f0-9]{128})$/;

function validPassword(value) {
    return typeof value === 'string' && value.length >= 12 && Buffer.byteLength(value) <= 256;
}

async function hashPassword(password) {
    const salt = randomBytes(16);
    const hash = await derive(password, salt, 64, options);
    return `scrypt$${salt.toString('hex')}$${hash.toString('hex')}`;
}

async function verifyPassword(password, stored) {
    const match = typeof stored === 'string' && encoding.exec(stored);
    const salt = match ? Buffer.from(match[1], 'hex') : Buffer.alloc(16);
    const actual = await derive(password, salt, 64, options);
    return Boolean(match && timingSafeEqual(actual, Buffer.from(match[2], 'hex')));
}

module.exports = { validPassword, hashPassword, verifyPassword, encoding };
