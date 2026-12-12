// Receitas, drops, tags, conquistas, o capítulo final e as trocas da Doceria Fit
// (Maldição do Açúcar, passos 7, 8 e 9). Uso: node tools/gerar-dados-treino.js
const fs = require('fs');
const D = __dirname + '/../src/main/resources/data/';
const escrever = (arq, obj) => { fs.mkdirSync(require('path').dirname(D + arq), { recursive: true }); fs.writeFileSync(D + arq, JSON.stringify(obj, null, 2) + '\n'); };
const lerJson = (arq) => JSON.parse(fs.readFileSync(D + arq, 'utf8'));

// ---------- Receitas ----------
const comFormato = (nome, padrao, chaves, qtd = 1, categoria = 'misc') => escrever(`pacoca/recipe/${nome}.json`,
  { type: 'minecraft:crafting_shaped', category: categoria, pattern: padrao, key: chaves, result: { id: `pacoca:${nome}`, count: qtd } });
const semFormato = (nome, ingredientes, qtd = 1) => escrever(`pacoca/recipe/${nome}.json`,
  { type: 'minecraft:crafting_shapeless', category: 'misc', ingredients: ingredientes, result: { id: `pacoca:${nome}`, count: qtd } });
const I = 'minecraft:iron_ingot', P = '#minecraft:planks';

comFormato('supino', ['III', ' W ', 'P P'], { I, W: 'minecraft:red_wool', P });
comFormato('barra_fixa', ['III', 'B B', 'B B'], { I, B: 'minecraft:iron_bars' });
comFormato('bicicleta', [' W ', 'IRI', 'I I'], { I, W: 'minecraft:red_wool', R: 'minecraft:redstone' });
comFormato('remo', ['  W', 'IRI', 'III'], { I, W: 'minecraft:red_wool', R: 'minecraft:redstone' });
comFormato('rack', ['I I', 'IBI', 'PPP'], { I, B: 'minecraft:iron_block', P });
comFormato('caixa_de_salto', ['PPP', 'PSP', 'PPP'], { P, S: 'minecraft:stick' });
comFormato('corda_naval', ['L L', 'L L', 'III'], { I, L: 'minecraft:lead' });
comFormato('pneu', ['SSS', 'SDS', 'SSS'], { S: 'minecraft:slime_ball', D: 'minecraft:black_dye' });
comFormato('treno', ['S S', 'III', 'PPP'], { I, P, S: 'minecraft:stick' });
comFormato('portico_da_prova', ['IFI', 'I I', 'I I'], { I, F: 'minecraft:white_banner' });
comFormato('halteres', ['IXI'], { I, X: 'minecraft:stick' }, 1, 'equipment');
comFormato('kettlebell', [' I ', 'I I', 'III'], { I }, 1, 'equipment');
comFormato('cinto_de_levantar', ['LIL'], { I, L: 'minecraft:leather' }, 1, 'equipment');
semFormato('garrafinha', ['minecraft:glass_bottle', 'minecraft:slime_ball']);
semFormato('strap', ['minecraft:leather', 'minecraft:leather', 'minecraft:string', 'minecraft:string']);
semFormato('relogio_esportivo', ['minecraft:clock', 'minecraft:string', 'minecraft:redstone']);
semFormato('acai', ['minecraft:sweet_berries', 'minecraft:glow_berries', 'minecraft:bowl']);
semFormato('frango_com_batata_doce', ['minecraft:cooked_chicken', 'minecraft:baked_potato', 'minecraft:bowl']);
semFormato('vitamina', ['minecraft:milk_bucket', 'minecraft:apple', 'minecraft:glass_bottle'], 3);

