'use strict';

const { loadDb, saveDb } = require('../db/database');
const { scanLibrary } = require('../services/scannerService');

function getProgress(req, res) {
  const db = loadDb();
  const key = `${req.user.sub}:${req.params.mediaId}`;
  const entry = db.progress[key] || {
    mediaId: req.params.mediaId,
    episodeId: null,
    positionMs: 0,
    durationMs: 0,
    updatedAt: 0,
  };
  res.json(entry);
}

function putProgress(req, res) {
  const db = loadDb();
  const key = `${req.user.sub}:${req.params.mediaId}`;
  const entry = {
    mediaId: req.params.mediaId,
    episodeId: req.body.episodeId || null,
    positionMs: Math.max(0, Number(req.body.positionMs || 0)),
    durationMs: Math.max(0, Number(req.body.durationMs || 0)),
    updatedAt: Date.now(),
  };
  db.progress[key] = entry;
  saveDb(db);
  res.json(entry);
}

async function adminScan(_req, res, next) {
  try {
    const result = await scanLibrary();
    res.json(result);
  } catch (err) {
    next(err);
  }
}

function adminGetMedia(req, res) {
  const db = loadDb();
  const item = db.media.find((m) => m.id === req.params.id);
  if (!item) return res.status(404).json({ error: 'Media item not found' });
  res.json(item);
}

function adminPatchMedia(req, res) {
  const db = loadDb();
  const item = db.media.find((m) => m.id === req.params.id);
  if (!item) return res.status(404).json({ error: 'Media item not found' });

  const allowed = ['title', 'synopsis', 'releaseYear', 'rating', 'genres', 'isVisible', 'isFeatured'];
  for (const field of allowed) {
    if (Object.prototype.hasOwnProperty.call(req.body, field) && req.body[field] !== undefined) {
      item[field] = req.body[field];
    }
  }
  saveDb(db);
  res.json(item);
}

module.exports = { getProgress, putProgress, adminScan, adminGetMedia, adminPatchMedia };
