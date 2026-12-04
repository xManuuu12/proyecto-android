require('dotenv').config();
const mongoose = require('mongoose');
const Question = require('./models/Question');

const QUESTIONS = [
  {
    text: '¿En qué contenedor se depositan las botellas de plástico y latas?',
    options: ['Amarillo', 'Azul', 'Verde', 'Orgánico'],
    correctIndex: 0
  },
  {
    text: '¿Cuánto tiempo puede tardar en degradarse una botella de plástico PET?',
    options: ['5 años', '50 años', 'Más de 450 años', '10 años'],
    correctIndex: 2
  },
  {
    text: '¿Qué contenedor se usa para reciclar papel y cartón limpios?',
    options: ['Verde', 'Azul', 'Amarillo', 'Gris'],
    correctIndex: 1
  },
  {
    text: '¿Cuál de las 3R tiene mayor impacto positivo para el planeta?',
    options: ['Reciclar', 'Reutilizar', 'Reducir', 'Reemplazar'],
    correctIndex: 2
  },
  {
    text: '¿Dónde se deben desechar las pilas y baterías usadas?',
    options: ['Basura común', 'Contenedor amarillo', 'Punto limpio o centro de acopio', 'Contenedor verde'],
    correctIndex: 2
  },
  {
    text: '¿Qué porcentaje aproximado de energía se ahorra al reciclar aluminio frente a fabricarlo nuevo?',
    options: ['10%', '35%', '60%', '95%'],
    correctIndex: 3
  },
  {
    text: '¿Qué debemos hacer con el aceite de cocina usado?',
    options: [
      'Tirarlo por el fregadero',
      'Guardarlo en una botella y llevarlo a un punto limpio',
      'Mezclarlo con agua caliente',
      'Echarlo en las plantas'
    ],
    correctIndex: 1
  },
  {
    text: '¿Qué material se puede reciclar infinitas veces sin perder calidad?',
    options: ['Papel', 'Vidrio', 'Plástico PET', 'Cartón'],
    correctIndex: 1
  },
  {
    text: '¿Qué acción reduce más el consumo eléctrico en casa?',
    options: [
      'Dejar cargadores enchufados',
      'Usar focos LED y desconectar equipos en standby',
      'Subir la calefacción',
      'Lavar con agua muy caliente'
    ],
    correctIndex: 1
  },
  {
    text: '¿Qué es el compostaje?',
    options: [
      'Quemar residuos orgánicos',
      'Transformar restos orgánicos en abono natural',
      'Compactar botellas de plástico',
      'Filtrar agua de lluvia'
    ],
    correctIndex: 1
  },
  {
    text: '¿Qué contenedor se utiliza para botellas y frascos de vidrio?',
    options: ['Azul', 'Amarillo', 'Verde', 'Marrón'],
    correctIndex: 2
  },
  {
    text: '¿Las cajas de pizza manchadas de grasa se pueden reciclar en el contenedor azul?',
    options: [
      'Sí, siempre',
      'No, el cartón sucio de grasa contamina el reciclaje de papel',
      'Solo si son grandes',
      'Sí, si se doblan bien'
    ],
    correctIndex: 1
  },
  {
    text: '¿Cuántos litros de agua puede contaminar un solo litro de aceite usado?',
    options: ['10 litros', '100 litros', 'Hasta 1,000 litros', '5 litros'],
    correctIndex: 2
  },
  {
    text: '¿Qué significa la huella de carbono?',
    options: [
      'La cantidad de árboles en un bosque',
      'El total de gases de efecto invernadero emitidos por una persona o actividad',
      'El peso de la basura reciclada',
      'La temperatura media de una ciudad'
    ],
    correctIndex: 1
  },
  {
    text: '¿Cuál es el medio de transporte urbano con menor huella de carbono?',
    options: ['Automóvil particular', 'Motocicleta', 'Bicicleta o caminar', 'Avión'],
    correctIndex: 2
  },
  {
    text: '¿Qué tipo de bolsa es más sostenible para hacer las compras?',
    options: ['Bolsa plástica de un solo uso', 'Bolsa de tela reutilizable', 'Doble bolsa plástica', 'Bolsa de unicel'],
    correctIndex: 1
  },
  {
    text: '¿Qué debemos hacer con los medicamentos caducados?',
    options: [
      'Tirarlos al inodoro',
      'Botarlos a la basura común',
      'Llevarlos a un punto de recolección en farmacias',
      'Guardarlos para después'
    ],
    correctIndex: 2
  },
  {
    text: '¿Por qué es importante enjuagar ligeramente los envases antes de reciclarlos?',
    options: [
      'Para que pesen más',
      'Para evitar malos olores y contaminación de otros materiales',
      'No es necesario nunca',
      'Para cambiar su color'
    ],
    correctIndex: 1
  },
  {
    text: '¿Qué residuo NO debe ir al compost doméstico?',
    options: ['Cáscaras de fruta', 'Posos de café', 'Plásticos y metales', 'Hojas secas'],
    correctIndex: 2
  },
  {
    text: '¿Qué es la economía circular?',
    options: [
      'Comprar y tirar productos rápido',
      'Un modelo que busca reducir, reutilizar y reciclar para extender la vida útil de los recursos',
      'Vender productos solo en tiendas locales',
      'Usar monedas recicladas'
    ],
    correctIndex: 1
  },
  {
    text: '¿Qué son los residuos RAEE?',
    options: [
      'Residuos agrícolas',
      'Residuos de aparatos eléctricos y electrónicos',
      'Residuos de agua embotellada',
      'Residuos de aluminio escolar'
    ],
    correctIndex: 1
  },
  {
    text: '¿Cuál es el hábito que ahorra más agua en el baño?',
    options: [
      'Ducharse en 5 minutos en lugar de 15',
      'Dejar la llave abierta al cepillarse',
      'Llenar la tina todos los días',
      'Usar agua hirviendo'
    ],
    correctIndex: 0
  },
  {
    text: '¿Qué energía se considera renovable?',
    options: ['Carbón', 'Petróleo', 'Energía solar y eólica', 'Gas natural'],
    correctIndex: 2
  },
  {
    text: '¿Qué se debe hacer con las tapas plásticas de las botellas?',
    options: [
      'Tirarlas a la calle',
      'Reciclarlas junto con los plásticos o donarlas a campañas de acopio',
      'Ponerlas en el vidrio',
      'Quemarlas'
    ],
    correctIndex: 1
  },
  {
    text: '¿Por qué conviene comprar productos de temporada y locales?',
    options: [
      'Tienen más empaque plástico',
      'Reducen emisiones por transporte y refrigeración prolongada',
      'Siempre vienen congelados',
      'Usan más pesticidas'
    ],
    correctIndex: 1
  },
  {
    text: '¿Cuánto tarda aproximadamente en descomponerse una lata de aluminio en la naturaleza?',
    options: ['1 mes', '1 año', 'Entre 200 y 500 años', '10 años'],
    correctIndex: 2
  },
  {
    text: '¿Qué es el "consumo fantasma" de electricidad?',
    options: [
      'Luz solar nocturna',
      'Energía que consumen los aparatos enchufados aunque estén apagados',
      'Electricidad de los focos LED',
      'Cortes de luz inesperados'
    ],
    correctIndex: 1
  },
  {
    text: '¿Qué podemos hacer con la ropa en buen estado que ya no usamos?',
    options: [
      'Tirarla a la basura orgánica',
      'Donarla, intercambiarla o venderla de segunda mano',
      'Quemarla',
      'Guardarla húmeda'
    ],
    correctIndex: 1
  },
  {
    text: '¿Dónde se deben depositar los envases Tetra Pak (cartón de leche o jugo)?',
    options: ['Contenedor amarillo (envases)', 'Contenedor verde', 'Orgánico', 'Vidrio'],
    correctIndex: 0
  },
  {
    text: '¿Qué beneficio principal aporta plantar árboles nativos en la ciudad?',
    options: [
      'Aumentan el calor urbano',
      'Absorben CO2, dan sombra y favorecen la biodiversidad local',
      'Consumen demasiada electricidad',
      'Impiden el reciclaje'
    ],
    correctIndex: 1
  }
];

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
