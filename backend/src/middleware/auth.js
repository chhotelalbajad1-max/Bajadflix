'use strict';

const config = require('../config');
const { verifyJwt } = require('../services/security');
const { verifyFirebaseIdToken } = require('../services/firebaseTokenVerifier');

async function requireAuth(req, res, next) {
  try {
    const header = req.headers.authorization || '';
    const token = header.startsWith('Bearer ') ? header.slice(7).trim() : '';
    if (!token) {
      return res.status(401).json({ error: 'Authentication required' });
    }

    // 1. Check self-hosted server JWT (used by CLI admin and local accounts)
    const localPayload = verifyJwt(token, config.jwtSecret);
    if (localPayload) {
      req.user = localPayload;
      return next();
    }

    // 2. Check Firebase Auth ID token (used by Android Google Sign-In)
    if (config.firebaseProjectId) {
      const firebaseUser = await verifyFirebaseIdToken(token, config.firebaseProjectId);
      if (firebaseUser) {
        req.user = firebaseUser;
        return next();
      }
    }

    return res.status(401).json({ error: 'Invalid or expired authentication token' });
  } catch (err) {
    return next(err);
  }
}

function requireAdmin(req, res, next) {
  requireAuth(req, res, () => {
    if (req.user.role !== 'admin') {
      return res.status(403).json({ error: 'Admin privileges required' });
    }
    next();
  });
}

module.exports = { requireAuth, requireAdmin };
