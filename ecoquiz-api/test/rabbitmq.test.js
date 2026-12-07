const test = require('node:test');
const assert = require('node:assert/strict');
const EventEmitter = require('node:events');
const {
  createRabbitMQManager,
  createScoresPostHandler,
  createHealthHandler
} = require('../server');

function createMockRes() {
  return {
    statusCode: 200,
    body: null,
    status(code) {
      this.statusCode = code;
      return this;
    },
    json(payload) {
      this.body = payload;
      return this;
    }
  };
}

function createMockLogger() {
  return {
    logs: [],
    errors: [],
    log(...args) {
      this.logs.push(args);
    },
    error(...args) {
      this.errors.push(args);
    }
  };
}

function createFakeAmqpSetup() {
  const conn = new EventEmitter();
  const channel = new EventEmitter();
  const assertedQueues = [];
  const sentMessages = [];
  const acked = [];
  const nacked = [];
  let consumerCallback = null;

  channel.assertQueue = async (queue, options) => {
    assertedQueues.push({ queue, options });
  };
  channel.consume = async (queue, onMessage) => {
    consumerCallback = { queue, onMessage };
  };
  channel.sendToQueue = (queue, content, options) => {
    sentMessages.push({ queue, content, options });
    return true;
  };
  channel.ack = (msg) => {
    acked.push(msg);
  };
  channel.nack = (msg, allUpTo, requeue) => {
    nacked.push({ msg, allUpTo, requeue });
  };
  conn.createChannel = async () => channel;

  return {
    conn,
    channel,
    assertedQueues,
    sentMessages,
    acked,
    nacked,
    getConsumer: () => consumerCallback
  };
}

test('initRabbitMQ stays disabled when RABBITMQ_URL is not configured', async () => {
  let connectCalled = false;
  const manager = createRabbitMQManager({
    getUrl: () => '   ',
    connect: async () => {
      connectCalled = true;
    },
    logger: createMockLogger()
  });

  const result = await manager.init();

  assert.equal(connectCalled, false);
  assert.equal(result.connected, false);
  assert.equal(manager.getStatus().status, 'disabled');
});

test('initRabbitMQ asserts durable queue, consumes game.finished events, and acks valid messages', async () => {
  const fake = createFakeAmqpSetup();
  const logger = createMockLogger();
  const manager = createRabbitMQManager({
    getUrl: () => 'amqps://user:pass@host/vhost',
    connect: async () => fake.conn,
    logger
  });

  const result = await manager.init();

  assert.equal(result.connected, true);
  assert.deepEqual(fake.assertedQueues, [
    { queue: 'game.finished', options: { durable: true } }
  ]);
  assert.equal(fake.getConsumer().queue, 'game.finished');
  assert.equal(manager.getStatus().status, 'connected');

  const payload = { userName: 'Manuel', points: 90, createdAt: '2026-12-07T12:00:00.000Z' };
  const msg = { content: Buffer.from(JSON.stringify(payload)) };
  fake.getConsumer().onMessage(msg);

  assert.deepEqual(fake.acked, [msg]);
  assert.equal(fake.nacked.length, 0);
  assert.equal(manager.getStatus().processedCount, 1);
  assert.equal(manager.getStatus().failedCount, 0);
  assert.ok(manager.getStatus().lastProcessedAt);
  assert.ok(
    logger.logs.some(
      (entry) => entry[0] === '[RabbitMQ] Partida finalizada:' && entry[1].userName === 'Manuel'
    )
  );
});

test('consumer handles malformed JSON with nack(msg, false, false) without crashing', async () => {
  const fake = createFakeAmqpSetup();
  const logger = createMockLogger();
  const manager = createRabbitMQManager({
    getUrl: () => 'amqps://user:pass@host/vhost',
    connect: async () => fake.conn,
    logger
  });

  await manager.init();
  const badMsg = { content: Buffer.from('{invalid-json') };

  assert.doesNotThrow(() => {
    fake.getConsumer().onMessage(badMsg);
  });

  assert.equal(fake.acked.length, 0);
  assert.deepEqual(fake.nacked, [{ msg: badMsg, allUpTo: false, requeue: false }]);
  assert.equal(manager.getStatus().processedCount, 0);
  assert.equal(manager.getStatus().failedCount, 1);
  assert.ok(logger.errors.length > 0);
});

test('consumer ignores null cancellation messages safely', async () => {
  const fake = createFakeAmqpSetup();
  const manager = createRabbitMQManager({
    getUrl: () => 'amqps://user:pass@host/vhost',
    connect: async () => fake.conn,
    logger: createMockLogger()
  });

  await manager.init();

  assert.doesNotThrow(() => {
    fake.getConsumer().onMessage(null);
  });
  assert.equal(fake.acked.length, 0);
  assert.equal(fake.nacked.length, 0);
});

test('connection and channel error/close events are handled without unhandled error crash', async () => {
  const fake = createFakeAmqpSetup();
  const logger = createMockLogger();
  const manager = createRabbitMQManager({
    getUrl: () => 'amqps://secretUser:secretPass@host/vhost',
    connect: async () => fake.conn,
    logger
  });

  await manager.init();
  assert.equal(manager.getStatus().status, 'connected');

  assert.doesNotThrow(() => {
    fake.conn.emit('error', new Error('Connection lost for amqps://secretUser:secretPass@host/vhost'));
    fake.conn.emit('close');
  });

  assert.equal(manager.getStatus().status, 'disconnected');
  const errorText = logger.errors.flat().join(' ');
  assert.equal(errorText.includes('secretPass'), false);
  assert.equal(manager.publishGameFinished({ userName: 'Ana', points: 50 }), false);
});

