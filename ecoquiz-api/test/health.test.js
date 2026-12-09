const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { createHealthHandler } = require('../server');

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

test('GET /health handler returns HTTP 200 with status, database and rabbitmq object', async () => {
  const handler = createHealthHandler({
    getDbState: () => 1,
    getRabbitInfo: () => ({
      connected: true,
      status: 'connected',
      queue: 'game.finished',
      published: 0,
      processed: 0,
      failed: 0,
      lastProcessedAt: null
    })
  });

  const req = {};
  const res = createMockRes();

  await handler(req, res);

  assert.equal(res.statusCode, 200);
  assert.equal(typeof res.body, 'object');
  assert.notEqual(res.body, null);
  assert.ok('status' in res.body);
  assert.ok('database' in res.body);
  assert.ok('rabbitmq' in res.body);
  assert.equal(typeof res.body.rabbitmq, 'object');
  assert.notEqual(res.body.rabbitmq, null);
});

test('Swagger /api-docs and core API routes are configured in server.js', () => {
  const serverPath = path.join(__dirname, '..', 'server.js');
  const source = fs.readFileSync(serverPath, 'utf8');

  assert.ok(source.includes('/api-docs'), 'Expected /api-docs route in server.js');
  assert.ok(source.includes('swagger'), 'Expected Swagger configuration in server.js');
  assert.ok(source.includes('/api/questions'), 'Expected /api/questions route in server.js');
  assert.ok(source.includes('/api/scores'), 'Expected /api/scores route in server.js');
  assert.ok(source.includes('/api/auth/google'), 'Expected /api/auth/google route in server.js');
});
