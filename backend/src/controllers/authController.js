'use strict';

const crypto = require('crypto');
const config = require('../config');
const { loadDb, saveDb } = require('../db/database');
const { hashPassword, verifyPassword, signJwt } = require('../services/security');

function safeUser(u) {
  return { id: u.id, displayName: u.displayName, email: u.email, role: u.role };
}

function login(req, res) {
  const email = String(req.body.email || '').trim().toLowerCase();
  const password = String(req.body.password || '');
  if (!email || !password) {
    return res.status(400).json({ error: 'Email and password are required' });
  }
  const db = loadDb();
  const user = db.users.find((u) => u.email.toLowerCase() === email);
  if (!user || !verifyPassword(password, user.passwordHash)) {
    return res.status(401).json({ error: 'Invalid credentials' });
  }
  const token = signJwt({ sub: user.id, email: user.email, role: user.role }, config.jwtSecret);
  res.json({ token, user: safeUser(user) });
}

// Public signup strictly creates role: 'user' — admin accounts are CLI-only.
function register(req, res) {
  const displayName = String(req.body.displayName || '').trim();
  const email = String(req.body.email || '').trim().toLowerCase();
  const password = String(req.body.password || '');
  if (displayName.length < 2 || !email.includes('@') || password.length < 6) {
    return res.status(400).json({ error: 'Valid name, email, and 6+ character password required' });
  }
  const db = loadDb();
  if (db.users.some((u) => u.email.toLowerCase() === email)) {
    return res.status(409).json({ error: 'Email already registered' });
  }
  const newUser = {
    id: `usr_${crypto.randomBytes(6).toString('hex')}`,
    displayName,
    email,
    passwordHash: hashPassword(password),
    role: 'user',
    createdAt: Date.now(),
  };
  db.users.push(newUser);
  saveDb(db);
  const token = signJwt({ sub: newUser.id, email: newUser.email, role: newUser.role }, config.jwtSecret);
  res.status(201).json({ token, user: safeUser(newUser) });
}

function me(req, res) {
  const db = loadDb();
  const user = db.users.find((u) => u.id === req.user.sub);
  if (!user) return res.status(404).json({ error: 'User not found' });
  res.json(safeUser(user));
}

module.exports = { login, register, me };
