const test = require('node:test');
const assert = require('node:assert/strict');
const { QUESTIONS } = require('../seed');
const Question = require('../models/Question');

const VALID_CATEGORIES = ['reciclaje', 'energia', 'habitos'];

test('seed contiene exactamente 30 preguntas válidas, sin duplicados, con categoría y explicación', () => {
  assert.equal(QUESTIONS.length, 30);
  assert.deepEqual(Question.VALID_CATEGORIES, VALID_CATEGORIES);

  const seenTexts = new Set();
  const seenCategories = new Set();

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

    assert.ok(
      VALID_CATEGORIES.includes(q.category),
      `Pregunta ${idx} tiene categoría inválida: ${q.category}`
    );
    seenCategories.add(q.category);

    assert.equal(typeof q.explanation, 'string', `Pregunta ${idx} debe tener explanation`);
    assert.ok(q.explanation.trim().length >= 20, `Pregunta ${idx} debe tener una explicación educativa útil`);
  }

  for (const cat of VALID_CATEGORIES) {
    assert.ok(seenCategories.has(cat), `Faltan preguntas de la categoría ${cat}`);
  }
});
