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
let rabbitChannel = null;
async function initRabbitMQ() {
  if (!process.env.RABBITMQ_URL) return;
  try {
    const conn = await amqp.connect(process.env.RABBITMQ_URL);
    rabbitChannel = await conn.createChannel();
    await rabbitChannel.assertQueue('game.finished', { durable: true });
    console.log('CloudAMQP (RabbitMQ) conectado');
  } catch (err) {
    console.error('No se pudo conectar a RabbitMQ:', err.message);
  }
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

/**
 * @swagger
 * /health:
 *   get:
 *     summary: Verifica que el servidor esté activo
 *     responses:
 *       200:
 *         description: Estado OK
 */
app.get('/health', (_req, res) => {
  const dbStates = {
    0: 'disconnected',
    1: 'connected',
    2: 'connecting',
    3: 'disconnecting'
  };
  res.json({
    status: 'ok',
    service: 'ecoquiz-api',
    database: dbStates[mongoose.connection.readyState] || 'unknown'
  });
});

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
 *     summary: Guarda la puntuación de una partida
 *     requestBody:
 *       required: true
 *       content:
 *         application/json:
 *           schema:
 *             type: object
 *             required: [userName, points]
 *             properties:
 *               userName:
 *                 type: string
 *               points:
 *                 type: integer
 *     responses:
 *       201:
 *         description: Puntuación guardada
 *   get:
 *     summary: Obtiene el Top 10 del ranking ordenado por puntos
 *     responses:
 *       200:
 *         description: Lista ordenada por puntos descendentes
 */
app.post('/api/scores', async (req, res) => {
  try {
    const { userName, points } = req.body || {};
    if (!userName || typeof points !== 'number') {
      return res.status(400).json({ error: 'userName y points son requeridos' });
    }
    const created = await Score.create({ userName, points });

    if (rabbitChannel) {
      rabbitChannel.sendToQueue(
        'game.finished',
        Buffer.from(JSON.stringify({ userName, points, createdAt: created.createdAt })),
        { persistent: true }
      );
    }

    res.status(201).json(created);
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

app.get('/api/scores', async (_req, res) => {
  try {
    const topScores = await Score.find().sort({ points: -1, createdAt: 1 }).limit(10);
    res.json(topScores);
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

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

module.exports = { app, createGoogleAuthHandler, createQuestionsHandler };
