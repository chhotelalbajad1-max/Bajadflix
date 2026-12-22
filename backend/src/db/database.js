'use strict';

const fs = require('fs');
const path = require('path');
const config = require('../config');

const DEFAULT_DB = {
  media: [
    {
      id: 'solaris-eclipse',
      title: 'SOLARIS ECLIPSE',
      type: 'movie',
      releaseYear: 2026,
      runtimeMinutes: 142,
      rating: 8.9,
      maturityRating: 'PG-13',
      genres: ['Sci-Fi', 'Thriller', 'Drama'],
      synopsis: 'Aboard the last deep-orbit observatory circling a dying ringed giant, archivist Maya Rao intercepts a distress frequency recorded forty years in the future.',
      cast: ['Ananya Verma', 'Devon Brooks', 'Kenji Takahashi'],
      director: 'Rohan Kulkarni',
      codecLabel: 'H.265 · HDR10',
      resolutionLabel: '4K UHD',
      isFeatured: true,
      isVisible: true,
      filePath: '',
      filePathHint: 'movies/solaris-eclipse-2026/Solaris.Eclipse.2026.2160p.mkv',
      subtitles: [],
      episodes: [],
    },
    {
      id: 'vermilion-keep',
      title: 'VERMILION KEEP',
      type: 'series',
      releaseYear: 2026,
      runtimeMinutes: 52,
      rating: 9.1,
      maturityRating: 'TV-MA',
      genres: ['Drama', 'Action', 'Adventure'],
      synopsis: 'At the cliffside citadel guarding the last caravan pass, three estranged heirs must forge an unlikely truce before winter closes the basalt canyon.',
      cast: ['Vikram Rathore', 'Soraia Mendes', 'Tariq Al-Mansoor'],
      director: 'Arjun Deshmukh',
      codecLabel: 'VP9 · HDR',
      resolutionLabel: '4K UHD',
      isFeatured: false,
      isVisible: true,
      filePath: '',
      filePathHint: 'series/vermilion-keep/Season 01/',
      subtitles: [],
      episodes: [
        { id: 'vk-s1-e1', seasonNumber: 1, episodeNumber: 1, title: 'Ash at the Gate', runtimeMinutes: 51, synopsis: 'The citadel beacon dims on the eve of the envoy arrival.' },
      ],
    },
  ],
  users: [],
  progress: {},
};

function ensureDbDir() {
  fs.mkdirSync(path.dirname(config.dbPath), { recursive: true });
}

function loadDb() {
  ensureDbDir();
  if (!fs.existsSync(config.dbPath)) {
    fs.writeFileSync(config.dbPath, JSON.stringify(DEFAULT_DB, null, 2), 'utf8');
    return structuredClone(DEFAULT_DB);
  }
  const raw = fs.readFileSync(config.dbPath, 'utf8');
  return JSON.parse(raw);
}

function saveDb(db) {
  ensureDbDir();
  const tmp = `${config.dbPath}.tmp`;
  fs.writeFileSync(tmp, JSON.stringify(db, null, 2), 'utf8');
  fs.renameSync(tmp, config.dbPath);
}

module.exports = { loadDb, saveDb };
