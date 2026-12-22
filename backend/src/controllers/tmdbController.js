'use strict';

const tmdbProxyService = require('../services/tmdbProxyService');

const LANG_REGEX = /^[a-z]{2}(?:-[A-Z]{2})?$/;
const ID_REGEX = /^\d{1,10}$/;

function parseLanguage(raw) {
  if (typeof raw !== 'string') return 'en-US';
  const trimmed = raw.trim();
  return LANG_REGEX.test(trimmed) ? trimmed : 'en-US';
}

function parsePage(raw) {
  const num = Number(raw);
  if (!Number.isInteger(num) || num < 1) return 1;
  return Math.min(num, 20);
}

function sendProxyJson(res, payload, cacheHit, maxAgeSec) {
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Cache-Control', `private, max-age=${maxAgeSec}`);
  res.setHeader('X-Proxy-Cache', cacheHit ? 'HIT' : 'MISS');
  return res.json(payload);
}

async function getTrending(req, res, next) {
  try {
    const rawType = typeof req.query.type === 'string' ? req.query.type.trim().toLowerCase() : 'movie';
    if (rawType !== 'movie' && rawType !== 'tv') {
      return res.status(400).json({ error: "Invalid type parameter. Expected 'movie' or 'tv'." });
    }
    const page = parsePage(req.query.page);
    const language = parseLanguage(req.query.language);
    const { data, cacheHit } = await tmdbProxyService.getTrending({ type: rawType, page, language });
    return sendProxyJson(res, data, cacheHit, 300);
  } catch (err) {
    return next(err);
  }
}

async function search(req, res, next) {
  try {
    const rawQuery = typeof req.query.q === 'string' ? req.query.q.trim() : '';
    if (rawQuery.length < 2 || rawQuery.length > 100) {
      return res.status(400).json({ error: 'Query parameter q must be between 2 and 100 characters.' });
    }
    const page = parsePage(req.query.page);
    const language = parseLanguage(req.query.language);
    const { data, cacheHit } = await tmdbProxyService.searchMulti({ query: rawQuery, page, language });
    return sendProxyJson(res, data, cacheHit, 60);
  } catch (err) {
    return next(err);
  }
}

function makeDetailHandler(type) {
  return async function getDetail(req, res, next) {
    try {
      const id = String(req.params.id || '').trim();
      if (!ID_REGEX.test(id)) {
        return res.status(400).json({ error: 'Invalid numeric TMDB id.' });
      }
      const language = parseLanguage(req.query.language);
      const { data, cacheHit } = await tmdbProxyService.getTitleDetail({ type, id, language });
      return sendProxyJson(res, data, cacheHit, 300);
    } catch (err) {
      return next(err);
    }
  };
}

module.exports = {
  getTrending,
  search,
  getMovieDetail: makeDetailHandler('movie'),
  getTvDetail: makeDetailHandler('tv'),
};
