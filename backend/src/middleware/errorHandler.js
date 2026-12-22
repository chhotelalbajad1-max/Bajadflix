'use strict';

function redactUrl(rawUrl) {
  return String(rawUrl || '').replace(/([?&](?:api_key|key|token|access_token)=)[^&]+/gi, '$1[REDACTED]');
}

function requestLogger(req, res, next) {
  const start = Date.now();
  res.on('finish', () => {
    const ms = Date.now() - start;
    console.log(`[http] ${req.method} ${redactUrl(req.originalUrl)} -> ${res.statusCode} (${ms}ms)`);
  });
  next();
}

function errorHandler(err, _req, res, _next) {
  const status = err.statusCode || 500;
  console.error('[error]', err.message);
  res.status(status).json({
    error: status >= 500 ? 'Internal server error' : err.message,
  });
}

module.exports = { requestLogger, errorHandler };
