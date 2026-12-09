module.exports = function respond(res, status, data = { message: status.message }) {
    return res.status(status.code).json({ status, data });
};
