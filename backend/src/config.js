'use strict';

const path = require('path');
const crypto = require('crypto');
require('dotenv').config();

const rawSecret = process.env.JWT_SECRET && process.env.JWT_SECRET.trim();
const jwtSecret = rawSecret || crypto.randomBytes(32).toString('hex');

if (!rawSecret) {
  console.warn('[config] JWT_SECRET unset — generated ephemeral secret for this process only.');
}

const config = {
  port: Number(process.env.PORT || 4000),
  mediaRoot: path.resolve(process.env.MEDIA_ROOT || path.join(__dirname, '..', 'media')),
  dbPath: path.resolve(process.env.DB_PATH || path.join(__dirname, '..', 'data', 'bajad-flix.json')),
  jwtSecret,
  corsOrigins: (process.env.CORS_ORIGINS || 'http://localhost:3000')
    .split(',')
    .map((o) => o.trim())
    .filter(Boolean),
  rateLimitMax: Number(process.env.RATE_LIMIT_MAX || 20),
  rateLimitWindowMs: Number(process.env.RATE_LIMIT_WINDOW_MS || 15 * 60 * 1000),
  trustProxy: Number(process.env.TRUST_PROXY || 1),
  tmdbApiKey: (process.env.TMDB_API_KEY || '').trim(),
  firebaseProjectId: (process.env.FIREBASE_PROJECT_ID || '').trim(),
  tmdbRateLimitMax: Math.max(1, Number(process.env.TMDB_RATE_LIMIT_MAX || 60)),
  tmdbRateLimitWindowMs: Math.max(1000, Number(process.env.TMDB_RATE_LIMIT_WINDOW_MS || 60 * 1000)),
  tmdbCacheTtlMs: Math.max(0, Number(process.env.TMDB_CACHE_TTL_MS || 5 * 60 * 1000)),
};

module.exports = config;

