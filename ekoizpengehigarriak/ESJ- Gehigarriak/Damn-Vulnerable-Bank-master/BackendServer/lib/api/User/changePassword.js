const router = require('express').Router();
const { rateLimit } = require('express-rate-limit');
const { users } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');
const { validPassword, hashPassword, verifyPassword } = require('../../passwords');

const throttle = rateLimit({
    windowMs: 15 * 60 * 1000, limit: 10, standardHeaders: 'draft-8', legacyHeaders: false,
    handler: (_req, res) => respond(res, { code: 429, message: 'Too many attempts' })
});

router.post('/', throttle, validateUserToken, async (req, res) => {
    const { password, new_password: nextPassword } = req.body ?? {};
    if (typeof password !== 'string' || Buffer.byteLength(password) > 256 ||
        !validPassword(nextPassword) || password === nextPassword) {
        return respond(res, status.BAD_INPUT, { message: 'Choose a different password of at least 12 characters' });
    }
    const user = await users.findByPk(req.userId);
    if (!user || !await verifyPassword(password, user.password)) {
        return respond(res, status.BAD_INPUT, { message: 'Current password is incorrect' });
    }
    const [updated] = await users.update({ password: await hashPassword(nextPassword) }, {
        where: { id: user.id, password: user.password }
    });
    return updated ? respond(res, status.SUCCESS) : respond(res, status.INVALID_TOKEN);
});

module.exports = router;
