const test = require('node:test');
const assert = require('node:assert/strict');
const { createGoogleAuthHandler } = require('../server');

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

test('POST /api/auth/google returns 400 when idToken is missing', async () => {
  const handler = createGoogleAuthHandler({
    getClientId: () => 'test-client-id.apps.googleusercontent.com',
    verifyIdToken: async () => {
      throw new Error('should not be called');
    }
  });
  const res = createMockRes();

  await handler({ body: {} }, res);

  assert.equal(res.statusCode, 400);
  assert.ok(res.body.error);
});

test('POST /api/auth/google returns 500 when GOOGLE_WEB_CLIENT_ID is not configured', async () => {
  let called = false;
  const handler = createGoogleAuthHandler({
    getClientId: () => '',
    verifyIdToken: async () => {
      called = true;
    }
  });
  const res = createMockRes();

  await handler({ body: { idToken: 'fake-token' } }, res);

  assert.equal(res.statusCode, 500);
  assert.equal(called, false);
  assert.ok(res.body.error);
});

test('POST /api/auth/google returns 401 when token verification fails', async () => {
  const handler = createGoogleAuthHandler({
    getClientId: () => 'test-client-id.apps.googleusercontent.com',
    verifyIdToken: async () => {
      throw new Error('Wrong recipient, payload audience != requiredAudience');
    }
  });
  const res = createMockRes();

  await handler({ body: { idToken: 'invalid-token' } }, res);

  assert.equal(res.statusCode, 401);
  assert.ok(res.body.error);
  assert.match(res.body.details, /audience/i);
});

test('POST /api/auth/google returns 200 and user profile when token is valid', async () => {
  let receivedArgs = null;
  const handler = createGoogleAuthHandler({
    getClientId: () => 'expected-web-client-id.apps.googleusercontent.com',
    verifyIdToken: async (args) => {
      receivedArgs = args;
      return {
        getPayload: () => ({
          sub: 'google-sub-123',
          name: 'Manuel Rivera',
          email: 'manuel@example.com',
          picture: 'https://example.com/avatar.png'
        })
      };
    }
  });
  const res = createMockRes();

  await handler({ body: { idToken: 'valid-id-token' } }, res);

  assert.equal(res.statusCode, 200);
  assert.deepEqual(receivedArgs, {
    idToken: 'valid-id-token',
    audience: 'expected-web-client-id.apps.googleusercontent.com'
  });
  assert.deepEqual(res.body, {
    user: {
      id: 'google-sub-123',
      name: 'Manuel Rivera',
      email: 'manuel@example.com',
      photoUrl: 'https://example.com/avatar.png'
    }
  });
});

test('POST /api/auth/google does not leak raw idToken in logs when verification fails', async () => {
  const token = 'eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiIxMjMifQ.secretSignature';
  const logs = [];
  const handler = createGoogleAuthHandler({
    getClientId: () => 'test-client-id.apps.googleusercontent.com',
    verifyIdToken: async () => {
      throw new Error('Invalid token signature: ' + token);
    },
    logger: {
      log: (...args) => logs.push(args.join(' ')),
      warn: (...args) => logs.push(args.join(' '))
    }
  });
  const res = createMockRes();

  await handler({ body: { idToken: token } }, res);

  assert.equal(res.statusCode, 401);
  assert.equal(logs.some((line) => line.includes(token)), false);
  assert.equal(logs.some((line) => line.includes('eyJhbGciOiJSUzI1NiJ9')), false);
});

test('POST /api/auth/google returns 500 when GOOGLE_WEB_CLIENT_ID is whitespace-only', async () => {
  let called = false;
  const handler = createGoogleAuthHandler({
    getClientId: () => '   ',
    verifyIdToken: async () => {
      called = true;
    }
  });
  const res = createMockRes();

  await handler({ body: { idToken: 'fake-token' } }, res);

  assert.equal(res.statusCode, 500);
  assert.equal(called, false);
});