test('initRabbitMQ fails gracefully and redacts credentials when broker connection fails', async () => {
  const logger = createMockLogger();
  const manager = createRabbitMQManager({
    getUrl: () => 'amqps://myuser:supersecret@lemur.cloudamqp.com/vhost',
    connect: async () => {
      throw new Error('Failed to connect to amqps://myuser:supersecret@lemur.cloudamqp.com/vhost');
    },
    logger
  });

  const result = await manager.init();

  assert.equal(result.connected, false);
  assert.equal(manager.getStatus().status, 'disconnected');
  const errorText = logger.errors.flat().join(' ');
  assert.equal(errorText.includes('supersecret'), false);
});

test('publishGameFinished sends persistent JSON message and handles sendToQueue errors gracefully', async () => {
  const fake = createFakeAmqpSetup();
  const logger = createMockLogger();
  const manager = createRabbitMQManager({
    getUrl: () => 'amqps://user:pass@host/vhost',
    connect: async () => fake.conn,
    logger
  });

  await manager.init();
  const published = manager.publishGameFinished({
    userName: 'Luis',
    points: 80,
    createdAt: '2026-12-07T13:00:00.000Z'
  });

  assert.equal(published, true);
  assert.equal(fake.sentMessages.length, 1);
  assert.equal(fake.sentMessages[0].queue, 'game.finished');
  assert.deepEqual(fake.sentMessages[0].options, { persistent: true });
  assert.deepEqual(JSON.parse(fake.sentMessages[0].content.toString()), {
    userName: 'Luis',
    points: 80,
    createdAt: '2026-12-07T13:00:00.000Z'
  });
  assert.equal(manager.getStatus().publishedCount, 1);

  fake.channel.sendToQueue = () => {
    throw new Error('Channel closed');
  };
  assert.equal(manager.publishGameFinished({ userName: 'Luis', points: 80 }), false);
});

test('POST /api/scores saves score and publishes persistent game.finished event', async () => {
  let publishedPayload = null;
  const createdDoc = {
    _id: 's1',
    userName: 'Manuel',
    points: 100,
    createdAt: '2026-12-07T14:00:00.000Z'
  };
  const handler = createScoresPostHandler({
    createScore: async () => createdDoc,
    publishGameFinished: (payload) => {
      publishedPayload = payload;
      return true;
    }
  });
  const res = createMockRes();

  await handler({ body: { userName: 'Manuel', points: 100 } }, res);

  assert.equal(res.statusCode, 201);
  assert.deepEqual(res.body, createdDoc);
  assert.deepEqual(publishedPayload, {
    userName: 'Manuel',
    points: 100,
    createdAt: '2026-12-07T14:00:00.000Z'
  });
});

test('POST /api/scores remains non-blocking and returns 201 even if RabbitMQ publish throws', async () => {
  const createdDoc = {
    _id: 's2',
    userName: 'Sofia',
    points: 70,
    createdAt: '2026-12-07T15:00:00.000Z'
  };
  const logger = createMockLogger();
  const handler = createScoresPostHandler({
    createScore: async () => createdDoc,
    publishGameFinished: () => {
      throw new Error('Broker unreachable');
    },
    logger
  });
  const res = createMockRes();

  await handler({ body: { userName: 'Sofia', points: 70 } }, res);

  assert.equal(res.statusCode, 201);
  assert.deepEqual(res.body, createdDoc);
  assert.ok(logger.errors.length > 0);
});

test('POST /api/scores preserves 400 validation when userName or points is missing', async () => {
  let createCalled = false;
  const handler = createScoresPostHandler({
    createScore: async () => {
      createCalled = true;
    },
    publishGameFinished: () => true
  });
  const res = createMockRes();

  await handler({ body: { userName: '', points: 'not-a-number' } }, res);

  assert.equal(res.statusCode, 400);
  assert.equal(createCalled, false);
  assert.ok(res.body.error);
});

test('GET /health preserves existing fields and includes rabbitmq status', () => {
  const handler = createHealthHandler({
    getDbReadyState: () => 1,
    getRabbitStatus: () => ({
      status: 'connected',
      queue: 'game.finished',
      publishedCount: 3,
      processedCount: 3,
      failedCount: 0,
      lastProcessedAt: '2026-12-07T15:00:00.000Z'
    })
  });
  const res = createMockRes();

  handler({}, res);

  assert.equal(res.statusCode, 200);
  assert.equal(res.body.status, 'ok');
  assert.equal(res.body.service, 'ecoquiz-api');
  assert.equal(res.body.database, 'connected');
  assert.deepEqual(res.body.rabbitmq, {
    status: 'connected',
    queue: 'game.finished',
    publishedCount: 3,
    processedCount: 3,
    failedCount: 0,
    lastProcessedAt: '2026-12-07T15:00:00.000Z'
  });
});
