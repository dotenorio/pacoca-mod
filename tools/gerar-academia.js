// Modelos e texturas da Academia, do Treino Funcional, da Prova Híbrida e dos acessórios
// (Maldição do Açúcar, passos 7 e 8). Uso: node tools/gerar-academia.js
//
// Os modelos estão desenhados com o aparelho virado para o NORTE e o lado de usar no norte (z = 0).
// O blockstate gira o modelo para os outros lados. Coordenadas em pixels: 0..16 = um bloco
// (o Minecraft aceita de -16 a 32, por isso a barra fixa e o pórtico passam da altura de um bloco).
const fs = require('fs');
const { encode } = require('./png.js');
const A = __dirname + '/../src/main/resources/assets/pacoca/';
const escrever = (arq, obj) => fs.writeFileSync(A + arq, JSON.stringify(obj, null, 2) + '\n');
let seed = 77; const rnd = () => (seed = (seed * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff;
const mix = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t)).concat(255);
const tex = (W, H, f) => { const px = []; for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) px.push(f(x, y)); return px; };
const desenho = (linhas, cores) => linhas.map(l => l.padEnd(16, '.')).join('').split('').map(c => (c === '.' ? [0, 0, 0, 0] : cores[c].concat(255)));
fs.mkdirSync(A + 'textures/entity/equipment/humanoid_leggings', { recursive: true });

// ---------- Texturas de bloco ----------
// Estofado: couro vermelho escuro com uma costura
encode(A + 'textures/block/estofado.png', 16, 16, tex(16, 16, (x, y) => {
  if (y === 1 || y === 14) return x % 3 === 0 ? mix([230, 220, 210], [230, 220, 210], 0) : mix([110, 24, 30], [110, 24, 30], 0);
  return mix([150, 32, 40], [120, 24, 32], rnd() * 0.6);
}));
// Borracha de pneu: preto com sulcos
encode(A + 'textures/block/borracha.png', 16, 16, tex(16, 16, (x, y) => {
  if ((x + y * 2) % 6 === 0) return mix([14, 14, 16], [14, 14, 16], 0);
  return mix([40, 40, 44], [30, 30, 34], rnd());
}));
// Corda: bege trançada na diagonal
encode(A + 'textures/block/corda.png', 16, 16, tex(16, 16, (x, y) => {
  const t = (x + y) % 4;
  return t === 0 ? mix([150, 120, 80], [150, 120, 80], 0) : mix([214, 190, 140], [196, 170, 120], rnd() * 0.5 + t * 0.1);
}));
// Faixa de chegada: xadrez preto e branco com borda vermelha
encode(A + 'textures/block/faixa_chegada.png', 16, 16, tex(16, 16, (x, y) => {
  if (y < 2 || y > 13) return mix([200, 30, 40], [200, 30, 40], 0);
  return (Math.floor(x / 2) + Math.floor((y - 2) / 2)) % 2 === 0 ? mix([20, 20, 20], [20, 20, 20], 0) : mix([245, 245, 245], [245, 245, 245], 0);
}));

