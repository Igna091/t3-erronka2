const router = require('express').Router();
const { beneficiaries } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');

router.post('/', validateUserToken, async (req, res) => {
    const rows = await beneficiaries.findAll({
        where: { account_number: req.account_number }, attributes: ['beneficiary_account_number', 'approved']
    });
    return respond(res, status.SUCCESS, rows);
});
module.exports = router;
