const router = require('express').Router();
const { beneficiaries } = require('../../../models');
const { validateAdminToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');

router.post('/', validateAdminToken, async (_req, res) => {
    const pending = await beneficiaries.findAll({
        where: { approved: false }, attributes: ['account_number', 'beneficiary_account_number', 'id']
    });
    return respond(res, status.SUCCESS, pending);
});
module.exports = router;
