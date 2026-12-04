const mongoose = require('mongoose');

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
  correctIndex: { type: Number, required: true, min: 0 }
});

module.exports = mongoose.models.Question || mongoose.model('Question', questionSchema);
