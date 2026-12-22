'use strict';

const fs = require('fs');
const path = require('path');
const config = require('../config');
const { loadDb, saveDb } = require('../db/database');
const { resolveConfinedPath } = require('./security');

const VIDEO_EXTS = new Set(['.mp4', '.mkv', '.webm']);
const SUB_EXTS = new Set(['.srt', '.vtt']);

function walkDir(dir, acc = []) {
  if (!fs.existsSync(dir)) return acc;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkDir(full, acc);
    } else if (entry.isFile()) {
      acc.push(full);
    }
  }
  return acc;
}

function inferLang(filename) {
  const lower = filename.toLowerCase();
  const m = lower.match(/\.([a-z]{2})\.(srt|vtt)$/);
  return m ? m[1] : 'en';
}

function slugify(name) {
  return name.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '') || 'untitled';
}

async function scanLibrary() {
  fs.mkdirSync(config.mediaRoot, { recursive: true });
  const files = walkDir(config.mediaRoot);
  const videos = files.filter((f) => VIDEO_EXTS.has(path.extname(f).toLowerCase()));
  const subs = files.filter((f) => SUB_EXTS.has(path.extname(f).toLowerCase()));

  const db = loadDb();
  let indexedMedia = 0;
  let subtitlesPaired = 0;

  for (const absPath of videos) {
    const relPath = path.relative(config.mediaRoot, absPath);
    resolveConfinedPath(config.mediaRoot, relPath);
    const ext = path.extname(absPath);
    const stem = path.basename(absPath, ext);
    const id = slugify(stem);
    const isSeries = /S\d{1,2}E\d{1,2}/i.test(stem);

    const pairedSubs = subs
      .filter((sf) => path.dirname(sf) === path.dirname(absPath) && path.basename(sf).startsWith(stem))
      .map((sf) => ({
        lang: inferLang(path.basename(sf)),
        label: inferLang(path.basename(sf)).toUpperCase(),
        format: path.extname(sf).slice(1).toUpperCase(),
        relPath: path.relative(config.mediaRoot, sf),
      }));

    subtitlesPaired += pairedSubs.length;
    indexedMedia += 1;

    const existing = db.media.find((m) => m.id === id);
    if (existing) {
      existing.filePath = relPath;
      existing.subtitles = pairedSubs;
    } else {
      db.media.push({
        id,
        title: stem.replace(/[._-]+/g, ' ').trim().toUpperCase(),
        type: isSeries ? 'series' : 'movie',
        releaseYear: new Date().getFullYear(),
        runtimeMinutes: 90,
        rating: 8.0,
        maturityRating: 'NR',
        genres: ['Local Library'],
        synopsis: `Indexed from ${relPath}`,
        cast: [],
        director: 'Self-Hosted Archive',
        codecLabel: ext.slice(1).toUpperCase(),
        resolutionLabel: 'LOCAL',
        isFeatured: false,
        isVisible: true,
        filePath: relPath,
        filePathHint: relPath,
        subtitles: pairedSubs,
        episodes: [],
      });
    }
  }

  saveDb(db);
  return {
    scannedFiles: files.length,
    indexedMedia,
    subtitlesPaired,
    message: `Scan finished: ${indexedMedia} video(s), ${subtitlesPaired} subtitle track(s) paired.`,
  };
}

module.exports = { scanLibrary };
