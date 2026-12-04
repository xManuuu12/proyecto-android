const test = require('node:test');
const assert = require('node:assert/strict');
const { QUESTIONS } = require('../seed');

test('seed contiene exactamente 30 preguntas válidas y sin duplicados', () => {
  assert.equal(QUESTIONS.length, 30);

  const seenTexts = new Set();
  for (const [idx, q] of QUESTIONS.entries()) {
    assert.equal(typeof q.text, 'string', `Pregunta ${idx} debe tener texto`);
    assert.ok(q.text.trim().length > 0, `Pregunta ${idx} no puede estar vacía`);
    assert.ok(!seenTexts.has(q.text.trim()), `Pregunta duplicada: ${q.text}`);
    seenTexts.add(q.text.trim());

    assert.ok(Array.isArray(q.options), `Pregunta ${idx} debe tener opciones`);
    assert.equal(q.options.length, 4, `Pregunta ${idx} debe tener 4 opciones`);
    for (const opt of q.options) {
      assert.equal(typeof opt, 'string');
      assert.ok(opt.trim().length > 0);
    }

    assert.ok(
      Number.isInteger(q.correctIndex) && q.correctIndex >= 0 && q.correctIndex < q.options.length,
      `correctIndex inválido en pregunta ${idx}`
    );
  }
});