// ---------- Blocos: cada um solta ele mesmo, e quebra mais rápido com picareta ----------
const blocos = ['supino', 'barra_fixa', 'bicicleta', 'remo', 'rack', 'caixa_de_salto', 'corda_naval', 'pneu', 'treno', 'portico_da_prova'];
for (const b of blocos) {
  escrever(`pacoca/loot_table/blocks/${b}.json`, {
    type: 'minecraft:block',
    pools: [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item', name: `pacoca:${b}` }], rolls: 1 }],
  });
}
const picareta = lerJson('minecraft/tags/block/mineable/pickaxe.json');
picareta.values = [...new Set([...picareta.values, ...blocos.filter(b => b !== 'caixa_de_salto').map(b => `pacoca:${b}`)])];
escrever('minecraft/tags/block/mineable/pickaxe.json', picareta);
escrever('minecraft/tags/block/mineable/axe.json', { replace: false, values: ['pacoca:caixa_de_salto'] });

const fit = lerJson('pacoca/tags/item/comida_fit.json');
fit.values = [...new Set([...fit.values, 'pacoca:acai', 'pacoca:frango_com_batata_doce', 'pacoca:vitamina'])];
escrever('pacoca/tags/item/comida_fit.json', fit);

// ---------- Conquistas (o código dá; o gatilho "impossible" nunca dispara sozinho) ----------
// [nome, pai, ícone, moldura, recompensas]
const conquistas = [
  ['amaldicoado', 'root', 'pacoca:brigadeiro', 'task', { experience: 5 }],
  ['no_ponto', 'amaldicoado', 'pacoca:salada_de_frutas', 'goal', { experience: 30 }],
  ['primeiro_treino', 'amaldicoado', 'pacoca:halteres', 'task', { experience: 10 }],
  ['dia_de_perna', 'primeiro_treino', 'pacoca:rack', 'goal', { experience: 30 }],
  ['maratonista', 'primeiro_treino', 'pacoca:tenis_de_corrida', 'challenge', { experience: 100 }],
  ['funcional', 'primeiro_treino', 'pacoca:kettlebell', 'goal', { experience: 30 }],
  ['segunda_dia_de_peito', 'primeiro_treino', 'pacoca:supino', 'task', { experience: 20 }],
  ['costas_em_dia', 'primeiro_treino', 'pacoca:barra_fixa', 'task', { experience: 20 }],
  ['biceps_de_respeito', 'primeiro_treino', 'pacoca:halteres', 'task', { experience: 20 }],
  ['volta_ao_mundo', 'primeiro_treino', 'pacoca:bicicleta', 'task', { experience: 20 }],
  ['remador', 'primeiro_treino', 'pacoca:remo', 'task', { experience: 20 }],
  ['rato_de_academia', 'primeiro_treino', 'pacoca:strap', 'goal', { experience: 50 }],
  ['prova_hibrida', 'rato_de_academia', 'pacoca:portico_da_prova', 'challenge', { experience: 100 }],
  ['vida_nova', 'prova_hibrida', 'pacoca:pacoca_fit', 'challenge', { experience: 500, function: 'pacoca:lenda/capitulo_6' }],
];
for (const [nome, pai, icone, frame, rewards] of conquistas) {
  escrever(`pacoca/advancement/lenda/${nome}.json`, {
    parent: `pacoca:lenda/${pai}`,
    criteria: { feito: { trigger: 'minecraft:impossible' } },
    display: {
      icon: { id: icone },
      title: { translate: `advancements.pacoca.lenda.${nome}.title` },
      description: { translate: `advancements.pacoca.lenda.${nome}.description` },
      frame,
    },
    requirements: [['feito']],
    rewards,
  });
}

// ---------- O capítulo final da lenda ----------
const paragrafo = (texto) => ({ type: 'minecraft:plain_message', contents: texto, width: 300 });
escrever('pacoca/dialog/lenda/capitulo_6.json', {
  type: 'minecraft:notice',
  title: { text: 'Vida Nova', color: 'green', bold: true },
  body: [
    paragrafo('Você cruza o pórtico, respira fundo e sente: o açúcar não manda mais em você.'),
    paragrafo('A Maldição do Açúcar se desfaz como paçoca na boca. Você pode comer o que quiser de novo.'),
    paragrafo('Dona Benedita aparece com o caderno da vovó aberto numa página nova: "Doceria Fit". Ela sorri: "Doce também é cuidar da gente."'),
    paragrafo('Fim da Maldição do Açúcar. A Doceria agora vende as receitas fit.'),
  ],
  action: { label: 'Vida nova!', width: 250 },
});
fs.writeFileSync(D + 'pacoca/function/lenda/capitulo_6.mcfunction',
  '# Capítulo 6: Vida Nova (fim da Maldição do Açúcar)\n# Chamado pela recompensa da conquista lenda/vida_nova; @s é o jogador que a ganhou.\n'
  + 'playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 1 1\ndialog show @s pacoca:lenda/capitulo_6\n');

// ---------- Doceria Fit: as trocas que o Doceiro ganha no final ----------
const trocas = [
  ['pacoca_fit', 1, 4], ['salada_de_frutas', 2, 1], ['tapioca', 2, 1],
  ['acai', 3, 1], ['frango_com_batata_doce', 3, 1], ['vitamina', 2, 2],
];
for (const [item, esmeraldas, qtd] of trocas) {
  escrever(`pacoca/villager_trade/doceiro/fit/emerald_${item}.json`, {
    wants: { id: 'minecraft:emerald', count: esmeraldas }, gives: { id: `pacoca:${item}`, count: qtd },
    max_uses: 12, xp: 5, reputation_discount: 0.05,
  });
}
escrever('pacoca/tags/villager_trade/doceiro/fit.json', { values: trocas.map(([item]) => `pacoca:doceiro/fit/emerald_${item}`) });
escrever('pacoca/trade_set/doceiro/fit.json', { amount: trocas.length, random_sequence: 'pacoca:trade_set/doceiro/fit', trades: '#pacoca:doceiro/fit' });

console.log('ok');
