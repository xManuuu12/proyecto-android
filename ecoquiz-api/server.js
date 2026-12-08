require('dotenv').config();
const path = require('path');
const express = require('express');
const mongoose = require('mongoose');
const cors = require('cors');
const swaggerJsdoc = require('swagger-jsdoc');
const swaggerUi = require('swagger-ui-express');
const { OAuth2Client } = require('google-auth-library');
const amqp = require('amqplib');
const Question = require('./models/Question');
const Score = require('./models/Score');

const app = express();
app.use(cors());
app.use(express.json());

// Conexión a MongoDB Atlas
function connectMongoDB() {
  if (process.env.MONGO_URI) {
    mongoose
      .connect(process.env.MONGO_URI, { serverSelectionTimeoutMS: 10000 })
      .then(() => console.log('MongoDB Atlas conectado'))
      .catch((err) => console.error('Error conectando a MongoDB:', err.message));
  } else {
    console.warn('Advertencia: MONGO_URI no está definida en .env');
  }
}

// Cola opcional RabbitMQ / CloudAMQP
const GAME_FINISHED_QUEUE = 'game.finished';

function sanitizeRabbitErrorMessage(message) {
  return String(message || 'unknown error').replace(/amqps?:\/\/[^\s@]+@/gi, 'amqp://[REDACTED]@');
}

function createRabbitMQManager({
  connect = (url) => amqp.connect(url),
  getUrl = () => process.env.RABBITMQ_URL,
  queueName = GAME_FINISHED_QUEUE,
  logger = console
} = {}) {
  let connection = null;
  let channel = null;
  let status = 'disabled';
  let publishedCount = 0;
  let processedCount = 0;
  let failedCount = 0;
  let lastProcessedAt = null;

  const markDisconnected = () => {
    channel = null;
    status = 'disconnected';
  };

  async function init() {
    const url = (getUrl() || '').trim();
    if (!url) {
      status = 'disabled';
      return { connected: false, status };
    }

    try {
      const conn = await connect(url);
      connection = conn;

      if (typeof conn.on === 'function') {
        conn.on('error', (err) => {
          markDisconnected();
          logger.error('[RabbitMQ] Error en la conexión:', sanitizeRabbitErrorMessage(err?.message));
        });
        conn.on('close', () => {
          markDisconnected();
        });
      }

      const ch = await conn.createChannel();
      if (typeof ch.on === 'function') {
        ch.on('error', (err) => {
          markDisconnected();
          logger.error('[RabbitMQ] Error en el canal:', sanitizeRabbitErrorMessage(err?.message));
        });
        ch.on('close', () => {
          markDisconnected();
        });
      }

      await ch.assertQueue(queueName, { durable: true });
      await ch.consume(queueName, (msg) => {
        if (!msg) return;
        try {
          const payload = JSON.parse(msg.content.toString());
          processedCount += 1;
          lastProcessedAt = new Date().toISOString();
          logger.log('[RabbitMQ] Partida finalizada:', payload);
          ch.ack(msg);
        } catch (err) {
          failedCount += 1;
          logger.error(`[RabbitMQ] Error procesando mensaje de ${queueName}:`, err.message);
          if (typeof ch.nack === 'function') {
            ch.nack(msg, false, false);
          }
        }
      });

      channel = ch;
      status = 'connected';
      logger.log(`CloudAMQP (RabbitMQ) conectado y escuchando cola ${queueName}`);
      return { connected: true, status };
    } catch (err) {
      markDisconnected();
      logger.error('No se pudo conectar a RabbitMQ:', sanitizeRabbitErrorMessage(err?.message));
      return { connected: false, status };
    }
  }

  function publishGameFinished(payload) {
    if (!channel) return false;
    try {
      const ok = channel.sendToQueue(
        queueName,
        Buffer.from(JSON.stringify(payload)),
        { persistent: true }
      );
      publishedCount += 1;
      logger.log(`[RabbitMQ] Evento publicado en ${queueName}:`, payload);
      return ok !== false;
    } catch (err) {
      logger.error(`[RabbitMQ] Error publicando en ${queueName}:`, sanitizeRabbitErrorMessage(err?.message));
      return false;
    }
  }

  function getStatus() {
    return {
      status,
      queue: queueName,
      publishedCount,
      processedCount,
      failedCount,
      lastProcessedAt
    };
  }

  async function close() {
    try {
      if (channel && typeof channel.close === 'function') await channel.close();
      if (connection && typeof connection.close === 'function') await connection.close();
    } catch (err) {
      logger.error('[RabbitMQ] Error cerrando conexión:', sanitizeRabbitErrorMessage(err?.message));
    } finally {
      markDisconnected();
      connection = null;
    }
  }

  return { init, publishGameFinished, getStatus, close };
}

