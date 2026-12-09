const router = require('express').Router();
const { users } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');

router.post('/', validateUserToken, async (req, res) => {
    const user = await users.findByPk(req.userId, {
        attributes: ['balance', 'account_number', 'username', 'is_admin']
    });
    return user ? respond(res, status.SUCCESS, user) : respond(res, status.NOT_AUTHORIZED);
});
module.exports = router;
