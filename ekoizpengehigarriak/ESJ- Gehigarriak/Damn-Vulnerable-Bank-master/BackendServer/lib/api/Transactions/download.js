const router = require('express').Router();
const PDFDocument = require('pdfkit');
const { transactions, Sequelize: { Op } } = require('../../../models');
const { validateUserToken } = require('../../../middlewares/validateToken');

router.post('/', validateUserToken, async (req, res) => {
    const account = req.account_number;
    const records = await transactions.findAll({
        where: { [Op.or]: [{ from_account: account }, { to_account: account }] },
        attributes: ['from_account', 'to_account', 'amount'], order: [['id', 'DESC']], limit: 1000
    });

    res.type('application/pdf').attachment('transactions.pdf');
    const pdf = new PDFDocument();
    pdf.on('error', (error) => res.destroy(error));
    res.on('close', () => pdf.destroy());
    pdf.pipe(res);
    pdf.fontSize(18).text(`Transactions for account ${account}`);
    pdf.moveDown().fontSize(12).text('Most recent 1,000 transactions');
    for (const row of records) {
        pdf.text(`From ${row.from_account} to ${row.to_account}: ${row.amount}`);
    }
    pdf.end();
});

module.exports = router;
