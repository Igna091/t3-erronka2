const { users } = require('../models');
const respond = require('../lib/Response');
const status = require('../lib/statusCodes');
const { readToken, passwordVersion } = require('../lib/session');

async function validateUserToken(req, res, next) {
    const bearer = /^Bearer ([^\s]+)$/i.exec(req.get('Authorization') || '');
    if (!bearer) return respond(res, status.NOT_AUTHORIZED);

    let claims;
    try {
        claims = readToken(bearer[1]);
    } catch {
        return respond(res, status.INVALID_TOKEN);
    }

    const id = Number(claims.sub);
    if (!Number.isSafeInteger(id) || id <= 0) return respond(res, status.INVALID_TOKEN);
    const user = await users.findByPk(id, {
        attributes: ['id', 'account_number', 'is_admin', 'password']
    });
    if (!user || claims.version !== passwordVersion(user.password)) {
        return respond(res, status.INVALID_TOKEN);
    }

    req.account_number = user.account_number;
    req.userId = user.id;
    req.isAdmin = user.is_admin;
    next();
}

function requireAdmin(req, res, next) {
    if (!req.isAdmin) return respond(res, status.FORBIDDEN);
    next();
}

module.exports = { validateUserToken, validateAdminToken: [validateUserToken, requireAdmin] };
