const router = require('express').Router();
const { rateLimit } = require('express-rate-limit');
const { users } = require('../../../models');
const respond = require('../../Response');
const status = require('../../statusCodes');
const { verifyPassword } = require('../../passwords');
const { issueToken } = require('../../session');

const throttle = rateLimit({
    windowMs: 15 * 60 * 1000, limit: 15, standardHeaders: 'draft-8', legacyHeaders: false,
    handler: (_req, res) => respond(res, { code: 429, message: 'Too many attempts' })
});

router.post('/', throttle, async (req, res) => {
    const { username, password } = req.body ?? {};
    if (typeof username !== 'string' || !username.length || username.length > 100 ||
        typeof password !== 'string' || Buffer.byteLength(password) > 256) {
        return respond(res, status.INVALID_CREDENTIALS);
    }
    const user = await users.findOne({ where: { username } });
    if (!await verifyPassword(password, user?.password)) {
        return respond(res, status.INVALID_CREDENTIALS);
    }
    return respond(res, status.SUCCESS, { accessToken: issueToken(user), isAdmin: Boolean(user.is_admin) });
});

module.exports = router;
