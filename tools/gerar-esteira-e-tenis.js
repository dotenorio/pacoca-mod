// Texturas e modelos da Esteira e do Tênis de Corrida (Maldição do Açúcar, passo 5).
// Uso: node tools/gerar-esteira-e-tenis.js
const fs = require('fs');
const { encode } = require('./png.js');
const A = __dirname + '/../src/main/resources/assets/pacoca/';
const escrever = (arq, obj) => fs.writeFileSync(A + arq, JSON.stringify(obj, null, 2) + '\n');
const pasta = (p) => fs.mkdirSync(A + p, { recursive: true });
let seed = 26; const rnd = () => (seed = (seed * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff;
const mix = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t)).concat(255);
const tex = (W, H, f) => { const px = []; for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) px.push(f(x, y)); return px; };

// Desenho a partir de "pixel art em texto": cada letra é uma cor, "." é transparente.
const desenho = (linhas, cores) => linhas.join('').split('').map(c => (c === '.' ? [0, 0, 0, 0] : cores[c].concat(255)));

pasta('textures/block'); pasta('textures/item'); pasta('textures/entity/equipment/humanoid');
pasta('models/block'); pasta('blockstates'); pasta('items'); pasta('equipment'); pasta('models/item');

// ---------- Esteira: texturas ----------
// Lona animada: 4 quadros de 16x16, um embaixo do outro. As ranhuras descem 1 px por quadro, então,
// com o modelo virado para o norte, a lona parece andar para o sul (para trás de quem corre).
const lona = [44, 46, 52], ranhura = [70, 74, 82];
const QUADROS = 4;
encode(A + 'textures/block/esteira_lona.png', 16, 16 * QUADROS, tex(16, 16 * QUADROS, (x, y) => {
  const quadro = Math.floor(y / 16), linha = y % 16;
  if ((linha - quadro + 16) % 4 === 0) return mix(ranhura, ranhura, 0);
  return mix(lona, [30, 31, 36], rnd() * 0.4);
}));
fs.writeFileSync(A + 'textures/block/esteira_lona.png.mcmeta', JSON.stringify({ animation: { frametime: 2 } }, null, 2) + '\n');

// Metal do corpo: cinza com borda mais escura e uns arranhões
const metal = [168, 172, 178], metalEscuro = [104, 108, 116];
encode(A + 'textures/block/esteira_metal.png', 16, 16, tex(16, 16, (x, y) => {
  if (x === 0 || y === 0 || x === 15 || y === 15) return mix(metalEscuro, metalEscuro, 0);
  return mix(metal, [200, 204, 210], rnd() < 0.1 ? 0.6 : rnd() * 0.15);
}));

// Painel: fundo preto com a telinha (tempo e batimentos em verde) e dois botões
const tela = [24, 40, 30], digito = [90, 230, 120];
encode(A + 'textures/block/esteira_painel.png', 16, 16, tex(16, 16, (x, y) => {
  if (x === 0 || y === 0 || x === 15 || y === 15) return mix(metalEscuro, metalEscuro, 0);
  if (y >= 3 && y <= 8 && x >= 2 && x <= 13) {
    const numeros = ['.XX..X..XXX.', '..X..X....X.', '.XX.....XXX.', '..X..X..X...', '.XX..X..XXX.', '............'];
    return numeros[y - 3][x - 2] === 'X' ? mix(digito, digito, 0) : mix(tela, tela, 0);
  }
  if (y >= 11 && y <= 12 && (x === 4 || x === 5)) return mix([220, 60, 50], [220, 60, 50], 0); // botão vermelho (parar)
  if (y >= 11 && y <= 12 && (x === 10 || x === 11)) return mix([60, 200, 90], [60, 200, 90], 0); // botão verde (começar)
  return mix([34, 34, 38], [48, 48, 54], rnd() * 0.5);
}));

