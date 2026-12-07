const test = require('node:test');
const assert = require('node:assert/strict');
const { createQuestionsHandler } = require('../server');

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

test('GET /api/questions returns all questions with category and explanation', async () => {
  let receivedFilter = null;
  const handler = createQuestionsHandler({
    findQuestions: async (filter) => {
      receivedFilter = filter;
      return [
        {
          _id: 'q1',
          text: '¿Pregunta 1?',
          options: ['A', 'B', 'C', 'D'],
          correctIndex: 0,
          category: 'reciclaje',
          explanation: 'Dato educativo de reciclaje.'
        }
      ];
    }
  });
  const res = createMockRes();

  await handler({ query: {} }, res);

  assert.equal(res.statusCode, 200);
  assert.deepEqual(receivedFilter, {});
  assert.deepEqual(res.body, [
    {
      id: 'q1',
      text: '¿Pregunta 1?',
      options: ['A', 'B', 'C', 'D'],
      correctIndex: 0,
      category: 'reciclaje',
      explanation: 'Dato educativo de reciclaje.'
    }
  ]);
});

test('GET /api/questions filters by valid category query param', async () => {
  let receivedFilter = null;
  const handler = createQuestionsHandler({
    findQuestions: async (filter) => {
      receivedFilter = filter;
      return [
        {
          _id: 'q2',
          text: '¿Pregunta de energía?',
          options: ['A', 'B', 'C', 'D'],
          correctIndex: 1,
          category: 'energia',
          explanation: 'Dato educativo de energía.'
        }
      ];
    }
  });
  const res = createMockRes();

  await handler({ query: { category: '  Energia ' } }, res);

  assert.equal(res.statusCode, 200);
  assert.deepEqual(receivedFilter, { category: 'energia' });
  assert.equal(res.body.length, 1);
  assert.equal(res.body[0].category, 'energia');
});

test('GET /api/questions returns 400 for invalid category query param', async () => {
  let called = false;
  const handler = createQuestionsHandler({
    findQuestions: async () => {
      called = true;
      return [];
    }
  });
  const res = createMockRes();

  await handler({ query: { category: 'invalida' } }, res);

  assert.equal(res.statusCode, 400);
  assert.equal(called, false);
  assert.ok(res.body.error);
});

test('GET /api/questions applies safe defaults for legacy documents missing category or explanation', async () => {
  const handler = createQuestionsHandler({
    findQuestions: async () => [
      {
        _id: 'legacy-1',
        text: '¿Pregunta vieja?',
        options: ['A', 'B', 'C', 'D'],
        correctIndex: 2
      }
    ]
  });
  const res = createMockRes();

  await handler({ query: {} }, res);

  assert.equal(res.statusCode, 200);
  assert.equal(res.body[0].category, 'reciclaje');
  assert.equal(res.body[0].explanation, '');
});
