const mongoose = require('mongoose');

const scoreSchema = new mongoose.Schema({
  userName: { type: String, required: true, trim: true },
  points: { type: Number, required: true, min: 0 },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.models.Score || mongoose.model('Score', scoreSchema);
