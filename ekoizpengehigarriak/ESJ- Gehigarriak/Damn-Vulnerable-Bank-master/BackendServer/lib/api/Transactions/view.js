const router = require('express').Router();
const { transactions, Sequelize: { Op } } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');

router.post('/', validateUserToken, async (req, res) => {
    const account = req.account_number;
    const rows = await transactions.findAll({
        where: { [Op.or]: [{ from_account: account }, { to_account: account }] },
        attributes: ['from_account', 'to_account', 'amount']
    });
    return respond(res, status.SUCCESS, rows);
});
module.exports = router;
