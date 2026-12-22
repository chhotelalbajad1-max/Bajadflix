'use strict';

const fs = require('fs');
const path = require('path');
const config = require('../config');
const { loadDb } = require('../db/database');
const { resolveConfinedPath, assertRealPathWithinRoot } = require('../services/security');
const { readSubtitleAsVtt } = require('../services/subtitleService');

const MIME_BY_EXT = {
  '.mp4': 'video/mp4',
  '.mkv': 'video/x-matroska',
  '.webm': 'video/webm',
};

function streamMedia(req, res) {
  const db = loadDb();
  const item = db.media.find((m) => m.id === req.params.id && m.isVisible !== false);
  if (!item || !item.filePath) {
    return res.status(404).json({ error: 'Streamable media file not found' });
  }

  let safePath;
  try {
    const resolved = resolveConfinedPath(config.mediaRoot, item.filePath);
    if (!fs.existsSync(resolved)) {
      return res.status(404).json({ error: 'Media file missing on disk' });
    }
    safePath = assertRealPathWithinRoot(config.mediaRoot, resolved);
  } catch (err) {
    return res.status(403).json({ error: err.message });
  }

  const stat = fs.statSync(safePath);
  const fileSize = stat.size;
  const ext = path.extname(safePath).toLowerCase();
  const contentType = MIME_BY_EXT[ext] || 'application/octet-stream';
  const range = req.headers.range;

  // Proxy/tunnel friendly headers so Cloudflare Tunnel & Nginx preserve Range seeking.
  res.setHeader('Accept-Ranges', 'bytes');
  res.setHeader('X-Accel-Buffering', 'no');
  res.setHeader('Cache-Control', 'no-transform');

  if (!range) {
    res.writeHead(200, {
      'Content-Length': fileSize,
      'Content-Type': contentType,
    });
    fs.createReadStream(safePath).pipe(res);
    return;
  }

  const match = /^bytes=(\d*)-(\d*)$/.exec(range);
  if (!match) {
    return res.status(416).set('Content-Range', `bytes */${fileSize}`).end();
  }

  const start = match[1] ? Number(match[1]) : 0;
  const end = match[2] ? Number(match[2]) : Math.min(start + 1024 * 1024 - 1, fileSize - 1);

  if (Number.isNaN(start) || Number.isNaN(end) || start > end || start >= fileSize) {
    return res.status(416).set('Content-Range', `bytes */${fileSize}`).end();
  }

  const boundedEnd = Math.min(end, fileSize - 1);
  const chunkSize = boundedEnd - start + 1;

  res.writeHead(206, {
    'Content-Range': `bytes ${start}-${boundedEnd}/${fileSize}`,
    'Content-Length': chunkSize,
    'Content-Type': contentType,
  });
  fs.createReadStream(safePath, { start, end: boundedEnd }).pipe(res);
}

function getSubtitle(req, res) {
  const db = loadDb();
  const item = db.media.find((m) => m.id === req.params.id);
  if (!item) return res.status(404).json({ error: 'Media not found' });

  const lang = String(req.params.lang || 'en').toLowerCase();
  const track = (item.subtitles || []).find((s) => s.lang.toLowerCase() === lang);
  if (!track || !track.relPath) {
    return res.status(404).json({ error: 'Subtitle track not found' });
  }

  try {
    const resolved = resolveConfinedPath(config.mediaRoot, track.relPath);
    if (!fs.existsSync(resolved)) {
      return res.status(404).json({ error: 'Subtitle file missing on disk' });
    }
    const safePath = assertRealPathWithinRoot(config.mediaRoot, resolved);
    const vtt = readSubtitleAsVtt(safePath);
    res.setHeader('Content-Type', 'text/vtt; charset=utf-8');
    res.setHeader('Cache-Control', 'no-transform');
    res.send(vtt);
  } catch (err) {
    res.status(403).json({ error: err.message });
  }
}

module.exports = { streamMedia, getSubtitle };
