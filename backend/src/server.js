'use strict';

const express = require('express');
const cors = require('cors');
const config = require('./config');
const apiRoutes = require('./routes/apiRoutes');
const { requestLogger, errorHandler } = require('./middleware/errorHandler');

const app = express();
app.set('trust proxy', config.trustProxy);

app.use(
  cors({
    origin(origin, callback) {
      if (!origin || config.corsOrigins.includes(origin)) {
        return callback(null, true);
      }
      return callback(new Error('Origin not allowed by CORS policy'));
    },
    credentials: false,
    exposedHeaders: ['Content-Range', 'Accept-Ranges', 'Content-Length'],
  })
);
app.use(express.json({ limit: '1mb' }));
app.use(requestLogger);

app.use('/api', apiRoutes);
app.use(errorHandler);

const server = app.listen(config.port, () => {
  console.log(`[bajad-flix] API listening on http://0.0.0.0:${config.port}`);
  console.log(`[bajad-flix] MEDIA_ROOT=${config.mediaRoot}`);
});

function shutdown(signal) {
  console.log(`[bajad-flix] Received ${signal}, shutting down gracefully...`);
  server.close(() => process.exit(0));
  setTimeout(() => process.exit(1), 5000).unref();
}

process.on('SIGINT', () => shutdown('SIGINT'));
process.on('SIGTERM', () => shutdown('SIGTERM'));
