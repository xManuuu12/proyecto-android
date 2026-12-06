const mongoose = require('mongoose');

const VALID_CATEGORIES = ['reciclaje', 'energia', 'habitos'];

const questionSchema = new mongoose.Schema({
  text: { type: String, required: true, trim: true },
  options: {
    type: [String],
    required: true,
    validate: {
      validator: (arr) => Array.isArray(arr) && arr.length >= 2,
      message: 'Cada pregunta debe tener al menos 2 opciones'
    }
  },
  correctIndex: { type: Number, required: true, min: 0 },
  category: {
    type: String,
    required: true,
    enum: VALID_CATEGORIES,
    trim: true
  },
  explanation: {
    type: String,
    required: true,
    trim: true
  }
});

const Question = mongoose.models.Question || mongoose.model('Question', questionSchema);
Question.VALID_CATEGORIES = VALID_CATEGORIES;

module.exports = Question;