const rabbitManager = createRabbitMQManager();
function initRabbitMQ() {
  return rabbitManager.init();
}

const googleClient = new OAuth2Client(process.env.GOOGLE_WEB_CLIENT_ID);

function sanitizeAuthErrorMessage(message, rawToken) {
  let safe = String(message || 'unknown error');
  if (typeof rawToken === 'string' && rawToken.length > 0) {
    safe = safe.split(rawToken).join('[REDACTED]');
  }
  // Redact any base64url JWT fragments (2 or 3 dot-separated segments)
  safe = safe.replace(/\b[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}(?:\.[A-Za-z0-9_-]*)?\b/g, '[REDACTED]');
  return safe;
}

function createGoogleAuthHandler({
  getClientId = () => process.env.GOOGLE_WEB_CLIENT_ID,
  verifyIdToken = (options) => googleClient.verifyIdToken(options),
  logger = console
} = {}) {
  return async (req, res) => {
    const { idToken } = req.body || {};
    if (typeof idToken !== 'string' || !idToken.trim()) {
      return res.status(400).json({ error: 'idToken es requerido' });
    }
    const clientId = (getClientId() || '').trim();
    if (!clientId) {
      return res
        .status(500)
        .json({ error: 'GOOGLE_WEB_CLIENT_ID no está configurada en el servidor' });
    }
    try {
      const ticket = await verifyIdToken({
        idToken,
        audience: clientId
      });
      const payload = ticket.getPayload();
      logger.log(`[Auth] Google Sign-In verificado para ${payload.email || payload.sub}`);
      res.json({
        user: {
          id: payload.sub,
          name: payload.name || payload.email,
          email: payload.email,
          photoUrl: payload.picture || null
        }
      });
    } catch (err) {
      logger.warn('[Auth] Token de Google inválido:', sanitizeAuthErrorMessage(err.message, idToken));
      res.status(401).json({ error: 'Token de Google inválido', details: err.message });
    }
  };
}

function createHealthHandler({
  getDbReadyState = () => mongoose.connection.readyState,
  getRabbitStatus = () => rabbitManager.getStatus()
} = {}) {
  const dbStates = {
    0: 'disconnected',
    1: 'connected',
    2: 'connecting',
    3: 'disconnecting'
  };
  return (_req, res) => {
    res.json({
      status: 'ok',
      service: 'ecoquiz-api',
      database: dbStates[getDbReadyState()] || 'unknown',
      rabbitmq: getRabbitStatus()
    });
  };
}

/**
 * @swagger
 * /health:
 *   get:
 *     summary: Verifica que el servidor esté activo (incluye estado de MongoDB y RabbitMQ)
 *     responses:
 *       200:
 *         description: Estado OK
 */
app.get('/health', createHealthHandler());

/**
 * @swagger
 * /api/auth/google:
 *   post:
 *     summary: Valida un Google ID Token obtenido desde Credential Manager
 *     requestBody:
 *       required: true
 *       content:
 *         application/json:
 *           schema:
 *             type: object
 *             required: [idToken]
 *             properties:
 *               idToken:
 *                 type: string
 *     responses:
 *       200:
 *         description: Usuario autenticado correctamente
 *       401:
 *         description: Token inválido
 */
app.post('/api/auth/google', createGoogleAuthHandler());

