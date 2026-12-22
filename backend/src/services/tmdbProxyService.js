'use strict';

const config = require('../config');

const TMDB_ORIGIN = 'https://api.themoviedb.org/3';
const MAX_CACHE_ENTRIES = 200;
const responseCache = new Map();

function isBearerJwt(key) {
  return key.startsWith('eyJ') && key.split('.').length >= 3;
}

function getCached(cacheKey) {
  if (config.tmdbCacheTtlMs <= 0) return null;
  const entry = responseCache.get(cacheKey);
  if (!entry) return null;
  if (entry.expiresAt <= Date.now()) {
    responseCache.delete(cacheKey);
    return null;
  }
  return entry.data;
}

function setCached(cacheKey, data, ttlMs) {
  if (ttlMs <= 0) return;
  if (responseCache.size >= MAX_CACHE_ENTRIES) {
    const oldestKey = responseCache.keys().next().value;
    if (oldestKey !== undefined) responseCache.delete(oldestKey);
  }
  responseCache.set(cacheKey, {
    data,
    expiresAt: Date.now() + ttlMs,
  });
}

function buildSafeUpstreamUrl(pathname, params) {
  // Strict allowlist: pathname is always server-constructed (never user-supplied).
  const url = new URL(`${TMDB_ORIGIN}${pathname}`);
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      url.searchParams.set(k, String(v));
    }
  });
  return url;
}

async function fetchTmdb(pathname, params = {}, ttlMs = config.tmdbCacheTtlMs) {
  const apiKey = config.tmdbApiKey;
  if (!apiKey) {
    const err = new Error('TMDB proxy is not configured on this server.');
    err.statusCode = 503;
    throw err;
  }

  const cacheKey = `${pathname}?${new URLSearchParams(
    Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== '')
  ).toString()}`;
  const cached = getCached(cacheKey);
  if (cached !== null) {
    return { data: cached, cacheHit: true };
  }

  const url = buildSafeUpstreamUrl(pathname, params);
  const headers = { Accept: 'application/json' };

  if (isBearerJwt(apiKey)) {
    headers.Authorization = `Bearer ${apiKey}`;
  } else {
    url.searchParams.set('api_key', apiKey);
  }

  let response;
  try {
    response = await fetch(url.toString(), {
      method: 'GET',
      headers,
      signal: AbortSignal.timeout(8000),
    });
  } catch (networkErr) {
    const err = new Error('Upstream metadata service temporarily unavailable.');
    err.statusCode = networkErr.name === 'TimeoutError' ? 504 : 502;
    throw err;
  }

  if (!response.ok) {
    // Never forward upstream raw error body or URL containing api_key.
    const err = new Error(
      response.status === 404
        ? 'Requested title was not found.'
        : 'Upstream metadata service returned an error.'
    );
    err.statusCode = response.status === 404 ? 404 : response.status === 429 ? 429 : 502;
    throw err;
  }

  const data = await response.json();
  setCached(cacheKey, data, ttlMs);
  return { data, cacheHit: false };
}

async function getTrending({ type, page, language }) {
  return fetchTmdb(`/trending/${type}/week`, { page, language }, config.tmdbCacheTtlMs);
}

async function searchMulti({ query, page, language }) {
  return fetchTmdb(
    '/search/multi',
    { query, include_adult: 'false', page, language },
    Math.min(config.tmdbCacheTtlMs, 60 * 1000)
  );
}

async function getTitleDetail({ type, id, language }) {
  return fetchTmdb(`/${type}/${id}`, { append_to_response: 'credits', language }, config.tmdbCacheTtlMs);
}

module.exports = {
  getTrending,
  searchMulti,
  getTitleDetail,
};
