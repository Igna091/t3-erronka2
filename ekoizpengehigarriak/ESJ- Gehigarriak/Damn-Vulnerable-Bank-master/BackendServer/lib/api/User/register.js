const router = require('express').Router();
const { randomInt } = require('node:crypto');
const { rateLimit } = require('express-rate-limit');
const { users, Sequelize } = require('../../../models');
const respond = require('../../Response');
const status = require('../../statusCodes');
const { validPassword, hashPassword } = require('../../passwords');

const throttle = rateLimit({
    windowMs: 15 * 60 * 1000, limit: 10, standardHeaders: 'draft-8', legacyHeaders: false,
    handler: (_req, res) => respond(res, { code: 429, message: 'Too many attempts' })
});

router.post('/', throttle, async (req, res) => {
    const { username, password } = req.body ?? {};
    if (typeof username !== 'string' || username !== username.trim() || !username.length ||
        username.length > 100 || !validPassword(password)) {
        return respond(res, status.BAD_INPUT, { message: 'Enter a username and a password of at least 12 characters' });
    }
    const hash = await hashPassword(password);
    for (let attempt = 0; attempt < 5; attempt++) {
        try {
            await users.create({ username, password: hash, account_number: randomInt(100000, 1000000) });
            return respond(res, status.SUCCESS);
        } catch (error) {
            if (!(error instanceof Sequelize.UniqueConstraintError)) throw error;
            if (await users.findOne({ where: { username }, attributes: ['id'] })) {
                return respond(res, status.BAD_INPUT, { message: 'Username already taken' });
            }
        }
    }
    return respond(res, status.SERVER_ERROR);
});

module.exports = router;