// Caixa de Salto: compensado claro, com as camadas aparecendo nas quinas e o furo de pegar na lateral.
// A caixa tem 12 de altura: a lateral usa as linhas 4..15 da textura. Usa um sorteio próprio (semente fixa)
// para não mudar o ruído das outras texturas.
{
  let s2 = 7; const r2 = () => (s2 = (s2 * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff;
  const madeiraClara = (x, y) => mix([214, 186, 138], [196, 166, 116], (Math.sin(y * 1.7 + x * 0.25) + 1) / 2 * 0.5 + r2() * 0.25);
  const camada = (i) => (i % 2 ? [150, 118, 72, 255] : [228, 204, 160, 255]);
  encode(A + 'textures/block/caixa_de_salto_lado.png', 16, 16, tex(16, 16, (x, y) => {
    if (x === 0 || x === 15) return camada(y);
    if (y === 4 || y === 15) return [168, 136, 88, 255];
    if (y >= 7 && y <= 8 && x >= 5 && x <= 10) return y === 7 ? [40, 30, 22, 255] : [70, 52, 36, 255]; // furo de pegar
    if ((y === 6 || y === 9) && x >= 5 && x <= 10) return [176, 146, 98, 255];
    return madeiraClara(x, y);
  }));
  encode(A + 'textures/block/caixa_de_salto_topo.png', 16, 16, tex(16, 16, (x, y) => {
    if (x === 0 || x === 15 || y === 0 || y === 15) return camada(x + y);
    return madeiraClara(x, y);
  }));
}

// ---------- Modelos ----------
const T = {
  metal: 'pacoca:block/esteira_metal', preto: 'minecraft:block/black_concrete', ferro: 'minecraft:block/iron_block',
  estofado: 'pacoca:block/estofado', madeira: 'minecraft:block/spruce_planks', corda: 'pacoca:block/corda',
  borracha: 'pacoca:block/borracha', caixa_lado: 'pacoca:block/caixa_de_salto_lado',
  caixa_topo: 'pacoca:block/caixa_de_salto_topo', faixa: 'pacoca:block/faixa_chegada', vermelho: 'minecraft:block/red_concrete',
};
// A faixa de chegada fica acima de 1 bloco de altura; sem "uv" o jogo calcularia a parte da textura pela
// posição e cairia fora da imagem. Com uv [0, 0, 16, 16] a face usa a textura inteira.
const todas = (t, extra = {}) => Object.fromEntries(['north', 'south', 'east', 'west', 'up', 'down'].map(f => {
  const textura = extra[f] || t;
  if (textura === 'faixa' || textura === 'caixa_topo') return [f, { texture: '#' + textura, uv: [0, 0, 16, 16] }];
  if (textura === 'caixa_lado') return [f, { texture: '#caixa_lado', uv: [0, 4, 16, 16] }]; // a lateral inteira, com as quinas
  return [f, { texture: '#' + textura }];
}));
const caixa = (de, ate, t, extra) => ({ from: de, to: ate, faces: todas(t, extra) });

const modelos = {
  supino: [
    ...[[5, 3], [10, 3], [5, 13], [10, 13]].map(([x, z]) => caixa([x, 0, z], [x + 1, 5, z + 1], 'metal')), // pés
    caixa([5, 5, 2], [11, 7, 14], 'estofado'),                                     // banco
    caixa([3, 0, 13], [4, 16, 14], 'metal'), caixa([12, 0, 13], [13, 16, 14], 'metal'), // suportes
    caixa([-2, 15, 13], [18, 16, 14], 'ferro'),                                    // barra
    caixa([-1, 11, 11], [1, 20, 16], 'preto'), caixa([15, 11, 11], [17, 20, 16], 'preto'), // anilhas
  ],
  barra_fixa: [
    caixa([0, 0, 7], [2, 31, 9], 'metal'), caixa([14, 0, 7], [16, 31, 9], 'metal'),   // colunas
    caixa([0, 0, 4], [2, 1, 12], 'metal'), caixa([14, 0, 4], [16, 1, 12], 'metal'),   // pés
    caixa([0, 29, 7.5], [16, 30, 8.5], 'ferro'),                                     // barra
  ],
  bicicleta: [
    caixa([4, 0, 3], [12, 1, 13], 'metal'),            // base
    caixa([7, 1, 4], [9, 13, 6], 'metal'),             // coluna do guidão
    caixa([7, 1, 10], [9, 10, 12], 'metal'),           // coluna do banco
    caixa([7, 2, 6], [9, 8, 10], 'preto'),             // roda de inércia
    caixa([6, 10, 9], [10, 11, 13], 'estofado'),       // banco
    caixa([4, 13, 3], [12, 14, 5], 'preto'),           // guidão
  ],
  remo: [
    caixa([7, 0, 4], [9, 2, 16], 'metal'),             // trilho
    caixa([5, 0, 14], [11, 1, 16], 'metal'),           // pé de trás
    caixa([4, 0, 0], [12, 7, 4], 'preto'),             // caixa do volante
    caixa([5, 2, 9], [11, 4, 12], 'estofado'),         // banco
    caixa([5, 2, 4], [11, 3, 6], 'preto'),             // apoio dos pés
    caixa([4, 5, 4], [12, 6, 5], 'ferro'),             // puxador
  ],
  rack: [
    caixa([0, 0, 0], [16, 1, 16], 'madeira'),          // plataforma
    caixa([0, 0, 6], [2, 30, 10], 'metal'), caixa([14, 0, 6], [16, 30, 10], 'metal'), // colunas
    caixa([0, 30, 6], [16, 31, 10], 'metal'),          // travessa de cima
    caixa([-3, 22, 7.5], [19, 23, 8.5], 'ferro'),      // barra na altura do ombro
    caixa([-3, 18, 5], [-1, 27, 11], 'preto'), caixa([17, 18, 5], [19, 27, 11], 'preto'), // anilhas
  ],
  caixa_de_salto: [caixa([1, 0, 1], [15, 12, 15], 'caixa_lado', { up: 'caixa_topo', down: 'caixa_topo' })],
  corda_naval: [
    caixa([5, 0, 12], [11, 8, 16], 'metal'),                               // âncora
    caixa([4, 0, 8], [6, 2, 12], 'corda'), caixa([3, 0, 4], [5, 2, 8], 'corda'), caixa([4, 0, 1], [6, 2, 4], 'corda'),     // corda da esquerda (ondulada)
    caixa([10, 0, 8], [12, 2, 12], 'corda'), caixa([11, 0, 4], [13, 2, 8], 'corda'), caixa([10, 0, 1], [12, 2, 4], 'corda'), // corda da direita
    caixa([3.5, 0, 0], [6.5, 2.5, 1], 'preto'), caixa([9.5, 0, 0], [12.5, 2.5, 1], 'preto'), // pegadores
  ],
  pneu: [
    caixa([0, 0, 0], [16, 6, 3], 'borracha'), caixa([0, 0, 13], [16, 6, 16], 'borracha'),
    caixa([0, 0, 3], [3, 6, 13], 'borracha'), caixa([13, 0, 3], [16, 6, 13], 'borracha'),
    caixa([3, 0, 3], [13, 1, 13], 'preto'),
  ],
  treno: [
    caixa([3, 0, 2], [5, 1, 14], 'metal'), caixa([11, 0, 2], [13, 1, 14], 'metal'), // esquis
    caixa([3, 1, 3], [13, 2, 13], 'metal'),                                         // plataforma
    caixa([5, 2, 5], [11, 4, 11], 'preto'), caixa([6, 4, 6], [10, 6, 10], 'preto'), // anilhas
    caixa([3, 1, 2], [5, 14, 4], 'metal'), caixa([11, 1, 2], [13, 14, 4], 'metal'), // hastes de empurrar
    caixa([3, 13, 2], [13, 14, 4], 'ferro'),                                        // pegador
  ],
  portico_da_prova: [
    caixa([0, 0, 6], [2, 32, 10], 'vermelho'), caixa([14, 0, 6], [16, 32, 10], 'vermelho'),
    caixa([0, 26, 5], [16, 32, 11], 'vermelho', { north: 'faixa', south: 'faixa' }),
  ],
};

for (const [nome, elementos] of Object.entries(modelos)) {
  const usadas = new Set(elementos.flatMap(e => Object.values(e.faces).map(f => f.texture.slice(1))));
  const textures = { particle: T[[...usadas][0]] };
  for (const t of usadas) textures[t] = T[t];
  escrever(`models/block/${nome}.json`, { parent: 'minecraft:block/block', textures, elements: elementos });
  escrever(`blockstates/${nome}.json`, {
    variants: {
      'facing=north': { model: `pacoca:block/${nome}` },
      'facing=east': { model: `pacoca:block/${nome}`, y: 90 },
      'facing=south': { model: `pacoca:block/${nome}`, y: 180 },
      'facing=west': { model: `pacoca:block/${nome}`, y: 270 },
    },
  });
  escrever(`items/${nome}.json`, { model: { type: 'minecraft:model', model: `pacoca:block/${nome}` } });
}

// ---------- Itens (pixel art em texto: cada letra é uma cor, "." é transparente) ----------
const K = [30, 30, 34];
const itens = {
  halteres: [[
    '', '', '', '',
    '..KK........KK',
    '.KPPK......KPPK',
    '.KPPKKKKKKKKPPK',
    '.KPpMMMMMMMMPpK',
    '.KPPKKKKKKKKPPK',
    '.KPPK......KPPK',
    '..KK........KK',
  ], { K, P: [70, 70, 78], p: [110, 110, 120], M: [200, 200, 206] }],
  kettlebell: [[
    '',
    '.....KKKKKK',
    '....KMMMMMMK',
    '....KM....MK',
    '....KM....MK',
    '...KKKKKKKKKK',
    '..KPPPPPPPPPPK',
    '.KPPpPPPPPPPPPK',
    '.KPpPPPPPPPPPPK',
    '.KPPPPPPPPPPPPK',
    '.KPPPPPPPPPPPPK',
    '.KPPPPPPPPPPPPK',
    '..KPPPPPPPPPPK',
    '...KKKKKKKKKK',
  ], { K, P: [60, 60, 68], p: [120, 120, 130], M: [90, 90, 98] }],
  garrafinha: [[
    '......KKKK',
    '......KCCK',
    '.....KKKKKK',
    '.....KWWWWK',
    '....KBBBBBBK',
    '....KBbBBBBK',
    '....KBbBBBBK',
    '....KBBBBBBK',
    '....KWWWWWWK',
    '....KBBBBBBK',
    '....KBbBBBBK',
    '....KBBBBBBK',
    '....KBBBBBBK',
    '....KBBBBBBK',
    '.....KKKKKK',
  ], { K, C: [70, 70, 80], W: [240, 240, 240], B: [60, 140, 230], b: [150, 200, 250] }],
  // Strap: na diagonal, com a fita da mesma largura do começo ao fim. Sobe da ponta de couro,
  // passa pela costura e dobra no alto, formando a alça.
  strap: [[
    '',
    '',
    '.........KKKKKK',
    '........KFeFFfeK',
    '.......KFe..feK',
    '......KFe..feK',
    '.....KFe..feK',
    '....KFeFFfeK',
    '...KxFKKKKK',
    '..KxFK',
    '.KFeK',
    'KpPK',
    'PpK',
    'KK',
  ], { K: [12, 12, 14], F: [70, 70, 78], f: [100, 100, 110], e: [46, 46, 52], x: [170, 170, 178], P: [128, 130, 138], p: [168, 170, 178] }],
  relogio_esportivo: [[
    '......KKKK',
    '......KSSK',
    '......KSSK',
    '.....KKKKKK',
    '....KMMMMMMK',
    '....KMGGGGMK',
    '....KMGgGGMK',
    '....KMGGgGMK',
    '....KMGGGGMK',
    '....KMMMMMMK',
    '.....KKKKKK',
    '......KSSK',
    '......KSSK',
    '......KKKK',
  ], { K, S: [40, 40, 46], M: [180, 184, 190], G: [20, 50, 30], g: [100, 240, 130] }],
  cinto_de_levantar: [[
    '', '', '', '',
    '.KKKKKKKKKKKKKK',
    'KLLLLLYYYYLLLLLK',
    'KLlLLLYKKYLLLlLK',
    'KLLLLLYKKYLLLLLK',
    'KLLLLLYYYYLLLLLK',
    '.KKKKKKKKKKKKKK',
  ], { K, L: [120, 72, 36], l: [160, 104, 60], Y: [230, 190, 60] }],
  acai: [[
    '', '',
    '...yy..gg',
    '..yYyggGgg.r',
    '..PPPPPPPPPPrr',
    '.PpPPPPPpPPPPP',
    '.KKKKKKKKKKKKKK',
    '.KwwwwwwwwwwwwK',
    '..KwWwwwwwWwwK',
    '..KwwwwwwwwwwK',
    '...KwwWwwwwwK',
    '....KKKKKKKK',
    '......KKKK',
  ], { K: [92, 62, 32], w: [160, 112, 62], W: [180, 132, 80], P: [70, 20, 80], p: [110, 40, 120],
    y: [245, 215, 70], Y: [255, 240, 140], g: [200, 160, 90], G: [230, 200, 130], r: [210, 40, 50] }],
  frango_com_batata_doce: [[
    '', '',
    '....FFF',
    '...FFfFF..OO',
    '...FFFFF.OoOO',
    '....FFFKKOOOO',
    '......KK..OO',
    '.KKKKKKKKKKKKKK',
    '.KwwwwwwwwwwwwK',
    '..KwWwwwwwWwwK',
    '..KwwwwwwwwwwK',
    '...KwwWwwwwwK',
    '....KKKKKKKK',
    '......KKKK',
  ], { K: [92, 62, 32], w: [160, 112, 62], W: [180, 132, 80], F: [170, 100, 40], f: [210, 150, 80],
    O: [235, 120, 40], o: [255, 170, 90] }],
  vitamina: [[
    '.........R',
    '........R',
    '.......R',
    '....KKKRKKK',
    '....KyyRyyK',
    '....KVVVVVK',
    '....KVvVVVK',
    '....KVVVVVK',
    '....KVVVvVK',
    '....KVVVVVK',
    '....KVVVVVK',
    '....KVVVVVK',
    '.....KKKKK',
  ], { K: [170, 200, 210], R: [230, 60, 80], y: [255, 240, 180], V: [240, 150, 170], v: [255, 200, 210] }],
};
for (const [nome, [linhas, cores]] of Object.entries(itens)) {
  while (linhas.length < 16) linhas.push('');
  encode(A + `textures/item/${nome}.png`, 16, 16, desenho(linhas, cores));
  escrever(`models/item/${nome}.json`, { parent: 'minecraft:item/generated', textures: { layer0: `pacoca:item/${nome}` } });
  escrever(`items/${nome}.json`, { model: { type: 'minecraft:model', model: `pacoca:item/${nome}` } });
}

// ---------- Cinto de Levantar no corpo ----------
// As calças usam o molde "humanoid_leggings" (64x32). O tronco é uma caixa 8x12x4 em (16,16): as faces
// ficam em x 16..40, y 20..32. O cinto pinta as 3 linhas de baixo do tronco, com a fivela na frente.
const corpo = tex(64, 32, () => [0, 0, 0, 0]);
for (let x = 16; x < 40; x++) for (let y = 29; y < 32; y++) {
  const fivela = x >= 23 && x <= 24;
  corpo[y * 64 + x] = fivela ? [230, 190, 60, 255] : (y === 30 ? [150, 96, 50, 255] : [110, 66, 32, 255]);
}
encode(A + 'textures/entity/equipment/humanoid_leggings/cinto_de_levantar.png', 64, 32, corpo);
escrever('equipment/cinto_de_levantar.json', { layers: { humanoid_leggings: [{ texture: 'pacoca:cinto_de_levantar' }] } });

console.log('ok', Object.keys(modelos).length, 'modelos,', Object.keys(itens).length, 'itens');
