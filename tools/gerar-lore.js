// Gera os diálogos (capítulos 1 a 5 da história) e as funções que os mostram. O 6 sai do gerar-dados-treino.js.
// Os textos ficam nos arquivos de idioma (assets/pacoca/lang), nas chaves "pacoca.lenda.capitulo_N.*":
// assim cada jogador lê a história no idioma dele. Lá, "%" se escreve "%%".
const fs = require('fs');
// n: número do capítulo; linhas: quantos parágrafos ele tem.
const capitulos = [
  { n: 1, nome: 'A Lenda da Paçoca', linhas: 4 },
  { n: 2, nome: 'O Caderno da Vovó', linhas: 4 },
  { n: 3, nome: 'A Doceira Acordou', linhas: 4 }, // curto de propósito: os três passos têm que aparecer sem rolar a tela
  { n: 4, nome: 'Negócio Doce', linhas: 3 },
  { n: 5, nome: 'Mestre Paçoqueiro', linhas: 3 },
];
function dialogo(n, linhas) {
  const texto = parte => ({ translate: `pacoca.lenda.capitulo_${n}.${parte}` });
  return JSON.stringify({
    type: 'minecraft:notice',
    title: { ...texto('titulo'), color: 'gold', bold: true },
    body: Array.from({ length: linhas }, (_, i) => ({ type: 'minecraft:plain_message', contents: texto(i + 1), width: 300 })),
    // width: o botão padrão tem 150px e cortava rótulos longos ("Bem-vinda de volta, Dona Benedita")
    action: { label: texto('botao'), width: 250 },
  }, null, 2) + '\n';
}
// O capítulo 5 de quem ainda está com a maldição (o Capitulos.java escolhe): a Dourada não é o fim.
fs.writeFileSync('dialog/lenda/capitulo_5_amaldicoado.json', dialogo('5_amaldicoado', 3));
for (const { n, nome, linhas } of capitulos) {
  fs.writeFileSync(`dialog/lenda/capitulo_${n}.json`, dialogo(n, linhas));
  fs.writeFileSync(`function/lenda/capitulo_${n}.mcfunction`,
    `# Capítulo ${n}: ${nome}\n# Chamado pela recompensa de uma conquista; @s é o jogador que a ganhou.\n` +
    `playsound minecraft:block.note_block.chime master @s ~ ~ ~ 1 1.2\n` +
    // Quem abre a janela é o Capitulos.java, quando o jogador não estiver com um baú ou uma troca aberta.
    `tag @s add pacoca.capitulo_${n}\n`);
}
console.log('ok', capitulos.length);
