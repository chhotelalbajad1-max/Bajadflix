#!/usr/bin/env node
'use strict';

/**
 * CLI-only admin bootstrap script for BAJAD FLIX (no public signup for admin roles).
 * Usage:
 *   node scripts/cli-admin.js create --email admin@example.com --name "Admin" --password "StrongPassword123!"
 *   node scripts/cli-admin.js list
 */
const crypto = require('crypto');
const path = require('path');

const { loadDb, saveDb } = require(path.join(__dirname, '..', 'backend', 'src', 'db', 'database'));
const { hashPassword } = require(path.join(__dirname, '..', 'backend', 'src', 'services', 'security'));

function getArg(flag) {
  const idx = process.argv.indexOf(flag);
  return idx !== -1 && idx + 1 < process.argv.length ? process.argv[idx + 1] : '';
}

const command = process.argv[2] || 'help';

if (command === 'list') {
  const db = loadDb();
  const admins = db.users.filter((u) => u.role === 'admin').map((u) => ({ id: u.id, email: u.email, displayName: u.displayName }));
  console.table(admins);
  process.exit(0);
}

if (command === 'create') {
  const email = getArg('--email').trim().toLowerCase();
  const name = getArg('--name').trim() || 'Admin';
  const password = getArg('--password') || process.env.ADMIN_PASSWORD || '';

  if (!email.includes('@') || password.length < 10) {
    console.error('Usage: node scripts/cli-admin.js create --email <email> --name <name> --password <10+ chars>');
    process.exit(1);
  }

  const db = loadDb();
  const existing = db.users.find((u) => u.email.toLowerCase() === email);
  if (existing) {
    existing.role = 'admin';
    existing.displayName = name;
    existing.passwordHash = hashPassword(password);
    saveDb(db);
    console.log(`[cli-admin] Updated existing user to admin: ${email}`);
  } else {
    db.users.push({
      id: `adm_${crypto.randomBytes(6).toString('hex')}`,
      displayName: name,
      email,
      passwordHash: hashPassword(password),
      role: 'admin',
      createdAt: Date.now(),
    });
    saveDb(db);
    console.log(`[cli-admin] Created admin account: ${email}`);
  }
  process.exit(0);
}

console.log('BAJAD FLIX Admin CLI');
console.log('  create --email <email> --name <name> --password <10+ chars>');
console.log('  list');
