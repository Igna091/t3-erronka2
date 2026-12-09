const router = require('express').Router();
const { sequelize } = require('../../../models');
const respond = require('../../Response');
const status = require('../../statusCodes');

router.get('/', async (_req, res) => {
    await sequelize.authenticate();
    return respond(res, status.SUCCESS);
});
module.exports = router;
