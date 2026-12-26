// Gera a Vila Doceira (data/pacoca/worldgen): a vila do bosque de cerejeiras.
//
// Ela aproveita as peças da vila de planície do próprio jogo. As peças do jogo pedem as listas
// "minecraft:village/plains/..."; os "pool_aliases" da estrutura desviam esse pedido para as nossas listas,
// que são iguais, mas com o processador que troca carvalho por cerejeira.
//
// Uso: node tools/gerar-vila-doceira.js <pasta data/minecraft/worldgen extraída do jar do jogo>
const fs = require('fs'), path = require('path');
const JOGO = process.argv[2] + '/';
const D = __dirname + '/../src/main/resources/data/pacoca/';
const ler = (arq) => JSON.parse(fs.readFileSync(JOGO + arq, 'utf8'));
const escrever = (arq, obj) => { fs.mkdirSync(path.dirname(D + arq), { recursive: true }); fs.writeFileSync(D + arq, JSON.stringify(obj, null, 2) + '\n'); };

const TROCAR = { processor_type: 'pacoca:trocar_madeira' };
// As flores ficam as da planície: a do bosque confere o bioma, e o jogo não aceita isso dentro de uma estrutura.
const PLANTAS = { 'minecraft:oak': 'minecraft:cherry_checked' };
// As peças que acompanham o terreno (as ruas) não podem passar por dentro de uma casa.
const RUA = { processor_type: 'pacoca:rua_desvia_de_casa' };
const LISTAS = ['houses', 'streets', 'terminators', 'decor', 'trees'];

for (const lista of LISTAS) {
  const pool = ler(`template_pool/village/plains/${lista}.json`);
  for (const { element } of pool.elements) {
    if (element.processors) {
      // Pode ser o nome de uma lista do jogo ou a lista escrita ali mesmo; juntamos a nossa troca no fim.
      const dela = typeof element.processors === 'string'
        ? ler(`processor_list/${element.processors.replace('minecraft:', '')}.json`) : element.processors;
      element.processors = { processors: [...dela.processors, TROCAR, ...(element.projection === 'terrain_matching' ? [RUA] : [])] };
    }
    if (element.feature) element.feature = PLANTAS[element.feature] ?? element.feature;
  }
  pool.elements = pool.elements.filter(({ element }) => !(element.location ?? '').includes('/zombie/'));
  pool.fallback = pool.fallback.replace('minecraft:village/plains/', 'pacoca:vila_doceira/');
  escrever(`worldgen/template_pool/vila_doceira/${lista}.json`, pool);
}

// O começo da vila é sempre a Doceria.
escrever('worldgen/template_pool/vila_doceira/doceria.json', {
  elements: [{
    element: { element_type: 'minecraft:single_pool_element', location: 'pacoca:vila_doceira/doceria', processors: { processors: [{ processor_type: 'pacoca:degraus_da_doceria' }] }, projection: 'rigid' },
    weight: 1,
  }],
  fallback: 'minecraft:empty',
});
escrever('worldgen/structure/vila_doceira.json', {
  ...ler('structure/village_plains.json'),
  biomes: '#pacoca:has_structure/vila_doceira',
  start_pool: 'pacoca:vila_doceira/doceria',
  size: 7, // uma a mais que a vila do jogo, porque a Doceria já conta como a primeira
  pool_aliases: LISTAS.map((lista) => ({ type: 'minecraft:direct', alias: `minecraft:village/plains/${lista}`, target: `pacoca:vila_doceira/${lista}` })),
});
// Uma vaga a cada 12 chunks (as vilas do jogo usam 34): o bosque de cerejeiras é pequeno, e com vagas
// espaçadas quase todo bosque ficaria sem vila.
escrever('worldgen/structure_set/vila_doceira.json', {
  placement: { type: 'minecraft:random_spread', spacing: 12, separation: 6, salt: 26122026 },
  structures: [{ structure: 'pacoca:vila_doceira', weight: 1 }],
});
escrever('tags/worldgen/biome/has_structure/vila_doceira.json', { values: ['minecraft:cherry_grove'] });
fs.mkdirSync(D + '../minecraft/tags/worldgen/structure', { recursive: true });
fs.writeFileSync(D + '../minecraft/tags/worldgen/structure/village.json', JSON.stringify({ replace: false, values: ['pacoca:vila_doceira'] }, null, 2) + '\n');
console.log('ok');
