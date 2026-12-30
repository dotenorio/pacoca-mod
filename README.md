# Paçoca — meu primeiro mod de Minecraft

## Baixar

**[Baixe a Paçoca no CurseForge](https://www.curseforge.com/minecraft/mc-mods/pacoca)**

Precisa do Minecraft Java 26.3, do Fabric Loader 0.20.1 ou mais novo e do Fabric API.

| | |
|---|---|
| ![A Doceria](docs/prints/doceria.png) | ![Dentro da Doceria, com a Dona Benedita na cela](docs/prints/dentro-da-doceria.png) |
| ![O Doceiro e a Panela de Doces](docs/prints/doceiro.png) | ![Os itens do mod](docs/prints/itens.png) |
| ![Um capítulo da lenda](docs/prints/dialogo.png) | ![A árvore de conquistas](docs/prints/conquistas.png) |

Mod para **Minecraft Java 26.3** com **Fabric** que adiciona a **Paçoca**: um docinho que
alimenta 2 pernis, pode ser comido mesmo de barriga cheia e dá **Velocidade I por 10 s**.

- Receita (sem formato fixo): trigo + açúcar + sementes de cacau → 2 paçocas
- No modo criativo: aba "Comidas e Bebidas"

E o **Bloco de Paçoca**: 9 paçocas na bancada viram um bloco (e o bloco volta a ser 9 paçocas).
Quebra rápido com pá e fica na aba "Blocos de Construção".

E a **Paçoca Picante** (paçoca + pó de blaze): ao comer, solta fogo e fumaça, te lança
para o alto e dá Queda Lenta para você pousar sem dano.

E os **fazendeiros** (aldeões de nível 1) podem vender 4 paçocas por 1 esmeralda.

## A Lenda da Paçoca

Uma história contada em conquistas (aba própria na tela de Progressos) e diálogos:

1. Pegue uma paçoca: começa a lenda.
2. No **bosque de cerejeiras** fica a **Vila Doceira**, que sempre tem uma **Doceria** (casinha de telhado
   rosa, com um canavial ao lado). Ao entrar nela pela primeira vez, você passa a renascer ali,
   mesmo se depois perder a sua cama. No baú estão o
   *Caderno de Receitas da Vovó*, uma Maçã Dourada, duas Poções Arremessáveis de Fraqueza, mudas de cana,
   3 bolas de slime e 2 esmeraldas.
3. Na cela de grades está a **Dona Benedita**, a última Doceira, transformada em aldeã zumbi.
   Pelo vão no pilar da cela, arremesse a poção nela e dê a maçã dourada. Uma barra no alto da tela conta
   quanto falta para ela acordar; enquanto isso, plante as canas no canteiro livre ao lado da casa.
   Quando ela acordar, abra a cela com a alavanca da parede.
   Perdido? O caderno é um livro: a página 2 diz o que fazer, e as receitas aparecem conforme a saúde sobe.
4. Curada, ela volta a trabalhar na **Panela de Doces** e vende Paçoca Picante, bolo, maçã dourada,
   bolas de slime e, no nível Mestre, a **Paçoca Dourada**.

A Panela de Doces só funciona com Doceiros: aldeões desempregados a ignoram.

Para testar rápido no criativo: `/place template pacoca:vila_doceira/doceria` coloca a doceria
na sua frente, e `/locate structure pacoca:vila_doceira` acha uma Vila Doceira.

## A Maldição do Açúcar (ligada por padrão)

Todo mundo novo já vem com ela. Para jogar sem, desligue em "Mais opções" ao criar o mundo
ou use `/gamerule pacoca:maldicao_do_acucar false`.
O design completo está em [docs/design-maldicao-do-acucar.md](docs/design-maldicao-do-acucar.md).

1. **Começo:** o jogador ganha o **Mapa da Doceria** (X vermelho numa Doceria próxima) e de 4 a 8 paçocas,
   conforme a distância,
   já **Acima do peso** (75): um pouco lento. O chat diz a distância até a vila e explica a barra de peso.
   Morrer não derruba os itens (`/gamerule keep_inventory false` desliga).
2. **Só doces:** paçocas, pé de moleque, brigadeiro, biscoito, mel, torta de abóbora e bolo. O resto é recusado.
3. **Peso (0 a 100, barra à direita, acima da fome):** doce engorda; treinar nos aparelhos emagrece
   rápido; correr (1 a cada 200 blocos), nadar (1 a cada 125) e pular emagrecem devagar.
   Cada faixa tem efeitos: abaixo do peso perde corações e o treino não dá saúde, no peso ideal (40 a 60) fica mais rápido,
   forte e regenera, acima do peso fica lento, e muito acima quebra vidro ao cair.
4. **Saúde (0 a 100%, barra rosa à esquerda):** aparece ao curar a Dona Benedita, que já te deixa em 20%.
   Sobe treinando e comendo comida fit; ficar no peso ideal também conta, mas só no dia em que você treinou.
   Cada título libera receitas novas (antes disso elas não aparecem no livro, e a bancada recusa):

   | Título | Saúde | Libera |
   | --- | --- | --- |
   | Iniciante | 20% | Esteira, Tênis de Corrida, Paçoca Fit, Salada de Frutas, Tapioca |
   | Ativo | 40% | Supino, Barra Fixa, Bicicleta, Remo, Rack, Halteres, Garrafinha, Açaí, Frango com Batata-doce, Vitamina |
   | Funcional | 60% | Caixa de Salto, Corda Naval, Pneu, Trenó, Kettlebell, Strap, Cinto de Levantar |
   | Atleta | 80% | Pórtico da Prova, Relógio Esportivo |

5. **Treinar:** botão direito nos aparelhos (e com halteres/kettlebell na mão). No **Rack**, fique dentro
   dele e agache/levante (Shift). Na **Caixa de Salto**, pule em cima. Na **Esteira**, clique para ligar e corra para a frente (com doce na mão, você come sem desligar).
   Supino, bicicleta e remo são sentados: Shift levanta.
   Comida fit: no máximo 3 por dia enquanto a maldição durar.
6. **Prova Híbrida:** botão direito no Pórtico. Corra 100 blocos antes de cada estação (Trenó 10, Remo 15,
   Corda Naval 20, Kettlebell 10) e passe por baixo do pórtico, em até 8 minutos.
   Sem a prova **e** sem comer a Paçoca Dourada, a saúde para em 99%, e o chat diz o que falta.
7. **Vida Nova:** com 100% a maldição quebra, o capítulo final da lenda aparece e os Doceiros por perto
   abrem a **Doceria Fit**.

Para testar rápido (precisa de cheats): `/pacoca peso <0-100>` e `/pacoca saude <0-100>` mudam o peso e a
saúde na hora, e `/give @s pacoca:supino` (etc.) pula a bancada. As barras só aparecem no modo sobrevivência.

## Pré-requisitos

- JDK 25 (ex.: Eclipse Temurin 25). Se `java -version` não mostrar 25, aponte o `JAVA_HOME`:
  `$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot"` (PowerShell)
- Não precisa instalar Gradle: o `gradlew` baixa a versão certa sozinho.

## Rodar no jogo (cliente de desenvolvimento)

```powershell
.\gradlew runClient
```

Abre um Minecraft já com o mod e o Fabric API carregados (o mundo de teste fica em `run/`).

Comandos para testar (precisam de permissão de operador; num mundo com cheats ligados já funcionam):

- `/pacoca vitrine`: monta em volta de você um mapa com tudo do mod e marca todas as conquistas.
  Itens em molduras ao norte, academia ao sul, Doceria (com a Dona Benedita) a leste e um Doceiro
  Mestre a oeste. Melhor num mundo plano, no criativo.
- `/pacoca academia`: põe todos os aparelhos em fila na sua frente e te dá os acessórios.

## Tirar os prints de novo

```powershell
.\gradlew runClientGameTest -Pprints
```

Um teste automático (`src/gametest`) abre o jogo, monta as cenas com comandos e salva os prints em
`build/run/clientGameTest/screenshots`. Se algo quebrar no mod, o teste falha. Com `-Pprints` a tela
fica em 1280x720 (aparece esticada); sem ele, a janela fica normal e dá para assistir os testes.

## Gerar o `.jar`

```powershell
.\gradlew build
```

O mod sai em `build/libs/pacoca-1.0.0.jar` (o `-sources.jar` é só o código-fonte).
Para usar no seu Minecraft normal, copie esse `.jar` para `%APPDATA%\.minecraft\mods`
junto com o Fabric API e abra o perfil **fabric-loader 26.3** no launcher.

## Onde fica cada coisa

| Arquivo | Para quê |
| --- | --- |
| `src/main/java/com/fernando/pacoca/PacocaMod.java` | Ponto de entrada (`onInitialize`) |
| `src/main/java/com/fernando/pacoca/ModItems.java` | Registro do item, comida e efeito |
| `src/main/java/com/fernando/pacoca/ModBlocks.java` | Registro do bloco e do item do bloco |
| `src/main/java/com/fernando/pacoca/PacocaPicanteItem.java` | Item com comportamento próprio (herda de `Item`) |
| `src/main/java/com/fernando/pacoca/ModVillagers.java` | Profissão Doceiro e o POI da Panela de Doces |
| `src/main/resources/data/pacoca/structure/` | A Doceria (`.nbt`, gerada por script) |
| `src/main/resources/data/minecraft/worldgen/template_pool/` | Pool de casas da vila de planície, com a Doceria incluída |
| `src/main/resources/data/pacoca/trade_set/` e `villager_trade/` | Trocas do Doceiro por nível |
| `src/main/resources/data/pacoca/advancement/lenda/` | Árvore de conquistas da lenda |
| `src/main/resources/data/pacoca/dialog/` e `function/` | Capítulos da história e os comandos que os mostram |
| `src/main/java/com/fernando/pacoca/Maldicao.java`, `PesoDoJogador.java`, `SaudeDoJogador.java` | A Maldição do Açúcar: a regra, o peso e a saúde |
| `src/main/java/com/fernando/pacoca/VilaDoceira.java` e `data/pacoca/worldgen/` | A vila do bosque de cerejeiras |
| `src/main/java/com/fernando/pacoca/treino/` | Aparelhos, repetições, Relógio Esportivo e a Prova Híbrida |
| `src/main/java/com/fernando/pacoca/client/` | O que só existe na tela: as barras e o relógio no HUD |
| `tools/` | Scripts Node que geraram a Doceria, as texturas, os modelos, os diálogos e as conquistas |

Para regerar a Doceria depois de editar o script:
`node tools/gerar-doceria.js ./nbt.js src/main/resources/data/pacoca/structure/vila_doceira/doceria.nbt`.
Para regerar a Vila Doceira: `node tools/gerar-vila-doceira.js <pasta>`, com a pasta `data/minecraft/worldgen` extraída do jar do jogo.
Os scripts de lore e conquistas escrevem na pasta atual: rode-os dentro de `src/main/resources/data/pacoca`.
| `src/main/resources/fabric.mod.json` | Manifesto do mod (tipo um `package.json`) |
| `src/main/resources/assets/pacoca/` | Textura, modelo e traduções (lado do cliente) |
| `src/main/resources/data/pacoca/recipe/` | Receitas de crafting (lado do servidor) |
| `src/main/resources/data/pacoca/loot_table/` | O que o bloco solta ao ser quebrado |
| `src/main/resources/data/pacoca/villager_trade/` | Trocas de aldeão (o que ele quer e o que dá) |
| `src/main/resources/data/minecraft/tags/` | Tags do jogo que o mod complementa (ex.: "minerável com pá", trocas do fazendeiro) |
| `gradle.properties` | Versões do Minecraft, Fabric Loader e Fabric API |
