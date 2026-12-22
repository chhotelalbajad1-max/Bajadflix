'use strict';

const express = require('express');
const { getHealth, listCatalog, getCatalogItem } = require('../controllers/catalogController');
const { streamMedia, getSubtitle } = require('../controllers/streamController');
const { login, register, me } = require('../controllers/authController');
const {
  getProgress,
  putProgress,
  adminScan,
  adminGetMedia,
  adminPatchMedia,
} = require('../controllers/adminProgressController');
const { requireAuth, requireAdmin } = require('../middleware/auth');
const { authRateLimiter, tmdbRateLimiter } = require('../middleware/rateLimit');
const tmdbController = require('../controllers/tmdbController');

const router = express.Router();

router.get('/health', getHealth);
router.get('/catalog', listCatalog);
router.get('/catalog/:id', getCatalogItem);
router.get('/stream/:id', streamMedia);
router.get('/subtitles/:id/:lang', getSubtitle);

router.post('/auth/login', authRateLimiter, login);
router.post('/auth/register', authRateLimiter, register);
router.get('/auth/me', requireAuth, me);

router.get('/progress/:mediaId', requireAuth, getProgress);
router.put('/progress/:mediaId', requireAuth, putProgress);

// Secure TMDB proxy (API key stays strictly on the server)
router.get('/tmdb/trending', requireAuth, tmdbRateLimiter, tmdbController.getTrending);
router.get('/tmdb/search', requireAuth, tmdbRateLimiter, tmdbController.search);
router.get('/tmdb/movie/:id', requireAuth, tmdbRateLimiter, tmdbController.getMovieDetail);
router.get('/tmdb/tv/:id', requireAuth, tmdbRateLimiter, tmdbController.getTvDetail);

router.post('/admin/scan', requireAdmin, adminScan);
router.get('/admin/media/:id', requireAdmin, adminGetMedia);
router.patch('/admin/media/:id', requireAdmin, adminPatchMedia);

module.exports = router;

