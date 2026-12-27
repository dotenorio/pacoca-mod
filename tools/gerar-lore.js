// Gera os diálogos (capítulos da história) e as funções que os mostram.
const fs = require('fs');
const capitulos = [
  { titulo: 'A Lenda da Paçoca', botao: 'Continuar', texto: [
    'Dizem os mais velhos que, no bosque rosa das cerejeiras, havia uma vila que só fazia doces.',
    'Os Doceiros mexiam a Panela dia e noite, e o bosque inteiro cheirava a amendoim torrado.',
    'Até que os zumbis vieram e os Doceiros sumiram, um por um. Sem eles, o açúcar azedou e virou maldição: quem prova um doce não quer comer mais nada, e fica cada dia mais pesado. Como você.',
    'Dessa época só sobraram estas paçocas e um mapa velho, com um X vermelho. Siga o X até o bosque rosa e procure a casinha com um canavial cercado ao lado. Se alguém sabe quebrar a maldição, está lá.',
  ] },
  { titulo: 'O Caderno da Vovó', botao: 'Vou salvá-la', texto: [
    'As páginas estão manchadas de açúcar. Na última, uma letra tremida:',
    '"Minha filha Benedita foi mordida. Não tive coragem... tranquei ela atrás das grades da doceria. Se alguém achar este caderno: a fraqueza e a maçã dourada ainda podem salvá-la."',
    'No mesmo baú havia duas Poções Arremessáveis de Fraqueza (uma é de reserva) e uma Maçã Dourada.',
    'Dica: pelo vão no pilar da cela, arremesse a poção na Dona Benedita e dê a maçã dourada a ela. Só abra a porta depois que ela acordar. Cuidado: ela ainda morde!',
  ] },
  { titulo: 'A Doceira Acordou', botao: 'Bem-vinda de volta, Dona Benedita', texto: [
    // Curto de propósito: os três passos têm que aparecer sem rolar a tela.
    '"Quanto tempo eu dormi? E você... esse andar pesado é a Maldição do Açúcar! Para quebrar:"',
    '1) Abra a cela com a alavanca da parede.\n2) Compre comigo até eu virar Mestre e coma a Paçoca Dourada.\n3) Chegue ao peso ideal, treine e complete a Prova Híbrida.',
    '"Comece por uma Esteira: 4 ferros, 3 tapetes pretos e 1 redstone. O Tênis leva 2 couros, 2 linhas e 2 slimes do baú."',
    '"Sem esmeraldas? Plante as canas aqui ao lado, que eu compro o açúcar. E o Caderno relembra tudo."',
  ] },
  { titulo: 'Negócio Doce', botao: 'Fechado!', texto: [
    '"Paçoca Picante saindo! Receita do meu avô, com pó de blaze de verdade."',
    '"Continue comprando e vendendo comigo. Quando eu virar Mestre, te vendo a Paçoca Dourada: 12 esmeraldas e 4 barras de ouro."',
    '"E nada de moleza: treine todo dia! A Paçoca Dourada é o segredo da família, mas quem quebra a maldição é você."',
  ] },
  { titulo: 'Mestre Paçoqueiro', botao: 'Fim... por enquanto', texto: [
    'Você sente o poder do amendoim dourado correndo pelas veias.',
    'Dona Benedita enxuga uma lágrima no avental: "A vovó ia ficar orgulhosa."',
    'A Lenda da Paçoca está completa. O bosque rosa voltou a cheirar a amendoim torrado.',
  ] },
];
function dialogo(c) {
  return JSON.stringify({
    type: 'minecraft:notice',
    title: { text: c.titulo, color: 'gold', bold: true },
    body: c.texto.map(t => ({ type: 'minecraft:plain_message', contents: t, width: 300 })),
    // width: o botão padrão tem 150px e cortava rótulos longos ("Bem-vinda de volta, Dona Benedita")
    action: { label: c.botao, width: 250 },
  }, null, 2) + '\n';
}
// O capítulo 5 de quem ainda está com a maldição (o Capitulos.java escolhe): a Dourada não é o fim.
fs.writeFileSync('dialog/lenda/capitulo_5_amaldicoado.json', dialogo({
  titulo: 'Mestre Paçoqueiro', botao: 'Bora treinar!', texto: [
    'Você sente o poder do amendoim dourado correndo pelas veias.',
    'Dona Benedita enxuga uma lágrima no avental: "A vovó ia ficar orgulhosa."',
    '"O segredo da família já fez a parte dele. Agora falta a sua: treine até virar Atleta, complete a Prova Híbrida e chegue aos 100% de saúde. Aí a maldição quebra!"',
  ] }));
capitulos.forEach((c, i) => {
  const n = i + 1;
  fs.writeFileSync(`dialog/lenda/capitulo_${n}.json`, dialogo(c));
  fs.writeFileSync(`function/lenda/capitulo_${n}.mcfunction`,
    `# Capítulo ${n}: ${c.titulo}\n# Chamado pela recompensa de uma conquista; @s é o jogador que a ganhou.\n` +
    `playsound minecraft:block.note_block.chime master @s ~ ~ ~ 1 1.2\n` +
    // Quem abre a janela é o Capitulos.java, quando o jogador não estiver com um baú ou uma troca aberta.
    `tag @s add pacoca.capitulo_${n}\n`);
});
console.log('ok', capitulos.length);
