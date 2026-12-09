const router = require('express').Router();
const { beneficiaries, users } = require('../../../models');
const { validateAdminToken } = require('../../../middlewares/validateToken');
const respond = require('../../Response');
const status = require('../../statusCodes');
const positiveInteger = require('../../positiveInteger');

router.post('/', validateAdminToken, async (req, res) => {
    const id = positiveInteger(req.body?.id);
    if (!id) return respond(res, status.BAD_INPUT);
    const pending = await beneficiaries.findOne({ where: { id, approved: false } });
    if (!pending || !await users.findOne({ where: { account_number: pending.beneficiary_account_number } })) {
        return respond(res, status.BAD_INPUT, { message: 'Pending beneficiary or account unavailable' });
    }
    const [updated] = await beneficiaries.update({ approved: true }, { where: { id, approved: false } });
    return updated ? respond(res, status.SUCCESS) : respond(res, status.BAD_INPUT);
});
module.exports = router;
