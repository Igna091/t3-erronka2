const express = require('express');
const app = express();
const respond = require('./lib/Response');
const status = require('./lib/statusCodes');

app.disable('x-powered-by');
app.use((_req, res, next) => {
    res.set({ 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' });
    if (_req.secure) res.set('Strict-Transport-Security', 'max-age=31536000');
    next();
});
app.use(express.json({ limit: '8kb' }));
app.use('/api', require('./routes/index'));
app.use((_req, res) => respond(res, status.NOT_FOUND));
app.use((error, _req, res, next) => {
    if (res.headersSent) return next(error);
    if (error.type === 'entity.parse.failed') return respond(res, status.BAD_INPUT);
    if (error.type === 'entity.too.large') return respond(res, { code: 413, message: 'Request too large' });
    console.error('Request failed:', error.name);
    return respond(res, status.SERVER_ERROR);
});
module.exports = app;
