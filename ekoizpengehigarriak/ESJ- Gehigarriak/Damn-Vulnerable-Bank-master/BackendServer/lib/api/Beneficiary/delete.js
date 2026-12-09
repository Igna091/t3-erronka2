const router = require('express').Router();
const { beneficiaries } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');
const positiveInteger = require('../../positiveInteger');

router.post('/', validateUserToken, async (req, res) => {
    const beneficiary = positiveInteger(req.body?.account_number);
    if (!beneficiary) return respond(res, status.BAD_INPUT);
    await beneficiaries.destroy({
        where: { account_number: req.account_number, beneficiary_account_number: beneficiary }
    });
    return respond(res, status.SUCCESS);
});
module.exports = router;