// Desligada: a lona parada (sem animação) e o painel apagado. Sorteio próprio, para não mudar as outras texturas.
{
  let s2 = 41; const r2 = () => (s2 = (s2 * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff;
  encode(A + 'textures/block/esteira_lona_parada.png', 16, 16, tex(16, 16, (x, y) => {
    if (y % 4 === 0) return mix(ranhura, ranhura, 0);
    return mix(lona, [30, 31, 36], r2() * 0.4);
  }));
  encode(A + 'textures/block/esteira_painel_desligado.png', 16, 16, tex(16, 16, (x, y) => {
    if (x === 0 || y === 0 || x === 15 || y === 15) return mix(metalEscuro, metalEscuro, 0);
    if (y >= 3 && y <= 8 && x >= 2 && x <= 13) return mix([14, 16, 16], [14, 16, 16], 0); // tela apagada
    if (y >= 11 && y <= 12 && (x === 4 || x === 5)) return mix([120, 40, 36], [120, 40, 36], 0);
    if (y >= 11 && y <= 12 && (x === 10 || x === 11)) return mix([60, 200, 90], [60, 200, 90], 0); // o verde chama para ligar
    return mix([34, 34, 38], [48, 48, 54], r2() * 0.5);
  }));
}

// ---------- Esteira: modelo 3D (virado para o norte; o blockstate gira para os outros lados) ----------
const todas = (t, extra = {}) => Object.fromEntries(['north', 'south', 'east', 'west', 'up', 'down'].map(f => [f, { texture: extra[f] || t }]));
const el = (from, to, faces) => ({ from, to, faces });
const elementos = [
  el([0, 0, 0], [16, 3, 16], todas('#metal')),                                   // base
  el([1, 3, 0], [15, 4, 16], todas('#lona')),                                    // lona
  el([0, 3, 0], [1, 5, 16], todas('#metal')),                                    // beirada esquerda
  el([15, 3, 0], [16, 5, 16], todas('#metal')),                                  // beirada direita
  el([0, 4, 0], [2, 21, 2], todas('#metal')),                                    // coluna esquerda
  el([14, 4, 0], [16, 21, 2], todas('#metal')),                                  // coluna direita
  el([0, 20, 0], [16, 24, 3], todas('#metal', { south: '#painel' })),            // painel (a tela olha para quem corre)
  el([0, 17, 2], [1, 18, 10], todas('#metal')),                                  // corrimão esquerdo
  el([15, 17, 2], [16, 18, 10], todas('#metal')),                                // corrimão direito
];
escrever('models/block/esteira.json', {
  parent: 'minecraft:block/block',
  textures: {
    particle: 'pacoca:block/esteira_metal',
    metal: 'pacoca:block/esteira_metal',
    lona: 'pacoca:block/esteira_lona',
    painel: 'pacoca:block/esteira_painel',
  },
  elements: elementos,
});
// Desligada: o mesmo modelo, com a lona parada e o painel apagado.
escrever('models/block/esteira_desligada.json', {
  parent: 'pacoca:block/esteira',
  textures: { lona: 'pacoca:block/esteira_lona_parada', painel: 'pacoca:block/esteira_painel_desligado' },
});
// Um modelo para cada lado: o mesmo, girado em volta do eixo vertical.
// Ligada ou desligada, virada para cada um dos 4 lados: 8 combinações.
const giro = { north: 0, east: 90, south: 180, west: 270 };
const variantes = {};
for (const [lado, y] of Object.entries(giro)) for (const ligada of [true, false]) {
  const modelo = { model: ligada ? 'pacoca:block/esteira' : 'pacoca:block/esteira_desligada' };
  if (y) modelo.y = y;
  variantes[`facing=${lado},ligada=${ligada}`] = modelo;
}
escrever('blockstates/esteira.json', { variants: variantes });
escrever('items/esteira.json', { model: { type: 'minecraft:model', model: 'pacoca:block/esteira_desligada' } });

// ---------- Tênis de Corrida ----------
const cores = {
  K: [52, 52, 60],    // contorno
  W: [240, 240, 240], // branco
  O: [255, 128, 40],  // laranja (cadarço e faixa)
  G: [190, 190, 196], // entressola
  D: [70, 70, 78],    // sola
};
// O ícone: tênis de lado, calcanhar à esquerda, bico à direita.
encode(A + 'textures/item/tenis_de_corrida.png', 16, 16, desenho([
  '................',
  '................',
  '................',
  '................',
  '...KKKK.........',
  '..KWWWWK........',
  '..KWOOWK........',
  '..KWWOWWK.......',
  '..KWWWOWWK......',
  '..KWWWWOWWKK....',
  '..KWOWWWOWWWKK..',
  '..KWWOOOWWWWWWK.',
  '..KWWWWWWWWWWWK.',
  '..KGGGGGGGGGGGK.',
  '...DDDDDDDDDDD..',
  '................',
], cores));
escrever('models/item/tenis_de_corrida.json', { parent: 'minecraft:item/generated', textures: { layer0: 'pacoca:item/tenis_de_corrida' } });
escrever('items/tenis_de_corrida.json', { model: { type: 'minecraft:model', model: 'pacoca:item/tenis_de_corrida' } });

// O tênis no corpo do jogador. É o mesmo molde de 64x32 das armaduras: as botas usam a área da perna
// (x 0..16, y 16..32). A perna é uma caixa 4x12x4; o tênis pinta só as 5 linhas de baixo dos lados
// e a sola (a face de baixo, em x 8..12, y 16..20).
const corpo = tex(64, 32, () => [0, 0, 0, 0]);
const pinta = (x, y, c) => { corpo[y * 64 + x] = c.concat(255); };
for (let x = 0; x < 16; x++) {
  const frente = x >= 4 && x < 8;        // face da frente da perna (o bico do tênis)
  pinta(x, 27, cores.W);
  pinta(x, 28, frente ? cores.O : (x % 4 === 1 || x % 4 === 2 ? cores.O : cores.W)); // cadarço na frente, faixa dos lados
  pinta(x, 29, cores.W);
  pinta(x, 30, cores.G);
  pinta(x, 31, cores.D);
}
for (let x = 8; x < 12; x++) for (let y = 16; y < 20; y++) pinta(x, y, cores.D); // sola
encode(A + 'textures/entity/equipment/humanoid/tenis_de_corrida.png', 64, 32, corpo);
escrever('equipment/tenis_de_corrida.json', { layers: { humanoid: [{ texture: 'pacoca:tenis_de_corrida' }] } });

console.log('ok');
