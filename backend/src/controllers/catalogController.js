'use strict';

const { loadDb } = require('../db/database');

function getHealth(_req, res) {
  const db = loadDb();
  res.json({
    status: 'ok',
    version: '1.0.0',
    mediaCount: db.media.length,
    uptimeSec: Math.round(process.uptime()),
  });
}

function listCatalog(req, res) {
  const db = loadDb();
  const page = Math.max(1, Number(req.query.page || 1));
  const limit = Math.min(50, Math.max(1, Number(req.query.limit || 24)));
  const search = String(req.query.search || '').trim().toLowerCase();
  const genre = String(req.query.genre || '').trim().toLowerCase();
  const type = String(req.query.type || '').trim().toLowerCase();

  let items = db.media.filter((m) => m.isVisible !== false);
  if (type === 'movie' || type === 'series') {
    items = items.filter((m) => m.type === type);
  }
  if (genre && genre !== 'all') {
    items = items.filter((m) => (m.genres || []).some((g) => g.toLowerCase() === genre));
  }
  if (search) {
    items = items.filter(
      (m) =>
        m.title.toLowerCase().includes(search) ||
        (m.synopsis || '').toLowerCase().includes(search) ||
        (m.cast || []).some((c) => c.toLowerCase().includes(search))
    );
  }

  const total = items.length;
  const start = (page - 1) * limit;
  const paged = items.slice(start, start + limit).map(({ filePath: _fp, ...safe }) => safe);
  res.json({ items: paged, total, page });
}

function getCatalogItem(req, res) {
  const db = loadDb();
  const item = db.media.find((m) => m.id === req.params.id && m.isVisible !== false);
  if (!item) return res.status(404).json({ error: 'Media item not found' });
  const { filePath: _fp, ...safe } = item;
  res.json(safe);
}

module.exports = { getHealth, listCatalog, getCatalogItem };
