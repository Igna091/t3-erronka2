const router = require('express').Router();
const { beneficiaries, users, sequelize } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');
const positiveInteger = require('../../positiveInteger');

router.post('/', validateUserToken, async (req, res) => {
    const beneficiary = positiveInteger(req.body?.account_number);
    if (!beneficiary || beneficiary === req.account_number) return respond(res, status.BAD_INPUT);
    const where = { account_number: req.account_number, beneficiary_account_number: beneficiary };
    const created = await sequelize.transaction(async (transaction) => {
        const owner = await users.findByPk(req.userId, { transaction, lock: transaction.LOCK.UPDATE });
        if (!owner || await beneficiaries.findOne({ where, transaction })) return false;
        await beneficiaries.create(where, { transaction });
        return true;
    });
    return created ? respond(res, status.SUCCESS) :
        respond(res, status.BAD_INPUT, { message: 'Beneficiary could not be added' });
});
module.exports = router;
