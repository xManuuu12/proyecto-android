const mongoose = require('mongoose');

const scoreSchema = new mongoose.Schema({
  userId: { type: String, trim: true, index: true },
  userName: { type: String, required: true, trim: true },
  points: { type: Number, required: true, min: 0 },
  totalXp: { type: Number, default: 0, min: 0 },
  gamesPlayed: { type: Number, default: 0, min: 0 },
  hasRankedScore: { type: Boolean, default: true },
  createdAt: { type: Date, default: Date.now },
  updatedAt: { type: Date, default: Date.now }
});

module.exports = mongoose.models.Score || mongoose.model('Score', scoreSchema);
