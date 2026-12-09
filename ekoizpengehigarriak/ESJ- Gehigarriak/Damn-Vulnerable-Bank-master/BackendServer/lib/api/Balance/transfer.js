const router = require('express').Router();
const { sequelize, users, beneficiaries, transactions, Sequelize } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');
const positiveInteger = require('../../positiveInteger');

router.post('/', validateUserToken, async (req, res) => {
    const from = req.account_number;
    const to = positiveInteger(req.body?.to_account);
    const amount = positiveInteger(req.body?.amount);
    if (!to || !amount || from === to) return respond(res, status.BAD_INPUT);

    const issue = await sequelize.transaction(async (transaction) => {
        const locked = new Map();
        for (const account_number of [from, to].sort((a, b) => a - b)) {
            const user = await users.findOne({
                where: { account_number }, attributes: ['id', 'balance'], transaction, lock: transaction.LOCK.UPDATE
            });
            if (user) locked.set(account_number, user);
        }

        const sender = locked.get(from);
        const receiver = locked.get(to);
        const beneficiary = await beneficiaries.findOne({
            where: { account_number: from, beneficiary_account_number: to, approved: true },
            transaction, lock: transaction.LOCK.UPDATE
        });
        if (!sender || !receiver || !beneficiary) return 'Receiver must be an approved beneficiary';
        if (sender.balance < amount) return 'Insufficient balance';
        if (receiver.balance + amount > 2147483647) return 'Balance limit exceeded';

        // Bind both the final values and IDs. No user-controlled text becomes SQL.
        await sequelize.query('UPDATE users SET balance = $balance WHERE id = $id', {
            bind: { balance: sender.balance - amount, id: sender.id },
            type: Sequelize.QueryTypes.UPDATE,
            transaction
        });
        await receiver.update({ balance: receiver.balance + amount }, { transaction });
        await transactions.create({ from_account: from, to_account: to, amount }, { transaction });
        return null;
    });

    return issue ? respond(res, status.BAD_INPUT, { message: issue }) : respond(res, status.SUCCESS);
});

module.exports = router;
