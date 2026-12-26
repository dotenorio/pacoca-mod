// Gera a estrutura da Doceria (casa de 9 x 9 e o canavial ao lado) no formato .nbt de template do Minecraft 26.3.
// Uso: node tools/gerar-doceria.js ./nbt.js src/main/resources/data/pacoca/structure/vila_doceira/doceria.nbt
const { write, read } = require(process.argv[2]); const fs = require('fs');
const SX = 9, SY = 6, SZ = 9;   // a casa
const SZ_TOTAL = 15;           // casa + canavial (z = 9 a 14)
// A entrada: 3 colunas à frente da casa (x = -3 a -1). O molde não aceita posição negativa, então tudo anda
// 3 para o lado na hora de gravar (o mesmo ENTRADA está em VilaDoceira.java).
const ENTRADA = 3;
// Altura declarada do molde, bem maior que a casa: reserva o espaço de cima. Sem isso, numa encosta, uma rua
// mais alta passava por cima da casa e, ao descer até o terreno, trocava o piso por terra.
const RESERVA = 24;
const grid = new Map(); const key = (x, y, z) => `${x},${y},${z}`;
const B = (id, properties) => ({ id: 'minecraft:' + id, properties });
const set = (x, y, z, st, nbt) => grid.set(key(x, y, z), { st, nbt });

// 1) Tudo começa como ar (limpa o terreno dentro da caixa)
for (let x = -ENTRADA; x < SX; x++) for (let y = 0; y < SY; y++) for (let z = 0; z < SZ_TOTAL; z++) set(x, y, z, B('air'));
// 2) Chão (y=0): x=-3..0 é a entrada, com as saídas de rua; casa ocupa x=1..8
for (let x = -ENTRADA; x <= 0; x++) for (let z = 0; z < SZ_TOTAL; z++) set(x, 0, z, B('grass_block', { snowy: 'false' }));
for (let x = 1; x < SX; x++) for (let z = 0; z < SZ; z++) {
  const edge = x === 1 || x === 8 || z === 0 || z === 8;
  set(x, 0, z, edge ? B('stone_bricks') : ((x + z) % 2 ? B('cherry_planks') : B('birch_planks')));
}
// 3) Paredes (y=1..3): troncos de cerejeira nos cantos, terracota branca, vitrais rosa
for (let x = 1; x < SX; x++) for (let z = 0; z < SZ; z++) for (let y = 1; y <= 3; y++) {
  const ex = x === 1 || x === 8, ez = z === 0 || z === 8;
  if (!ex && !ez) continue;
  if (ex && ez) { set(x, y, z, B('stripped_cherry_log', { axis: 'y' })); continue; }
  const window = y === 2 && ((ez && (x === 3 || x === 6)) || (ex && (z === 2 || z === 6)));
  set(x, y, z, window ? B('pink_stained_glass') : B('white_terracotta'));
}
// Porta de entrada (parede oeste, x=1)
const door = (half) => B('cherry_door', { facing: 'east', half, hinge: 'left', open: 'false', powered: 'false' });
set(1, 1, 4, door('lower')); set(1, 2, 4, door('upper'));
// 4) Telhado: tábuas de cerejeira + lajes por cima
for (let x = 1; x < SX; x++) for (let z = 0; z < SZ; z++) set(x, 4, z, B('cherry_planks'));
for (let x = 2; x < SX - 1; x++) for (let z = 1; z < SZ - 1; z++) set(x, 5, z, B('cherry_slab', { type: 'bottom', waterlogged: 'false' }));
// 5) Móveis
set(7, 1, 2, { id: 'pacoca:panela_de_doces' });                       // a Panela de Doces
set(2, 1, 1, B('chest', { facing: 'south', type: 'single', waterlogged: 'false' }), { id: 'minecraft:chest', LootTable: 'pacoca:chests/doceria' });
set(3, 1, 1, B('crafting_table'));
set(4, 1, 1, { id: 'pacoca:pacoca_block' }); set(5, 1, 1, { id: 'pacoca:pacoca_block' }); // balcão de paçoca
// Duas camas rosa lado a lado: uma para o jogador, outra para a Dona Benedita dormir depois de curada.
for (const z of [6, 7]) {
  set(3, 1, z, B('pink_bed', { facing: 'east', part: 'foot', occupied: 'false' }), { id: 'minecraft:bed' });
  set(4, 1, z, B('pink_bed', { facing: 'east', part: 'head', occupied: 'false' }), { id: 'minecraft:bed' });
}
set(2, 1, 7, B('potted_poppy'));
set(4, 3, 4, B('lantern', { hanging: 'true', waterlogged: 'false' }));
// 6) A cela da Dona Benedita (canto x=7,z=7): grades de ferro + porta de ferro com alavanca na parede.
// As grades "grudam" nos vizinhos: a propriedade de cada lado diz se aquele braço da barra aparece.
// (O /place não recalcula vizinhos, então cada braço tem que bater com o que está do lado.)
const bars = (sides) => B('iron_bars', { north: 'false', south: 'false', east: 'false', west: 'false', waterlogged: 'false', ...sides });
const log = B('stripped_cherry_log', { axis: 'y' });
// Canto da cela (6,y,6): pilar de cerejeira com um VÃO na altura dos olhos (y=2), por onde dá para
// arremessar a poção e dar a maçã dourada antes de abrir a porta. Em cima (y=3), grade.
set(6, 1, 6, log);
set(6, 2, 6, B('air'));
set(6, 3, 6, bars({ east: 'true', south: 'true' }));
// Grade entre o pilar e a parede x=8: só liga para oeste onde tem bloco (y=1 e y=3), não no vão.
for (let y = 1; y <= 3; y++) set(7, y, 6, bars({ east: 'true', west: y === 2 ? 'false' : 'true' }));
set(6, 3, 7, log);                                                            // verga em cima da porta
const iron = (half) => B('iron_door', { facing: 'east', half, hinge: 'right', open: 'false', powered: 'false' });
set(6, 1, 7, iron('lower')); set(6, 2, 7, iron('upper'));
// Alavanca na parede do fundo (z=8), ao lado da metade de cima da porta: facing=north = aponta para
// o norte, presa no bloco ao sul dela. Encostada na porta, ela a energiza direto.
set(5, 2, 7, B('lever', { face: 'wall', facing: 'north', powered: 'false' }));

