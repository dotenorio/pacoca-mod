// Texturas e modelos da comida fit (Maldição do Açúcar, passo 6). Uso: node tools/gerar-comida-fit.js
const fs = require('fs');
const { encode } = require('./png.js');
const A = __dirname + '/../src/main/resources/assets/pacoca/';
const escrever = (arq, obj) => fs.writeFileSync(A + arq, JSON.stringify(obj, null, 2) + '\n');
// Cada letra é uma cor; "." é transparente.
const desenho = (linhas, cores) => linhas.join('').split('').map(c => (c === '.' ? [0, 0, 0, 0] : cores[c].concat(255)));

const itens = {
  // Paçoca Fit: o quadradinho da paçoca, mais clarinho (sem açúcar), com uma folhinha verde em cima
  pacoca_fit: [desenho([
    '................',
    '................',
    '..........gg....',
    '.........gGg....',
    '.....KKKKKgKK...',
    '....KccccccccK..',
    '...KcCCcCccCcK..',
    '...KccCccCcccK..',
    '...KcccCcccCcK..',
    '...KcCccCcCccK..',
    '...KccccccccdK..',
    '...KcCcCccCcdK..',
    '...KdddddddddK..',
    '....KKKKKKKKK...',
    '................',
    '................',
  ], { K: [120, 92, 60], c: [226, 204, 160], C: [200, 172, 122], d: [184, 152, 104], g: [70, 150, 60], G: [110, 190, 80] })],
  // Salada de Frutas: tigela de madeira com morango, banana, kiwi e uva
  salada_de_frutas: [desenho([
    '................',
    '................',
    '................',
    '.....rr.yy......',
    '...rrRryyYgg....',
    '..prrrRyYggGgk..',
    '..ppPryyyGggkk..',
    '.KKKKKKKKKKKKKK.',
    '.KwwwwwwwwwwwwK.',
    '..KwWwwwwwWwwK..',
    '..KwwwwwwwwwwK..',
    '...KwwWwwwwwK...',
    '....KKKKKKKK....',
    '......KKKK......',
    '................',
    '................',
  ], { K: [92, 62, 32], w: [160, 112, 62], W: [180, 132, 80], r: [210, 40, 50], R: [250, 90, 90], y: [245, 215, 70], Y: [255, 240, 140],
    g: [120, 180, 60], G: [180, 220, 110], p: [130, 60, 150], P: [170, 100, 190], k: [70, 50, 30] })],
  // Tapioca: a "meia-lua" branquinha dobrada, com o recheio de ovo aparecendo
  tapioca: [desenho([
    '................',
    '................',
    '................',
    '................',
    '......KKKKK.....',
    '....KKwwwwwKK...',
    '...KwwWwwwwwwK..',
    '..KwwwwwwWwwwwK.',
    '..KwwwwwwwwwwwK.',
    '.KyyyyyYyyyyyyyK',
    '.KwwwwwwwwwwwwwK',
    '..KKwwWwwwwwwKK.',
    '....KKKKKKKKK...',
    '................',
    '................',
    '................',
  ], { K: [176, 160, 132], w: [250, 246, 236], W: [255, 255, 255], y: [250, 200, 60], Y: [255, 230, 120] })],
};

for (const [nome, [px]] of Object.entries(itens)) {
  encode(A + 'textures/item/' + nome + '.png', 16, 16, px);
  escrever('models/item/' + nome + '.json', { parent: 'minecraft:item/generated', textures: { layer0: 'pacoca:item/' + nome } });
  escrever('items/' + nome + '.json', { model: { type: 'minecraft:model', model: 'pacoca:item/' + nome } });
}
console.log('ok');
