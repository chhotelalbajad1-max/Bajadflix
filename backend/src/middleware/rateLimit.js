'use strict';

const config = require('../config');

function createRateLimiter({ windowMs, maxRequests, message, keyGenerator }) {
  const buckets = new Map();

  // Periodic cleanup prevents unbounded memory growth under rotating IPs.
  const cleanupTimer = setInterval(() => {
    const cutoff = Date.now() - windowMs;
    for (const [key, timestamps] of buckets.entries()) {
      const active = timestamps.filter((ts) => ts > cutoff);
      if (active.length === 0) {
        buckets.delete(key);
      } else {
        buckets.set(key, active);
      }
    }
  }, Math.max(60 * 1000, windowMs));
  if (cleanupTimer.unref) cleanupTimer.unref();

  return function rateLimitMiddleware(req, res, next) {
    const key = keyGenerator ? keyGenerator(req) : req.ip || 'unknown';
    const now = Date.now();
    const windowStart = now - windowMs;

    const hits = (buckets.get(key) || []).filter((ts) => ts > windowStart);
    if (hits.length >= maxRequests) {
      const retryAfterSec = Math.max(1, Math.ceil((hits[0] + windowMs - now) / 1000));
      res.setHeader('Retry-After', String(retryAfterSec));
      res.setHeader('X-RateLimit-Limit', String(maxRequests));
      res.setHeader('X-RateLimit-Remaining', '0');
      return res.status(429).json({ error: message });
    }

    hits.push(now);
    buckets.set(key, hits);
    res.setHeader('X-RateLimit-Limit', String(maxRequests));
    res.setHeader('X-RateLimit-Remaining', String(Math.max(0, maxRequests - hits.length)));
    return next();
  };
}

const authRateLimiter = createRateLimiter({
  windowMs: config.rateLimitWindowMs,
  maxRequests: config.rateLimitMax,
  message: 'Too many authentication attempts. Please try again later.',
  keyGenerator: (req) => `ip:${req.ip || 'unknown'}`,
});

const tmdbRateLimiter = createRateLimiter({
  windowMs: config.tmdbRateLimitWindowMs,
  maxRequests: config.tmdbRateLimitMax,
  message: 'Too many metadata requests. Please slow down and try again shortly.',
  keyGenerator: (req) =>
    req.user && req.user.id ? `user:${req.user.id}` : `ip:${req.ip || 'unknown'}`,
});

module.exports = { createRateLimiter, authRateLimiter, tmdbRateLimiter };
