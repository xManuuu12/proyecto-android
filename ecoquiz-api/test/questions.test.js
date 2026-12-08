const test = require('node:test');
const assert = require('node:assert/strict');
const {
  createQuestionsHandler,
  createQuestionsImportHandler,
  parseRawQuestionsText,
  normalizeQuestionText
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

test('POST /api/questions/import returns 503 when ADMIN_IMPORT_TOKEN is not configured', async () => {
  const handler = createQuestionsImportHandler({
    getAdminToken: () => '   ',
    findExistingTexts: async () => [],
    insertQuestions: async () => []
  });
  const res = createMockRes();

  await handler({ headers: {}, body: { questions: [] } }, res);

  assert.equal(res.statusCode, 503);
  assert.ok(res.body.error);
});

test('POST /api/questions/import returns 401 when admin token is missing or invalid', async () => {
  const handler = createQuestionsImportHandler({
    getAdminToken: () => 'secret-import-token',
    findExistingTexts: async () => [],
    insertQuestions: async () => []
  });
  const res = createMockRes();

  await handler({ headers: { 'x-admin-token': 'wrong-token' }, body: { questions: [] } }, res);

  assert.equal(res.statusCode, 401);
  assert.ok(res.body.error);
});

test('POST /api/questions/import inserts valid JSON batch and deduplicates against DB and batch', async () => {
  let insertedDocs = [];
  const handler = createQuestionsImportHandler({
    getAdminToken: () => 'secret-import-token',
    findExistingTexts: async () => ['¿Qué es el compostaje?'],
    insertQuestions: async (docs) => {
      insertedDocs = docs;
      return docs;
    }
  });
  const res = createMockRes();

  await handler(
    {
      headers: { 'x-admin-token': 'secret-import-token' },
      body: {
        questions: [
          {
            text: '  ¿QUÉ ES   EL COMPOSTAJE? ',
            options: ['A', 'B', 'C', 'D'],
            correctIndex: 1,
            category: 'habitos',
            explanation: 'Duplicada con distinto formato.'
          },
          {
            text: '¿Qué es la economía circular?',
            options: ['Tirar todo', 'Reutilizar y reciclar recursos', 'Quemar residuos', 'Usar más plástico'],
            correctIndex: 1,
            category: 'Reciclaje',
            explanation: 'Busca mantener materiales en uso el mayor tiempo posible.'
          },
          {
            text: '¿qué es la economía circular?',
            options: ['Tirar todo', 'Reutilizar y reciclar recursos', 'Quemar residuos', 'Usar más plástico'],
            correctIndex: 1,
            category: 'reciclaje',
            explanation: 'Duplicada dentro del mismo lote.'
          }
        ]
      }
    },
    res
  );

  assert.equal(res.statusCode, 201);
  assert.deepEqual(res.body, { inserted: 1, skippedDuplicates: 2, total: 3 });
  assert.equal(insertedDocs.length, 1);
  assert.equal(insertedDocs[0].category, 'reciclaje');
  assert.equal(normalizeQuestionText(insertedDocs[0].text), '¿qué es la economía circular?');
});

test('POST /api/questions/import accepts Bearer token and parses rawText pipe-delimited block', async () => {
  let insertedDocs = [];
  const handler = createQuestionsImportHandler({
    getAdminToken: () => 'bearer-token-123',
    findExistingTexts: async () => [],
    insertQuestions: async (docs) => {
      insertedDocs = docs;
      return docs;
    }
  });
  const res = createMockRes();

  const rawText = [
    '# Comentario ignorado',
    '',
    '¿Qué gas absorben los árboles? | Oxígeno | CO2 | Helio | Argón | 1 | habitos | Los árboles capturan dióxido de carbono durante la fotosíntesis.',
    '¿Qué fuente es renovable? | Carbón | Diésel | Solar | Gas natural | 2 | energia | La energía solar proviene del sol y es inagotable.'
  ].join('\n');

  await handler(
    {
      headers: { authorization: 'Bearer bearer-token-123' },
      body: { rawText }
    },
    res
  );

  assert.equal(res.statusCode, 201);
  assert.deepEqual(res.body, { inserted: 2, skippedDuplicates: 0, total: 2 });
  assert.equal(insertedDocs.length, 2);
  assert.equal(insertedDocs[0].correctIndex, 1);
  assert.equal(insertedDocs[1].category, 'energia');
});

test('POST /api/questions/import returns 400 and skips insert when any question is invalid', async () => {
  let insertCalled = false;
  const handler = createQuestionsImportHandler({
    getAdminToken: () => 'secret-import-token',
    findExistingTexts: async () => [],
    insertQuestions: async () => {
      insertCalled = true;
    }
  });
  const res = createMockRes();

  await handler(
    {
      headers: { 'x-admin-token': 'secret-import-token' },
      body: {
        questions: [
          {
            text: '¿Pregunta mala?',
            options: ['A', 'B', 'C', 'D'],
            correctIndex: 5,
            category: 'invalida',
            explanation: ''
          }
        ]
      }
    },
    res
  );

  assert.equal(res.statusCode, 400);
  assert.equal(insertCalled, false);
  assert.ok(Array.isArray(res.body.details));
  assert.ok(res.body.details.length > 0);
});

test('parseRawQuestionsText reports line number errors for incomplete rows', () => {
  const parsed = parseRawQuestionsText('Pregunta incompleta | Solo dos campos');
  assert.equal(parsed.items.length, 0);
  assert.equal(parsed.errors.length, 1);
  assert.ok(parsed.errors[0].includes('Línea 1'));
});

test('POST /api/questions/import rejects rawText row with blank correctIndex instead of defaulting to 0', async () => {
  let insertCalled = false;
  const handler = createQuestionsImportHandler({
    getAdminToken: () => 'secret-import-token',
    findExistingTexts: async () => [],
    insertQuestions: async () => {
      insertCalled = true;
    }
  });
  const res = createMockRes();

  await handler(
    {
      headers: { 'x-admin-token': 'secret-import-token' },
      body: {
        rawText: '¿Pregunta sin índice? | A | B | C | D |   | reciclaje | Explicación válida.'
      }
    },
    res
  );

  assert.equal(res.statusCode, 400);
  assert.equal(insertCalled, false);
  assert.ok(res.body.details.some((d) => d.includes('correctIndex')));
});
