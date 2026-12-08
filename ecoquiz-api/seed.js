require('dotenv').config();
const mongoose = require('mongoose');
const Question = require('./models/Question');
const QUESTIONS = require('./data/questions.json');

async function run() {
  if (!process.env.MONGO_URI) {
    console.error('Falta MONGO_URI en .env');
    process.exit(1);
  }
  await mongoose.connect(process.env.MONGO_URI, { serverSelectionTimeoutMS: 10000 });
  await Question.deleteMany({});
  await Question.insertMany(QUESTIONS);
  console.log(`Se insertaron ${QUESTIONS.length} preguntas en MongoDB Atlas.`);
  await mongoose.disconnect();
}

if (require.main === module) {
  run().catch((err) => {
    console.error(err);
    process.exit(1);
  });
}

module.exports = { QUESTIONS, run };