function createQuestionsHandler({
  findQuestions = (filter) => Question.find(filter)
} = {}) {
  return async (req, res) => {
    try {
      const rawCategory = req.query?.category;
      const filter = {};

      if (typeof rawCategory === 'string' && rawCategory.trim().length > 0) {
        const normalized = rawCategory.trim().toLowerCase();
        if (!Question.VALID_CATEGORIES.includes(normalized)) {
          return res.status(400).json({
            error: `Categoría inválida. Valores permitidos: ${Question.VALID_CATEGORIES.join(', ')}`
          });
        }
        filter.category = normalized;
      }

      const qs = await findQuestions(filter);
      res.json(
        qs.map((q) => ({
          id: q._id.toString(),
          text: q.text,
          options: q.options,
          correctIndex: q.correctIndex,
          category: q.category || 'reciclaje',
          explanation: q.explanation || ''
        }))
      );
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  };
}

/**
 * @swagger
 * /api/questions:
 *   get:
 *     summary: Obtiene las preguntas de la trivia (opcionalmente filtradas por categoría)
 *     parameters:
 *       - in: query
 *         name: category
 *         required: false
 *         schema:
 *           type: string
 *           enum: [reciclaje, energia, habitos]
 *         description: Categoría opcional para filtrar las preguntas
 *     responses:
 *       200:
 *         description: Lista de preguntas con categoría y dato educativo
 *       400:
 *         description: Categoría inválida
 */
app.get('/api/questions', createQuestionsHandler());

/**
 * @swagger
 * /api/scores:
 *   post:
 *     summary: Guarda o actualiza el mejor récord global de una cuenta (Modo Ranking Infinito)
 *     requestBody:
 *       required: true
 *       content:
 *         application/json:
 *           schema:
 *             type: object
 *             required: [userName, points]
 *             properties:
 *               userId:
 *                 type: string
 *                 description: Identificador único de la cuenta (Google sub o guest:<nombre>)
 *               userName:
 *                 type: string
 *               points:
 *                 type: integer
 *     responses:
 *       201:
 *         description: Mejor puntuación de la cuenta guardada
 *   get:
 *     summary: Obtiene el Top 10 global (1 entrada por cuenta, ordenada por mejor récord)
 *     responses:
 *       200:
 *         description: Lista única por cuenta ordenada por récord descendente
 */
function normalizeAccountKey({ userId, userName } = {}) {
  const cleanId = typeof userId === 'string' ? userId.trim() : '';
  if (cleanId.length > 0) return cleanId;
  return `name:${String(userName || '').trim().toLowerCase()}`;
}

function consolidateTopScores(docs, limit = 10) {
  const rankedDocs = (docs || []).filter((doc) => doc && doc.hasRankedScore !== false);
  const userIdsByName = new Map();
  for (const doc of rankedDocs) {
    const cleanId = typeof doc?.userId === 'string' ? doc.userId.trim() : '';
    const normName = String(doc?.userName || '').trim().toLowerCase();
    if (cleanId && normName) {
      if (!userIdsByName.has(normName)) userIdsByName.set(normName, new Set());
      userIdsByName.get(normName).add(cleanId);
    }
  }

  const accounts = new Map();
  for (const doc of rankedDocs) {
    const cleanName = String(doc?.userName || '').trim();
    if (!cleanName) continue;
    const normName = cleanName.toLowerCase();
    const cleanId = typeof doc?.userId === 'string' ? doc.userId.trim() : '';
    const matchedIds = userIdsByName.get(normName);
    const canonicalKey =
      cleanId ||
      (matchedIds && matchedIds.size === 1 ? Array.from(matchedIds)[0] : `name:${normName}`);

    const pts = typeof doc.points === 'number' && Number.isFinite(doc.points) ? doc.points : 0;
    const rawXp = typeof doc.totalXp === 'number' && Number.isFinite(doc.totalXp) ? doc.totalXp : 0;
    const effectiveXp = Math.max(rawXp, pts);
    const docCreatedAt = doc.createdAt || null;
    const docUpdatedAt = doc.updatedAt || docCreatedAt || null;

    const current = accounts.get(canonicalKey);
    if (!current) {
      accounts.set(canonicalKey, {
        userId: cleanId || (canonicalKey.startsWith('name:') ? undefined : canonicalKey),
        userName: cleanName,
        points: pts,
        totalXp: effectiveXp,
        createdAt: docCreatedAt,
        _latestAt: docUpdatedAt
      });
    } else {
      current.points = Math.max(current.points, pts);
      current.totalXp = Math.max(current.totalXp, effectiveXp);
      if (!current.userId && cleanId) current.userId = cleanId;
      if (docCreatedAt && (!current.createdAt || new Date(docCreatedAt) < new Date(current.createdAt))) {
        current.createdAt = docCreatedAt;
      }
      if (docUpdatedAt && (!current._latestAt || new Date(docUpdatedAt) >= new Date(current._latestAt))) {
        current.userName = cleanName;
        current._latestAt = docUpdatedAt;
      }
    }
  }

  return Array.from(accounts.values())
    .sort((a, b) => {
      if (b.points !== a.points) return b.points - a.points;
      const timeA = a.createdAt ? new Date(a.createdAt).getTime() : 0;
      const timeB = b.createdAt ? new Date(b.createdAt).getTime() : 0;
      return timeA - timeB;
    })
    .slice(0, limit)
    .map(({ _latestAt, ...entry }) => entry);
}

function createScoresPostHandler({
  upsertScore,
  createScore,
  publishGameFinished = (payload) => rabbitManager.publishGameFinished(payload),
  logger = console
} = {}) {
  const persistScore =
    upsertScore ||
    createScore ||
    (({ userId, userName, points, totalXp, gamesPlayed }) =>
      Score.findOneAndUpdate(
        { userId },
        {
          $set: { userName, hasRankedScore: true, updatedAt: new Date() },
          $max: {
            points,
            totalXp: Math.max(totalXp, points),
            gamesPlayed
          },
          $setOnInsert: { userId, createdAt: new Date() }
        },
        { upsert: true, new: true }
      ));

  return async (req, res) => {
    try {
      const { userId, userName, points, totalXp, gamesPlayed } = req.body || {};
      const cleanUserName = typeof userName === 'string' ? userName.trim() : '';
      if (!cleanUserName || typeof points !== 'number' || !Number.isFinite(points) || points < 0) {
        return res.status(400).json({ error: 'userName y points son requeridos' });
      }
      const cleanUserId = typeof userId === 'string' && userId.trim().length > 0 ? userId.trim() : null;
      const accountKey = normalizeAccountKey({ userId: cleanUserId, userName: cleanUserName });
      const safeTotalXp =
        typeof totalXp === 'number' && Number.isFinite(totalXp) && totalXp >= 0
          ? Math.max(totalXp, points)
          : points;
      const safeGamesPlayed =
        typeof gamesPlayed === 'number' && Number.isFinite(gamesPlayed) && gamesPlayed >= 0
          ? Math.floor(gamesPlayed)
          : 0;
      const saved = await persistScore({
        userId: accountKey,
        userName: cleanUserName,
        points,
        totalXp: safeTotalXp,
        gamesPlayed: safeGamesPlayed
      });

      const eventPayload = cleanUserId
        ? {
            userId: cleanUserId,
            userName: cleanUserName,
            points,
            bestPoints: saved.points,
            createdAt: saved.createdAt
          }
        : {
            userName: cleanUserName,
            points,
            createdAt: saved.createdAt
          };

      try {
        publishGameFinished(eventPayload);
      } catch (rabbitErr) {
        logger.error(
          '[RabbitMQ] Error publicando en game.finished:',
          sanitizeRabbitErrorMessage(rabbitErr?.message)
        );
      }

      res.status(201).json(saved);
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  };
}

function createScoresXpPatchHandler({
  upsertProgress = ({ userId, userName, totalXp, gamesPlayed }) =>
    Score.findOneAndUpdate(
      { userId },
      {
        $set: { userName, updatedAt: new Date() },
        $max: { totalXp, gamesPlayed },
        $setOnInsert: { userId, points: 0, hasRankedScore: false, createdAt: new Date() }
      },
      { upsert: true, new: true }
    )
} = {}) {
  return async (req, res) => {
    try {
      const { userId, userName, totalXp, gamesPlayed } = req.body || {};
      const cleanUserName = typeof userName === 'string' ? userName.trim() : '';
      const cleanUserId = typeof userId === 'string' ? userId.trim() : '';
      if (
        (!cleanUserId && !cleanUserName) ||
        typeof totalXp !== 'number' ||
        !Number.isFinite(totalXp) ||
        totalXp < 0
      ) {
        return res.status(400).json({ error: 'userId/userName y totalXp son requeridos' });
      }
      const accountKey = normalizeAccountKey({ userId: cleanUserId, userName: cleanUserName });
      const safeGamesPlayed =
        typeof gamesPlayed === 'number' && Number.isFinite(gamesPlayed) && gamesPlayed >= 0
          ? Math.floor(gamesPlayed)
          : 0;
      const saved = await upsertProgress({
        userId: accountKey,
        userName: cleanUserName || cleanUserId,
        totalXp,
        gamesPlayed: safeGamesPlayed
      });
      res.json({
        userId: saved.userId || accountKey,
        userName: saved.userName,
        totalXp: Math.max(saved.totalXp || 0, saved.points || 0),
        gamesPlayed: saved.gamesPlayed || 0,
        bestScore: saved.hasRankedScore === false ? 0 : saved.points || 0
      });
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  };
}

function createPlayerProgressGetHandler({
  findByUserId = (userId) => Score.findOne({ userId }).lean()
} = {}) {
  return async (req, res) => {
    try {
      const userId = String(req.params?.userId || '').trim();
      if (!userId) {
        return res.status(400).json({ error: 'userId es requerido' });
      }
      const doc = await findByUserId(userId);
      if (!doc) {
        return res.json({ userId, totalXp: 0, gamesPlayed: 0, bestScore: 0 });
      }
      res.json({
        userId: doc.userId || userId,
        userName: doc.userName,
        totalXp: Math.max(doc.totalXp || 0, doc.points || 0),
        gamesPlayed: doc.gamesPlayed || 0,
        bestScore: doc.hasRankedScore === false ? 0 : doc.points || 0
      });
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  };
}

function createScoresGetHandler({
  findAllScores = () => Score.find().lean()
} = {}) {
  return async (_req, res) => {
    try {
      const allScores = await findAllScores();
      res.json(consolidateTopScores(allScores, 10));
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  };
}

app.post('/api/scores', createScoresPostHandler());

app.patch('/api/scores/xp', createScoresXpPatchHandler());

app.get('/api/scores/profile/:userId', createPlayerProgressGetHandler());

app.get('/api/scores', createScoresGetHandler());

const PORT = process.env.PORT || 3000;

// Documentación Swagger
const specs = swaggerJsdoc({
  definition: {
    openapi: '3.0.0',
    info: {
      title: 'EcoQuiz API',
      version: '1.0.0',
      description: 'API REST para la app Android EcoQuiz (Trivia de reciclaje y sostenibilidad)'
    },
    servers: [
      {
        url: process.env.RENDER_EXTERNAL_URL || `http://localhost:${PORT}`,
        description: process.env.RENDER_EXTERNAL_URL ? 'Producción (Render)' : 'Desarrollo local'
      }
    ]
  },
  apis: [path.join(__dirname, 'server.js')]
});
app.use('/api-docs', swaggerUi.serve, swaggerUi.setup(specs));
app.get('/', (_req, res) => res.redirect('/api-docs'));

if (require.main === module) {
  connectMongoDB();
  initRabbitMQ();
  app.listen(PORT, () => {
    console.log(`EcoQuiz API escuchando en http://localhost:${PORT}`);
    console.log(`Swagger UI disponible en http://localhost:${PORT}/api-docs`);
  });
}

module.exports = {
  app,
  createGoogleAuthHandler,
  createQuestionsHandler,
  createRabbitMQManager,
  createScoresPostHandler,
  createScoresXpPatchHandler,
  createPlayerProgressGetHandler,
  createScoresGetHandler,
  consolidateTopScores,
  normalizeAccountKey,
  createHealthHandler,
  initRabbitMQ
};
