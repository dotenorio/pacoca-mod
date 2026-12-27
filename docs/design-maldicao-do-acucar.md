# A Maldição do Açúcar — documento de design

A segunda grande parte do mod. Os 9 passos da "Ordem de implementação" (no fim) já estão no jogo.

## O que mudou depois do teste de 26/12/2026

- **Vila Doceira** própria no bosque de cerejeiras, com a Doceria garantida (antes ela era sorteada nas vilas de
  planície). Medido em 60 mundos: sempre há um bosque com vaga para ela, a uns 2.000 blocos na metade dos casos
  e entre 300 e 5.300 nos extremos. O mapa anda até 1.000 blocos a mais para apontar uma em terreno plano.
- O jogador **começa com peso 75**. Correr na rua queima 1 a cada 200 blocos e nadar, 1 a cada 125: quem emagrece
  rápido é quem usa os aparelhos.
- **Morrer** não derruba os itens (o mundo com a maldição já abre com `keep_inventory` ligado), e a Doceria vira o
  início do mundo: quem perde a cama renasce lá.
- **Paçocas da viagem:** 4 até 1.500 blocos, 6 até 3.000 e 8 acima disso.
- O peso ideal só dá saúde **no dia em que o jogador treinou**.
- **Curar a Dona Benedita já dá 20%** (Iniciante). Ela explica o que fazer e o que juntar, e cada título novo diz
  os materiais do próximo.
- As receitas da academia e as fit só aparecem no livro **com o título que as libera**.
- **Espera da cura:** uma barra rosa mostra o tempo que falta, e o jogador recebe uma tarefa (plantar as canas no
  canteiro da Doceria). Longe dali a cura para, porque o jogo só roda perto do jogador.
- **Capítulos esperam a tela fechar:** um capítulo conquistado no meio de uma troca ou com o baú aberto só abre
  depois. Antes ele fechava a troca e os itens caíam no chão.
- O baú sempre traz 2 esmeraldas: dá para fazer a primeira compra sem esperar a cana crescer.
- Slime sem pântano: 3 bolas no baú, Pneu com 4 e a Dona Benedita vende 4 por 1 esmeralda.
- A barra de saúde só aparece depois da cura.

## A ideia em uma frase

O jogador nasce amaldiçoado: só consegue comer os doces da Doceria. Os doces fazem ele engordar,
o exercício faz ele emagrecer (e dá fome, que pede mais doce). Treinando e aprendendo receitas fit,
ele vai ficando mais saudável até chegar a **100% saudável**, quebrar a maldição e trocar os doces
por comida fit de vez.

## O modo é opcional

A maldição muda o jogo inteiro, então ela só vale quando o jogador escolhe:

- Uma opção de mundo (gamerule `pacoca:maldicao_do_acucar`, desligada por padrão), **ou**
- Um item da lenda que o jogador decide usar (ex.: comer a "Paçoca Amaldiçoada").

Sem a maldição, o mod continua como hoje: paçocas, Doceria, Dona Benedita.

## 1. Começo: o mapa da Doceria

- Ao nascer (com a maldição ligada), o jogador recebe um **Mapa da Doceria**.
- É um mapa de exploração, igual ao do cartógrafo, com um X na Vila Doceira mais próxima (ou numa um pouco mais longe, se for mais plana).
- Junto vem um pequeno estoque de paçocas para aguentar a viagem.

## 2. O peso

Uma barra nova no HUD, de 0 a 100:

| Faixa  | Estado          | Efeitos                                                        |
|--------|-----------------|----------------------------------------------------------------|
| 0–19   | Abaixo do peso  | Fraqueza, menos corações máximos, treino não dá saúde          |
| 20–39  | Leve            | Nenhum                                                         |
| 40–60  | **Peso ideal**  | Bônus: Velocidade e Força leves, regenera mais rápido          |
| 61–80  | Acima do peso   | Lentidão I, pulo mais baixo                                    |
| 81–100 | Muito acima     | Lentidão II, cansa rápido, quebra blocos frágeis ao cair neles |

- **Sobe:** comendo doce (cada doce tem seu "peso").
- **Desce:** fazendo exercício (principalmente treinar nas máquinas; correr, nadar e pular queimam pouco).
- Exercício gasta fome: esse é o ciclo doce → peso → treino → fome → doce. Queimar 1 de peso treinando custa
  cerca de meia coxinha, nos aparelhos e na esteira (`Treino.FOME_POR_PESO`); a Garrafinha corta pela metade.

## 3. Saúde (a progressão)

Além do peso, o jogador tem um **Nível de Saúde** de 0% a 100%. Ele sobe quando o jogador:

- passa tempo no peso ideal (só nos dias em que treinou),
- completa treinos,
- come comida fit (quando já tiver receitas).

Cada faixa libera receitas e equipamentos novos:

| Saúde | Título          | Libera                                                |
|-------|-----------------|-------------------------------------------------------|
| 0%    | Formiguinha     | Só doces                                              |
| 20%   | Iniciante       | Primeiras receitas fit, Esteira, Tênis de Corrida     |
| 40%   | Ativo           | Academia completa, Garrafinha                         |
| 60%   | Funcional       | Treino Funcional, Strap                     |
| 80%   | Atleta          | Prova Híbrida, Relógio Esportivo                      |
| 100%  | 100% Saudável   | Quebra a maldição, final da lenda                     |

## 4. Os treinos

Quatro estilos, cada um com seus blocos/máquinas:

### Corrida
- Correr conta distância. Correr com o **Tênis de Corrida** rende mais.
- **Pista de Corrida**: bloco de chão que dá bônus de treino quando você corre em cima.
- **Esteira**: correr parado na base.

### Academia (musculação)
- **Banco de Supino**, **Barra Fixa**, **Bicicleta Ergométrica**, **Halteres**.
- **Rack de Agachamento**: segure Shift (agachar) no rack para fazer as repetições; é a máquina
  que mais queima peso na academia.
- Clique direito para usar; cada máquina tem uma animação curta e queima peso.

### Treino Funcional (estilo CrossFit)
- **Kettlebell**, **Caixa de Salto** (box jump), **Corda Naval**, **Pneu** para virar.
- Treinos rápidos e intensos: queimam peso mais rápido, e a fome também vem mais rápido.

### Prova Híbrida (estilo Hyrox)
- A grande prova do mod: um percurso com **corrida entre estações** (empurrar trenó, remo,
  corda naval, carregar peso, etc.).
- Tem tempo limite. Completar a prova é um dos requisitos para chegar a 100%.

> Nomes no jogo: usar nomes genéricos ("Treino Funcional", "Prova Híbrida") em vez de
> "CrossFit" e "Hyrox", que são marcas registradas.

## 5. Acessórios

| Acessório          | Onde usa       | Efeito                                         |
|--------------------|----------------|------------------------------------------------|
| Tênis de Corrida   | Botas          | Corre mais rápido, corrida queima mais peso    |
| Garrafinha         | Mão secundária | Reduz a fome gasta durante o treino            |
| Strap    | Inventário     | Máquinas de academia rendem mais               |
| Relógio Esportivo  | Inventário     | Mostra peso, saúde e batimentos no HUD         |
| Cinto de Levantar  | Calças         | Treino Funcional rende mais                    |

## 6. Comida fit

O **Caderno de Receitas da Vovó** é um livro de verdade (botão direito abre): capa, o que fazer agora (com um link
para reler a história), os doces, as receitas fit e a academia. As páginas são montadas na hora por `CadernoDaVovo`,
e as que a saúde ainda não liberou aparecem "grudadas". As receitas fit, conforme a saúde sobe:

- Paçoca Fit (amendoim sem açúcar)
- Salada de Frutas
- Tapioca
- Açaí na tigela (sem xarope)
- Frango com Batata-doce
- Vitamina de Banana / Shake

Comida fit mata a fome sem engordar e dá um pouco de saúde. Antes de 100% só dá para comer
algumas por dia (a maldição ainda puxa para o doce).

## 7. Final: 100% saudável

- Ao chegar a 100%, a maldição quebra: o jogador pode comer qualquer coisa de novo.
- A Dona Benedita abre a **Doceria Fit** e passa a vender as receitas fit.
- Conquista final na aba da Lenda: **"Vida Nova"**.

## Conquistas novas (aba A Lenda da Paçoca)

- Amaldiçoado: comer o primeiro doce com a maldição ativa
- Primeiro Treino: usar uma máquina de academia
- Dia de Perna: fazer 100 agachamentos no rack
- No Ponto: ficar 1 dia inteiro no peso ideal
- Maratonista: correr 42 km
- Funcional: completar um Treino Funcional
- Prova Híbrida: completar a prova
- Vida Nova: chegar a 100% saudável

## Ordem de implementação

1. Mapa da Doceria ao nascer
2. Barra de peso no HUD (doce sobe, correr/pular desce)
3. Efeitos de cada faixa de peso
4. Gamerule da maldição (só come doce)
5. Primeiras máquinas: Esteira e Tênis de Corrida
6. Nível de Saúde e as primeiras receitas fit
7. Academia e Treino Funcional
8. Prova Híbrida
9. Final 100% saudável e conquistas
