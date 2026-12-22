'use strict';

const fs = require('fs');
const path = require('path');

function srtToVtt(srtContent) {
  const normalized = String(srtContent || '').replace(/\r\n/g, '\n').replace(/\r/g, '\n').trim();
  const converted = normalized.replace(
    /(\d{2}:\d{2}:\d{2}),(\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2}),(\d{3})/g,
    '$1.$2 --> $3.$4'
  );
  return converted.startsWith('WEBVTT') ? converted : `WEBVTT\n\n${converted}\n`;
}

function readSubtitleAsVtt(resolvedPath) {
  const raw = fs.readFileSync(resolvedPath, 'utf8');
  const ext = path.extname(resolvedPath).toLowerCase();
  return ext === '.srt' ? srtToVtt(raw) : raw;
}

module.exports = { srtToVtt, readSubtitleAsVtt };
