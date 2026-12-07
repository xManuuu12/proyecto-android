require('dotenv').config();
const mongoose = require('mongoose');
const Question = require('./models/Question');

const QUESTIONS = [
  {
    text: '¿En qué contenedor se depositan las botellas de plástico y latas?',
    options: ['Amarillo', 'Azul', 'Verde', 'Orgánico'],
    correctIndex: 0,
    category: 'reciclaje',
    explanation: 'El contenedor amarillo reúne envases de plástico, latas y briks para facilitar su clasificación y reciclaje.'
  },
  {
    text: '¿Cuánto tiempo puede tardar en degradarse una botella de plástico PET?',
    options: ['5 años', '50 años', 'Más de 450 años', '10 años'],
    correctIndex: 2,
    category: 'reciclaje',
    explanation: 'Una botella PET puede tardar más de 450 años en descomponerse y fragmentarse en microplásticos en el ambiente.'
  },
  {
    text: '¿Qué contenedor se usa para reciclar papel y cartón limpios?',
    options: ['Verde', 'Azul', 'Amarillo', 'Gris'],
    correctIndex: 1,
    category: 'reciclaje',
    explanation: 'El papel y el cartón limpios y secos van al contenedor azul para reciclarse en nuevas fibras y evitar talar árboles.'
  },
  {
    text: '¿Cuál de las 3R tiene mayor impacto positivo para el planeta?',
    options: ['Reciclar', 'Reutilizar', 'Reducir', 'Reemplazar'],
    correctIndex: 2,
    category: 'habitos',
    explanation: 'Reducir el consumo evita fabricar, transportar y desechar productos nuevos, generando el mayor ahorro ambiental.'
  },
  {
    text: '¿Dónde se deben desechar las pilas y baterías usadas?',
    options: ['Basura común', 'Contenedor amarillo', 'Punto limpio o centro de acopio', 'Contenedor verde'],
    correctIndex: 2,
    category: 'reciclaje',
    explanation: 'Las pilas contienen metales pesados tóxicos; llevarlas a un punto limpio evita contaminar suelos y mantos acuíferos.'
  },
  {
    text: '¿Qué porcentaje aproximado de energía se ahorra al reciclar aluminio frente a fabricarlo nuevo?',
    options: ['10%', '35%', '60%', '95%'],
    correctIndex: 3,
    category: 'energia',
    explanation: 'Reciclar aluminio ahorra hasta un 95% de la energía necesaria para extraerlo y refinarlo desde la bauxita.'
  },
  {
    text: '¿Qué debemos hacer con el aceite de cocina usado?',
    options: [
      'Tirarlo por el fregadero',
      'Guardarlo en una botella y llevarlo a un punto limpio',
      'Mezclarlo con agua caliente',
      'Echarlo en las plantas'
    ],
    correctIndex: 1,
    category: 'reciclaje',
    explanation: 'Almacenar el aceite frío en una botella cerrada y llevarlo a acopio evita obstruir tuberías y permite producir biodiésel.'
  },
  {
    text: '¿Qué material se puede reciclar infinitas veces sin perder calidad?',
    options: ['Papel', 'Vidrio', 'Plástico PET', 'Cartón'],
    correctIndex: 1,
    category: 'reciclaje',
    explanation: 'El vidrio es 100% reciclable y conserva intactas sus propiedades físicas aunque se funda infinitas veces.'
  },
  {
    text: '¿Qué acción reduce más el consumo eléctrico en casa?',
    options: [
      'Dejar cargadores enchufados',
      'Usar focos LED y desconectar equipos en standby',
      'Subir la calefacción',
      'Lavar con agua muy caliente'
    ],
    correctIndex: 1,
    category: 'energia',
    explanation: 'Los focos LED consumen hasta 80% menos electricidad que los incandescentes y desconectar aparatos elimina el gasto oculto.'
  },
  {
    text: '¿Qué es el compostaje?',
    options: [
      'Quemar residuos orgánicos',
      'Transformar restos orgánicos en abono natural',
      'Compactar botellas de plástico',
      'Filtrar agua de lluvia'
    ],
    correctIndex: 1,
    category: 'habitos',
    explanation: 'El compostaje descompone restos vegetales en abono rico en nutrientes y reduce las emisiones de metano en rellenos sanitarios.'
  },
  {
    text: '¿Qué contenedor se utiliza para botellas y frascos de vidrio?',
    options: ['Azul', 'Amarillo', 'Verde', 'Marrón'],
    correctIndex: 2,
    category: 'reciclaje',
    explanation: 'El contenedor verde está destinado exclusivamente a envases de vidrio, como botellas y frascos sin tapa metálica.'
  },
  {
    text: '¿Las cajas de pizza manchadas de grasa se pueden reciclar en el contenedor azul?',
    options: [
      'Sí, siempre',
      'No, el cartón sucio de grasa contamina el reciclaje de papel',
      'Solo si son grandes',
      'Sí, si se doblan bien'
    ],
    correctIndex: 1,
    category: 'reciclaje',
    explanation: 'La grasa impide separar las fibras de celulosa en el proceso industrial; solo recicla la parte limpia del cartón.'
  },
  {
    text: '¿Cuántos litros de agua puede contaminar un solo litro de aceite usado?',
    options: ['10 litros', '100 litros', 'Hasta 1,000 litros', '5 litros'],
    correctIndex: 2,
    category: 'energia',
    explanation: 'Un litro de aceite forma una película superficial que bloquea el oxígeno y puede contaminar hasta 1,000 litros de agua.'
  },
  {
    text: '¿Qué significa la huella de carbono?',
    options: [
      'La cantidad de árboles en un bosque',
      'El total de gases de efecto invernadero emitidos por una persona o actividad',
      'El peso de la basura reciclada',
      'La temperatura media de una ciudad'
    ],
    correctIndex: 1,
    category: 'energia',
    explanation: 'Medir la huella de carbono permite identificar qué hábitos de transporte, energía y consumo generan más emisiones de CO2.'
  },
  {
    text: '¿Cuál es el medio de transporte urbano con menor huella de carbono?',
    options: ['Automóvil particular', 'Motocicleta', 'Bicicleta o caminar', 'Avión'],
    correctIndex: 2,
    category: 'habitos',
    explanation: 'Caminar o desplazarse en bicicleta genera cero emisiones directas y mejora tanto la calidad del aire como la salud.'
  },
  {
    text: '¿Qué tipo de bolsa es más sostenible para hacer las compras?',
    options: ['Bolsa plástica de un solo uso', 'Bolsa de tela reutilizable', 'Doble bolsa plástica', 'Bolsa de unicel'],
    correctIndex: 1,
    category: 'habitos',
    explanation: 'Una bolsa de tela reutilizable puede reemplazar cientos de bolsas plásticas desechables a lo largo de su vida útil.'
  },
  {
    text: '¿Qué debemos hacer con los medicamentos caducados?',
    options: [
      'Tirarlos al inodoro',
      'Botarlos a la basura común',
      'Llevarlos a un punto de recolección en farmacias',
      'Guardarlos para después'
    ],
    correctIndex: 2,
    category: 'reciclaje',
    explanation: 'Los puntos seguros en farmacias garantizan una destrucción controlada y evitan que compuestos químicos contaminen el agua.'
  },
  {
    text: '¿Por qué es importante enjuagar ligeramente los envases antes de reciclarlos?',
    options: [
      'Para que pesen más',
      'Para evitar malos olores y contaminación de otros materiales',
      'No es necesario nunca',
      'Para cambiar su color'
    ],
    correctIndex: 1,
    category: 'reciclaje',
    explanation: 'Retirar restos de comida evita que se echen a perder lotes completos de reciclaje y mejora la higiene en las plantas de separación.'
  },
  {
    text: '¿Qué residuo NO debe ir al compost doméstico?',
    options: ['Cáscaras de fruta', 'Posos de café', 'Plásticos y metales', 'Hojas secas'],
    correctIndex: 2,
    category: 'habitos',
    explanation: 'Los plásticos y metales no son biodegradables y contaminan el abono resultante; el compost solo acepta materia orgánica adecuada.'
  },
  {
    text: '¿Qué es la economía circular?',
    options: [
      'Comprar y tirar productos rápido',
      'Un modelo que busca reducir, reutilizar y reciclar para extender la vida útil de los recursos',
      'Vender productos solo en tiendas locales',
      'Usar monedas recicladas'
    ],
    correctIndex: 1,
    category: 'habitos',
    explanation: 'La economía circular diseña productos duraderos, reparables y reciclables para minimizar residuos desde el origen.'
  },
  {
    text: '¿Qué son los residuos RAEE?',
    options: [
      'Residuos agrícolas',
      'Residuos de aparatos eléctricos y electrónicos',
      'Residuos de agua embotellada',
      'Residuos de aluminio escolar'
    ],
    correctIndex: 1,
    category: 'reciclaje',
    explanation: 'Los RAEE incluyen celulares, cables y electrodomésticos; su reciclaje especializado recupera metales valiosos y controla sustancias peligrosas.'
  },
  {
    text: '¿Cuál es el hábito que ahorra más agua en el baño?',
    options: [
      'Ducharse en 5 minutos en lugar de 15',
      'Dejar la llave abierta al cepillarse',
      'Llenar la tina todos los días',
      'Usar agua hirviendo'
    ],
    correctIndex: 0,
    category: 'energia',
    explanation: 'Acortar la ducha de 15 a 5 minutos ahorra más de 100 litros de agua y reduce la energía usada para calentarla.'
  },
  {
    text: '¿Qué energía se considera renovable?',
    options: ['Carbón', 'Petróleo', 'Energía solar y eólica', 'Gas natural'],
    correctIndex: 2,
    category: 'energia',
    explanation: 'La energía solar y la eólica provienen de fuentes inagotables y generan electricidad con emisiones mínimas de carbono.'
  },
  {
    text: '¿Qué se debe hacer con las tapas plásticas de las botellas?',
    options: [
      'Tirarlas a la calle',
      'Reciclarlas junto con los plásticos o donarlas a campañas de acopio',
      'Ponerlas en el vidrio',
      'Quemarlas'
    ],
    correctIndex: 1,
    category: 'reciclaje',
    explanation: 'Las tapas suelen ser de polipropileno de alta calidad; reciclarlas o donarlas evita que terminen dañando la fauna.'
  },
  {
    text: '¿Por qué conviene comprar productos de temporada y locales?',
    options: [
      'Tienen más empaque plástico',
      'Reducen emisiones por transporte y refrigeración prolongada',
      'Siempre vienen congelados',
      'Usan más pesticidas'
    ],
    correctIndex: 1,
    category: 'habitos',
    explanation: 'Los alimentos locales de temporada recorren menos kilómetros y requieren menos energía en cámaras frigoríficas e invernaderos.'
  },
  {
    text: '¿Cuánto tarda aproximadamente en descomponerse una lata de aluminio en la naturaleza?',
    options: ['1 mes', '1 año', 'Entre 200 y 500 años', '10 años'],
    correctIndex: 2,
    category: 'reciclaje',
    explanation: 'Una lata abandonada tarda siglos en degradarse, pero reciclada puede volver a convertirse en una lata nueva en unos 60 días.'
  },
  {
    text: '¿Qué es el "consumo fantasma" de electricidad?',
    options: [
      'Luz solar nocturna',
      'Energía que consumen los aparatos enchufados aunque estén apagados',
      'Electricidad de los focos LED',
      'Cortes de luz inesperados'
    ],
    correctIndex: 1,
    category: 'energia',
    explanation: 'Los equipos en modo espera pueden representar hasta el 10% del recibo eléctrico mensual si permanecen conectados.'
  },
  {
    text: '¿Qué podemos hacer con la ropa en buen estado que ya no usamos?',
    options: [
      'Tirarla a la basura orgánica',
      'Donarla, intercambiarla o venderla de segunda mano',
      'Quemarla',
      'Guardarla húmeda'
    ],
    correctIndex: 1,
    category: 'habitos',
    explanation: 'Extender la vida útil de una prenda reduce el enorme consumo de agua y emisiones de la industria textil.'
  },
  {
    text: '¿Dónde se deben depositar los envases Tetra Pak (cartón de leche o jugo)?',
    options: ['Contenedor amarillo (envases)', 'Contenedor verde', 'Orgánico', 'Vidrio'],
    correctIndex: 0,
    category: 'reciclaje',
    explanation: 'Los envases Tetra Pak combinan cartón, plástico y aluminio, por lo que se separan en el contenedor amarillo de envases.'
  },
  {
    text: '¿Qué beneficio principal aporta plantar árboles nativos en la ciudad?',
    options: [
      'Aumentan el calor urbano',
      'Absorben CO2, dan sombra y favorecen la biodiversidad local',
      'Consumen demasiada electricidad',
      'Impiden el reciclaje'
    ],
    correctIndex: 1,
    category: 'habitos',
    explanation: 'Los árboles nativos requieren menos riego, reducen las islas de calor urbanas y brindan refugio a polinizadores y aves.'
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