// 7) O canavial, ao lado da casa: canteiro cercado, com uma valeta de água no meio.
// Um lado já vem plantado (para o jogador entender para que serve); o outro espera as canas do baú.
for (let x = 1; x < SX; x++) for (let z = 9; z < SZ_TOTAL; z++) set(x, 0, z, B('grass_block', { snowy: 'false' }));
const cerca = (lados) => B('cherry_fence', { north: 'false', south: 'false', east: 'false', west: 'false', waterlogged: 'false', ...lados });
const Z1 = 10, Z2 = 14, X1 = 1, X2 = 8;
for (let x = X1; x <= X2; x++) for (const z of [Z1, Z2]) {
  set(x, 1, z, cerca({ west: String(x > X1), east: String(x < X2), south: String(z === Z1 && (x === X1 || x === X2)), north: String(z === Z2 && (x === X1 || x === X2)) }));
}
for (let z = Z1 + 1; z < Z2; z++) for (const x of [X1, X2]) set(x, 1, z, cerca({ north: 'true', south: 'true' }));
set(4, 1, Z1, B('cherry_fence_gate', { facing: 'south', in_wall: 'false', open: 'false', powered: 'false' }));
for (let x = X1 + 1; x < X2; x++) {
  // Graminha no canteiro livre: a cana entra no lugar dela com um clique. Com o canteiro vazio, as pétalas rosa
  // do bosque nasciam ali e não deixavam plantar.
  set(x, 1, 11, B('short_grass'));
  set(x, 0, 12, B('water', { level: '0' }));
  set(x, 1, 13, B('sugar_cane', { age: '0' }));
  if (x % 2) set(x, 2, 13, B('sugar_cane', { age: '0' }));
}
set(7, 1, 9, B('crafting_table')); // para virar açúcar ali mesmo
// Os encaixes ("jigsaw") de onde saem as ruas da vila: a Doceria faz o papel da praça central.
// Sai uma rua em frente à porta e uma para cada lado, ligadas por um caminho na frente da casa.
// Cada saída tem 3 de largura e 3 de comprimento: se a rua ficar mais baixa ou mais alta que a casa, o
// DegrausDaDoceria (VilaDoceira.java) transforma a saída em escada na hora de construir.
for (let z = 0; z < SZ_TOTAL; z++) set(0, 0, z, B('dirt_path'));
for (let a = -2; a <= 0; a++) for (let b = 0; b < 3; b++) { set(a, 0, b, B('dirt_path')); set(a, 0, 14 - b, B('dirt_path')); }
for (let x = -3; x < 0; x++) for (let z = 3; z <= 5; z++) set(x, 0, z, B('dirt_path'));
for (const [x, z, orientation] of [[-1, 0, 'north_up'], [-3, 4, 'west_up'], [-1, 14, 'south_up']]) {
  set(x, 1, z, B('jigsaw', { orientation }), {
    id: 'minecraft:jigsaw', joint: 'aligned', name: 'minecraft:street', target: 'minecraft:street',
    pool: 'minecraft:village/plains/streets', final_state: 'minecraft:air',
  });
}
// O golem que protege a vila nasce aqui (nas outras vilas ele nasce na praça, que esta não tem).
set(-3, 0, 9, B('jigsaw', { orientation: 'up_north' }), {
  id: 'minecraft:jigsaw', joint: 'rollable', name: 'minecraft:bottom', target: 'minecraft:bottom',
  pool: 'minecraft:village/common/iron_golem', final_state: 'minecraft:grass_block',
});

