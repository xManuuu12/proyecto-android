const test = require('node:test');
const assert = require('node:assert/strict');
const {
  createScoresPostHandler,
  createScoresXpPatchHandler,
  createPlayerProgressGetHandler,
  createScoresGetHandler,
  consolidateTopScores,
  normalizeAccountKey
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

test('normalizeAccountKey prefers trimmed userId and falls back to normalized userName', () => {
  assert.equal(normalizeAccountKey({ userId: ' google-sub-1 ', userName: 'Manuel' }), 'google-sub-1');
  assert.equal(normalizeAccountKey({ userId: '   ', userName: ' Manuel García ' }), 'name:manuel garcía');
  assert.equal(normalizeAccountKey({ userName: 'Ana' }), 'name:ana');
});

test('POST /api/scores keeps highest personal record (High Score) per account by userId', async () => {
  const store = new Map();
  let publishedEvent = null;

  const handler = createScoresPostHandler({
    upsertScore: async ({ userId, userName, points }) => {
      const existing = store.get(userId);
      const next = existing
        ? {
            ...existing,
            userName,
            points: Math.max(existing.points, points),
            updatedAt: '2026-12-07T20:05:00.000Z'
          }
        : { _id: 'id-1', userId, userName, points, createdAt: '2026-12-07T20:00:00.000Z' };
      store.set(userId, next);
      return next;
    },
    publishGameFinished: (payload) => {
      publishedEvent = payload;
      return true;
    }
  });

  const res1 = createMockRes();
  await handler({ body: { userId: 'google-123', userName: 'Manuel', points: 140 } }, res1);
  assert.equal(res1.statusCode, 201);
  assert.equal(res1.body.points, 140);

  // Lower score must preserve existing high score (140)
  const res2 = createMockRes();
  await handler({ body: { userId: 'google-123', userName: 'Manuel García', points: 80 } }, res2);
  assert.equal(res2.statusCode, 201);
  assert.equal(res2.body.points, 140);
  assert.equal(res2.body.userName, 'Manuel García');
  assert.equal(publishedEvent.points, 80);
  assert.equal(publishedEvent.bestPoints, 140);

  // Higher score must update high score (210)
  const res3 = createMockRes();
  await handler({ body: { userId: 'google-123', userName: 'Manuel García', points: 210 } }, res3);
  assert.equal(res3.statusCode, 201);
  assert.equal(res3.body.points, 210);
  assert.equal(store.size, 1);
  assert.equal(publishedEvent.points, 210);
  assert.equal(publishedEvent.bestPoints, 210);
});

test('POST /api/scores rejects negative points with 400', async () => {
  const handler = createScoresPostHandler({
    upsertScore: async () => {
      throw new Error('Should not be called');
    },
    publishGameFinished: () => true
  });
  const res = createMockRes();

  await handler({ body: { userName: 'Manuel', points: -10 } }, res);

  assert.equal(res.statusCode, 400);
  assert.ok(res.body.error);
});

test('consolidateTopScores keeps best high score per account across legacy duplicates', () => {
  const docs = [
    { userName: 'Manuel García', points: 60, createdAt: '2026-12-01T10:00:00.000Z' },
    { userName: 'Manuel García', points: 140, createdAt: '2026-12-02T10:00:00.000Z' },
    { userId: 'google-1', userName: 'Manuel García', points: 90, createdAt: '2026-12-03T10:00:00.000Z' },
    { userId: 'google-2', userName: 'Ana', points: 120, createdAt: '2026-12-01T08:00:00.000Z' },
    { userId: 'google-3', userName: 'Ana', points: 50, createdAt: '2026-12-01T09:00:00.000Z' }
  ];

  const top = consolidateTopScores(docs, 10);

  assert.equal(top.length, 3);
  assert.equal(top[0].userName, 'Manuel García');
  assert.equal(top[0].points, 140);
  assert.equal(top[1].userId, 'google-2');
  assert.equal(top[1].points, 120);
  assert.equal(top[2].userId, 'google-3');
  assert.equal(top[2].points, 50);
});

test('GET /api/scores returns unique accounts ordered descending by best score', async () => {
  const handler = createScoresGetHandler({
    findAllScores: async () => [
      { userName: 'Luis', points: 40, createdAt: '2026-12-01T10:00:00.000Z' },
      { userName: 'Luis', points: 110, createdAt: '2026-12-02T10:00:00.000Z' },
      { userId: 'sub-sofia', userName: 'Sofia', points: 100, createdAt: '2026-12-01T12:00:00.000Z' }
    ]
  });
  const res = createMockRes();

  await handler({}, res);

  assert.equal(res.statusCode, 200);
  assert.equal(res.body.length, 2);
  assert.equal(res.body[0].userName, 'Luis');
  assert.equal(res.body[0].points, 110);
  assert.equal(res.body[1].userName, 'Sofia');
  assert.equal(res.body[1].points, 100);
});

test('consolidateTopScores ignores unranked XP-only docs and exposes max totalXp for rank badge', () => {
  const docs = [
    { userId: 'sub-1', userName: 'Manuel', points: 140, totalXp: 340, hasRankedScore: true, createdAt: '2026-12-01T10:00:00Z' },
    { userId: 'sub-2', userName: 'ClassicOnly', points: 0, totalXp: 500, hasRankedScore: false, createdAt: '2026-12-01T11:00:00Z' }
  ];

  const top = consolidateTopScores(docs, 10);

  assert.equal(top.length, 1);
  assert.equal(top[0].userName, 'Manuel');
  assert.equal(top[0].points, 140);
  assert.equal(top[0].totalXp, 340);
});

test('PATCH /api/scores/xp syncs totalXp and gamesPlayed without requiring ranked score', async () => {
  let received = null;
  const handler = createScoresXpPatchHandler({
    upsertProgress: async (data) => {
      received = data;
      return { ...data, points: 140, hasRankedScore: true };
    }
  });
  const res = createMockRes();

  await handler({ body: { userId: 'sub-1', userName: 'Manuel', totalXp: 350, gamesPlayed: 5 } }, res);

  assert.equal(res.statusCode, 200);
  assert.equal(received.userId, 'sub-1');
  assert.equal(received.totalXp, 350);
  assert.equal(received.gamesPlayed, 5);
  assert.equal(res.body.totalXp, 350);
  assert.equal(res.body.bestScore, 140);
});

test('GET /api/scores/profile/:userId returns stored progress or zeroes when new', async () => {
  const foundHandler = createPlayerProgressGetHandler({
    findByUserId: async () => ({
      userId: 'sub-1',
      userName: 'Manuel',
      points: 140,
      totalXp: 350,
      gamesPlayed: 6,
      hasRankedScore: true
    })
  });
  const res1 = createMockRes();
  await foundHandler({ params: { userId: 'sub-1' } }, res1);
  assert.equal(res1.statusCode, 200);
  assert.equal(res1.body.totalXp, 350);
  assert.equal(res1.body.gamesPlayed, 6);
  assert.equal(res1.body.bestScore, 140);

  const emptyHandler = createPlayerProgressGetHandler({
    findByUserId: async () => null
  });
  const res2 = createMockRes();
  await emptyHandler({ params: { userId: 'sub-new' } }, res2);
  assert.equal(res2.statusCode, 200);
  assert.equal(res2.body.totalXp, 0);
  assert.equal(res2.body.gamesPlayed, 0);
});
