const test = require('node:test');
const assert = require('node:assert/strict');
const { QUESTIONS } = require('../seed');
const Question = require('../models/Question');

const VALID_CATEGORIES = ['reciclaje', 'energia', 'habitos'];

test('seed contiene 90 preguntas válidas (30 por categoría), sin duplicados, con categoría y explicación', () => {
  assert.equal(QUESTIONS.length, 90);
  assert.deepEqual(Question.VALID_CATEGORIES, VALID_CATEGORIES);

  const seenTexts = new Set();
  const categoryCounts = { reciclaje: 0, energia: 0, habitos: 0 };

  for (const [idx, q] of QUESTIONS.entries()) {
    assert.equal(typeof q.text, 'string', `Pregunta ${idx} debe tener texto`);
    const normalizedText = q.text.trim().replace(/\s+/g, ' ').toLowerCase();
    assert.ok(normalizedText.length > 0, `Pregunta ${idx} no puede estar vacía`);
    assert.ok(!seenTexts.has(normalizedText), `Pregunta duplicada: ${q.text}`);
    seenTexts.add(normalizedText);

    assert.ok(Array.isArray(q.options), `Pregunta ${idx} debe tener opciones`);
    assert.equal(q.options.length, 4, `Pregunta ${idx} debe tener 4 opciones`);
    const seenOpts = new Set();
    for (const opt of q.options) {
      assert.equal(typeof opt, 'string');
      const trimmedOpt = opt.trim();
      assert.ok(trimmedOpt.length > 0);
      assert.ok(!seenOpts.has(trimmedOpt.toLowerCase()), `Opción duplicada en pregunta ${idx}`);
      seenOpts.add(trimmedOpt.toLowerCase());
    }

    assert.ok(
      Number.isInteger(q.correctIndex) && q.correctIndex >= 0 && q.correctIndex < q.options.length,
      `correctIndex inválido en pregunta ${idx}`
    );

    assert.ok(
      VALID_CATEGORIES.includes(q.category),
      `Pregunta ${idx} tiene categoría inválida: ${q.category}`
    );
    categoryCounts[q.category] += 1;

    assert.equal(typeof q.explanation, 'string', `Pregunta ${idx} debe tener explanation`);
    assert.ok(q.explanation.trim().length >= 20, `Pregunta ${idx} debe tener una explicación educativa útil`);
  }

  for (const cat of VALID_CATEGORIES) {
    assert.equal(categoryCounts[cat], 30, `La categoría ${cat} debe tener exactamente 30 preguntas`);
  }
});

test('seed mantiene distribución equilibrada de correctIndex y evita sesgo de respuestas largas', () => {
  const indexCounts = [0, 0, 0, 0];
  let strictlyLongestCount = 0;

  for (const [idx, q] of QUESTIONS.entries()) {
    indexCounts[q.correctIndex] += 1;
    const correctLen = q.options[q.correctIndex].trim().length;
    const distractorLens = q.options
      .filter((_, optIdx) => optIdx !== q.correctIndex)
      .map((opt) => opt.trim().length);
    const maxDistractor = Math.max(...distractorLens);
    const avgDistractor = distractorLens.reduce((sum, n) => sum + n, 0) / distractorLens.length;

    if (correctLen > maxDistractor) {
      strictlyLongestCount += 1;
    }

    const ratio = correctLen / avgDistractor;
    assert.ok(
      ratio <= 1.4,
      `Pregunta ${idx} tiene respuesta correcta demasiado larga (${ratio.toFixed(2)}x vs distractores): "${q.options[q.correctIndex]}"`
    );
  }

  for (const [pos, count] of indexCounts.entries()) {
    assert.ok(
      count >= 18 && count <= 27,
      `Distribución desbalanceada para correctIndex=${pos}: ${count}/${QUESTIONS.length}`
    );
  }

  const longestRatio = strictlyLongestCount / QUESTIONS.length;
  assert.ok(
    longestRatio <= 0.35,
    `Demasiadas respuestas correctas son la opción más larga: ${(longestRatio * 100).toFixed(1)}%`
  );
});
