'use strict';

const path = require('path');
const fs = require('fs');
const crypto = require('crypto');

/**
 * Strictly confines a relative or user-supplied file path inside baseRoot
 * using path.resolve + trailing path.sep boundary check (prevents path traversal).
 */
function resolveConfinedPath(baseRoot, candidateRelative) {
  if (typeof candidateRelative !== 'string' || !candidateRelative.trim()) {
    throw new Error('Invalid media path');
  }
  if (candidateRelative.includes('\0')) {
    throw new Error('Null byte rejected in path');
  }
  const rootResolved = path.resolve(baseRoot);
  const targetResolved = path.resolve(rootResolved, candidateRelative);
  if (targetResolved !== rootResolved && !targetResolved.startsWith(rootResolved + path.sep)) {
    throw new Error('Path traversal rejected');
  }
  return targetResolved;
}

/** Verify realpath stays inside root (protects against symlink escapes). */
function assertRealPathWithinRoot(baseRoot, targetPath) {
  const rootReal = fs.realpathSync(baseRoot);
  const targetReal = fs.realpathSync(targetPath);
  if (targetReal !== rootReal && !targetReal.startsWith(rootReal + path.sep)) {
    throw new Error('Symlink escape rejected');
  }
  return targetReal;
}

function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(password, salt, 64).toString('hex');
  return `scrypt$${salt}$${derived}`;
}

function verifyPassword(password, stored) {
  const parts = String(stored || '').split('$');
  if (parts.length !== 3 || parts[0] !== 'scrypt') return false;
  const [, salt, hexHash] = parts;
  const expected = Buffer.from(hexHash, 'hex');
  const actual = crypto.scryptSync(password, salt, expected.length);
  return expected.length === actual.length && crypto.timingSafeEqual(expected, actual);
}

function signJwt(payload, secret, expiresInSec = 60 * 60 * 24 * 7) {
  const header = Buffer.from(JSON.stringify({ alg: 'HS256', typ: 'JWT' })).toString('base64url');
  const body = Buffer.from(
    JSON.stringify({ ...payload, iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + expiresInSec })
  ).toString('base64url');
  const sig = crypto.createHmac('sha256', secret).update(`${header}.${body}`).digest('base64url');
  return `${header}.${body}.${sig}`;
}

function verifyJwt(token, secret) {
  if (!token || typeof token !== 'string') return null;
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  const [header, body, sig] = parts;
  const expected = crypto.createHmac('sha256', secret).update(`${header}.${body}`).digest();
  const provided = Buffer.from(sig, 'base64url');
  if (expected.length !== provided.length || !crypto.timingSafeEqual(expected, provided)) {
    return null;
  }
  try {
    const decoded = JSON.parse(Buffer.from(body, 'base64url').toString('utf8'));
    if (decoded.exp && decoded.exp < Math.floor(Date.now() / 1000)) return null;
    return decoded;
  } catch {
    return null;
  }
}

module.exports = {
  resolveConfinedPath,
  assertRealPathWithinRoot,
  hashPassword,
  verifyPassword,
  signJwt,
  verifyJwt,
};