// ---- Monta o NBT: paleta (estados únicos) + lista de blocos ----
const palette = [], palIdx = new Map(), blocks = [];
const stKey = (st) => JSON.stringify(st);
for (const [k, { st, nbt }] of grid) {
  const sk = stKey(st);
  if (!palIdx.has(sk)) { palIdx.set(sk, palette.length); palette.push(st.properties ? { id: st.id, properties: st.properties } : { id: st.id }); }
  const [x, y, z] = k.split(',').map(Number);
  const b = { pos: { t: 'List', et: 'Int', v: [x + ENTRADA, y, z].map(v => ({ t: 'Int', v })) }, state: { t: 'Int', v: palIdx.get(sk) } };
  if (nbt) b.nbt = nbt;
  blocks.push(b);
}
// A zumbi: Dona Benedita, Doceira amaldiçoada. Persistente, não quebra portas, já "nasce" Doceiro com 1 de XP
// (com XP > 0 ele nunca perde a profissão depois de curado).
const zombie = {
  pos: { t: 'List', et: 'Double', v: [7.5 + ENTRADA, 1, 7.5].map(v => ({ t: 'Double', v })) },
  blockPos: { t: 'List', et: 'Int', v: [7 + ENTRADA, 1, 7].map(v => ({ t: 'Int', v })) },
  nbt: {
    id: 'minecraft:zombie_villager',
    CustomName: 'Dona Benedita',
    PersistenceRequired: { t: 'Byte', v: 1 },
    CanBreakDoors: { t: 'Byte', v: 0 },
    CanPickUpLoot: { t: 'Byte', v: 0 },
    ConversionTime: { t: 'Int', v: -1 },
    Xp: { t: 'Int', v: 1 },
    Rotation: { t: 'List', et: 'Float', v: [{ t: 'Float', v: 90 }, { t: 'Float', v: 0 }] },
    VillagerData: { profession: 'pacoca:doceiro', level: { t: 'Int', v: 1 }, type: 'minecraft:plains' },
  },
};
const root = {
  size: { t: 'List', et: 'Int', v: [SX + ENTRADA, RESERVA, SZ_TOTAL].map(v => ({ t: 'Int', v })) },
  palette: { t: 'List', et: 'Compound', v: palette },
  blocks: { t: 'List', et: 'Compound', v: blocks },
  entities: { t: 'List', et: 'Compound', v: [zombie] },
  DataVersion: { t: 'Int', v: 5023 },
};
fs.writeFileSync(process.argv[3], write(root));
const back = read(fs.readFileSync(process.argv[3]));
console.log('ok', back.size, 'palette', back.palette.length, 'blocks', back.blocks.length, 'entities', back.entities.length, back.entities[0].nbt.VillagerData);
