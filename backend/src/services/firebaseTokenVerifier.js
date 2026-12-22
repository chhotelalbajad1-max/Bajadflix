'use strict';

const crypto = require('crypto');

const GOOGLE_CERTS_URL =
  'https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com';

let certCache = {
  certs: null,
  expiresAt: 0,
};

function base64UrlToBuffer(input) {
  const padded = input.replace(/-/g, '+').replace(/_/g, '/');
  const padLen = (4 - (padded.length % 4)) % 4;
  return Buffer.from(padded + '='.repeat(padLen), 'base64');
}

function parseMaxAgeMs(cacheControl) {
  if (!cacheControl) return 60 * 60 * 1000;
  const match = cacheControl.match(/max-age=(\d+)/i);
  if (!match) return 60 * 60 * 1000;
  return Math.max(60, Number(match[1])) * 1000;
}

async function getGooglePublicCerts() {
  const now = Date.now();
  if (certCache.certs && certCache.expiresAt > now) {
    return certCache.certs;
  }

  const response = await fetch(GOOGLE_CERTS_URL, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal: AbortSignal.timeout(5000),
  });

  if (!response.ok) {
    throw new Error(`Failed to fetch Firebase signing certs (${response.status})`);
  }

  const certs = await response.json();
  const maxAgeMs = parseMaxAgeMs(response.headers.get('cache-control'));
  certCache = {
    certs,
    expiresAt: now + maxAgeMs,
  };
  return certs;
}

/**
 * Verifies a Firebase Auth ID token without extra dependencies.
 * Validates RS256 signature against Google's rotating public x509 certs,
 * issuer, audience (project ID), expiration, issued-at, and non-empty subject.
 */
async function verifyFirebaseIdToken(token, projectId) {
  if (!token || !projectId) return null;
  const parts = token.split('.');
  if (parts.length !== 3) return null;

  let header;
  let payload;
  try {
    header = JSON.parse(base64UrlToBuffer(parts[0]).toString('utf8'));
    payload = JSON.parse(base64UrlToBuffer(parts[1]).toString('utf8'));
  } catch {
    return null;
  }

  if (header.alg !== 'RS256' || typeof header.kid !== 'string' || !header.kid) {
    return null;
  }

  const nowSec = Math.floor(Date.now() / 1000);
  const expectedIssuer = `https://securetoken.google.com/${projectId}`;

  if (
    payload.iss !== expectedIssuer ||
    payload.aud !== projectId ||
    typeof payload.sub !== 'string' ||
    payload.sub.length === 0 ||
    payload.sub.length > 128 ||
    typeof payload.exp !== 'number' ||
    payload.exp <= nowSec ||
    typeof payload.iat !== 'number' ||
    payload.iat > nowSec + 300
  ) {
    return null;
  }

  let certs;
  try {
    certs = await getGooglePublicCerts();
  } catch {
    return null;
  }

  const certPem = certs[header.kid];
  if (typeof certPem !== 'string' || !certPem.includes('BEGIN CERTIFICATE')) {
    return null;
  }

  try {
    const signedData = Buffer.from(`${parts[0]}.${parts[1]}`, 'utf8');
    const signature = base64UrlToBuffer(parts[2]);
    const valid = crypto.verify('RSA-SHA256', signedData, certPem, signature);
    if (!valid) return null;
  } catch {
    return null;
  }

  return {
    id: payload.sub,
    email: typeof payload.email === 'string' ? payload.email : '',
    displayName: typeof payload.name === 'string' ? payload.name : '',
    role: 'user',
    authProvider: 'firebase',
  };
}

module.exports = { verifyFirebaseIdToken };
