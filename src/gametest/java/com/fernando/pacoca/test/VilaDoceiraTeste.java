package com.fernando.pacoca.test;

import static com.fernando.pacoca.test.Ajudante.jogador;
import static com.fernando.pacoca.test.Ajudante.limparTela;
import static com.fernando.pacoca.test.Ajudante.temConquista;
import static com.fernando.pacoca.test.Ajudante.verdade;

import com.fernando.pacoca.MapaDaDoceria;
import com.fernando.pacoca.PesoDoJogador;
import com.fernando.pacoca.SaudeDoJogador;
import com.fernando.pacoca.VilaDoceira;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;

/**
 * O começo da história num mundo de verdade: acha a Vila Doceira no bosque de cerejeiras, entra na Doceria
 * (conquista e ponto de renascimento) e cura a Dona Benedita (20% de saúde). Tira prints da vila.
 */
public class VilaDoceiraTeste implements FabricClientGameTest {
	private static final String NOME = "VilaDoceiraTeste";

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(Mundos::normal).create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("difficulty easy"); // no Pacífico a Dona Benedita (zumbi) sumiria
			server.runCommand("gamemode creative @a");
			context.waitTicks(30);
			context.setScreen(() -> null);

			BlockPos centro = server.computeOnServer(s -> MapaDaDoceria.encontrarDoceria(s.overworld(), jogador(s).blockPosition()));
			System.out.println("[" + NOME + "] Doceria em " + centro);
			if (centro == null) {
				throw new AssertionError("Não achou nenhuma Vila Doceira");
			}

			// Prints de cima: a vila inteira.
			server.runCommand("gamemode spectator @a");
			ver(context, server, centro.offset(-38, 34, 38), centro, "25-vila-doceira");
			ver(context, server, centro.offset(34, 20, -30), centro, "26-vila-doceira-de-perto");

			System.out.println("[" + NOME + "] " + server.computeOnServer(s -> resumo(s, centro)));
			verdade(server, NOME, "a vila tem mais de 15 peças", s -> vila(s, centro).getPieces().size() > 15);
			verdade(server, NOME, "tem aldeões", s -> contar(s, centro, Villager.class) > 0);
			verdade(server, NOME, "tem a Dona Benedita zumbi", s -> contar(s, centro, ZombieVillager.class) >= 1);
			// Um pouco de carvalho pode aparecer: às vezes uma vila comum do jogo nasce encostada nesta.
			verdade(server, NOME, "a madeira é de cerejeira", s -> madeiras(s, centro)[0] > 50 && madeiras(s, centro)[1] < madeiras(s, centro)[0] / 20);
			verdade(server, NOME, "a Doceria tem o baú e não tem barril",
					s -> temNaDoceria(s, centro, Blocks.CHEST) && !temNaDoceria(s, centro, Blocks.BARREL));

			verdade(server, NOME, "nenhuma rua passou por dentro da casa: o piso está inteiro", s -> pisoEstragado(s, centro) == 0);

			verdade(server, NOME, "o canteiro livre aceita cana (sem pétalas no caminho)", s -> {
				for (int x = 2; x <= 7; x++) {
					if (!s.overworld().getBlockState(VilaDoceira.naPlanta(doceria(s, centro), x, 1, 11)).canBeReplaced()) {
						return false;
					}
				}
				return true;
			});

			// Do lado de fora, no canavial, ainda não conta como entrar.
			server.runCommand("gamemode survival @a");
			irPara(server, centro, 4, 1, 11);
			context.waitTicks(25);
			verdade(server, NOME, "no canavial ainda não ganha a conquista", s -> !temConquista(s, "cheirinho_de_amendoim"));
			irPara(server, centro, 3, 1, 4);
			context.waitTicks(25);
			verdade(server, NOME, "entrar dá a conquista", s -> temConquista(s, "cheirinho_de_amendoim"));
			verdade(server, NOME, "morrer agora leva de volta para a Doceria", s -> {
				BlockPos renasce = BlockPos.containing(jogador(s).findRespawnPositionAndUseSpawnBlock(true, TeleportTransition.DO_NOTHING).position());
				return VilaDoceira.porDentro(doceria(s, centro)).isInside(renasce);
			});

			// Morrer sem cama (quebrada ou bloqueada), longe dali: volta para dentro da Doceria, com os itens.
			verdade(server, NOME, "a Doceria virou o início do mundo",
					s -> VilaDoceira.porDentro(doceria(s, centro)).isInside(s.getRespawnData().pos()));
			server.runOnServer(s -> {
				jogador(s).setRespawnPosition(null, false);
				jogador(s).getInventory().add(new ItemStack(Items.IRON_INGOT, 5));
			});
			irPara(server, centro, 40, 30, 40);
			server.runCommand("kill @a");
			context.waitTicks(10);
			context.runOnClient(mc -> mc.player.respawn());
			context.waitTicks(20);
			context.setScreen(() -> null);
			verdade(server, NOME, "quem morre sem cama renasce dentro da Doceria",
					s -> jogador(s).isAlive() && VilaDoceira.porDentro(doceria(s, centro)).isInside(jogador(s).blockPosition()));
			verdade(server, NOME, "morrer não derruba os itens", s -> jogador(s).getInventory().countItem(Items.IRON_INGOT) == 5);

			// Dá para chegar à porta por pelo menos uma das ruas, sem degrau de mais de um bloco. (Numa encosta, a
			// saída que dá para o paredão não tem jeito.)
			verdade(server, NOME, "tem um caminho bom até a porta", s -> {
				int boas = 0;
				for (int[] saida : new int[][] {{-1, 4, -1, 0}, {-1, 2, 0, -1}, {-1, 12, 0, 1}}) {
					boas += maiorDegrau(s, centro, saida) <= 1 ? 1 : 0;
				}
				return boas >= 1;
			});
			server.runCommand("gamemode spectator @a");
			ver(context, server, server.computeOnServer(s -> VilaDoceira.naPlanta(doceria(s, centro), -8, 9, -6)), centro, "29-entrada-da-doceria");
			server.runCommand("gamemode survival @a");
			irPara(server, centro, 3, 1, 4);

			// A cura mostra quanto falta e dá uma tarefa.
			server.runCommand("data merge entity @e[type=zombie_villager,name=\"Dona Benedita\",limit=1,sort=nearest] {ConversionTime:4000}");
			context.waitTicks(60);
			context.takeScreenshot("30-tempo-da-cura");
			verdade(server, NOME, "curar dá a tarefa da espera", s -> jogador(s).entityTags().contains("pacoca.deu_tarefa_da_cura"));

			// Com um baú aberto, o capítulo espera; ao fechar, ele abre.
			server.runOnServer(s -> jogador(s).openMenu(new SimpleMenuProvider((id, inventario, p) -> ChestMenu.threeRows(id, inventario), Component.literal("Teste"))));
			context.waitTicks(5);
			server.runCommand("execute as @a run function pacoca:lenda/capitulo_4");
			context.waitTicks(10);
			if (context.computeOnClient(mc -> mc.gui.screen() instanceof DialogScreen)) {
				throw new AssertionError("O capítulo abriu por cima do baú");
			}
			server.runOnServer(s -> jogador(s).closeContainer());
			context.waitTicks(10);
			if (!context.computeOnClient(mc -> mc.gui.screen() instanceof DialogScreen)) {
				throw new AssertionError("O capítulo devia abrir depois de fechar o baú");
			}
			System.out.println("[" + NOME + "] ok: o capítulo espera o baú fechar");
			context.setScreen(() -> null);

			// Curar a Dona Benedita ensina a treinar.
			verdade(server, NOME, "começa com 0% de saúde e o peso inicial",
					s -> SaudeDoJogador.get(jogador(s)) == 0 && Math.abs(PesoDoJogador.get(jogador(s)) - PesoDoJogador.INICIAL) < 1);
			server.runCommand("advancement grant @a only pacoca:lenda/cura_doce");
			context.waitTicks(25);
			context.takeScreenshot("27-benedita-acordou");
			context.setScreen(() -> null);
			context.waitTicks(25);
			verdade(server, NOME, "curar a Benedita leva a 20% de saúde", s -> SaudeDoJogador.get(jogador(s)) == 20);
			context.waitTicks(5);
			context.takeScreenshot("28-chat-depois-da-cura");
			limparTela(context);
		}
	}

	private static StructureStart vila(MinecraftServer server, BlockPos centro) {
		return server.overworld().structureManager().getStructureWithPieceAt(centro, e -> e.is(VilaDoceira.VILA));
	}

	private static PoolElementStructurePiece doceria(MinecraftServer server, BlockPos centro) {
		return VilaDoceira.acharDoceria(vila(server, centro));
	}

	/** O maior degrau entre a frente da casa e o começo da rua. saida = {x, z, passo em x, passo em z}, na planta. */
	static int maiorDegrau(MinecraftServer server, BlockPos centro, int[] saida) {
		int anterior = VilaDoceira.naPlanta(doceria(server, centro), 0, 1, 4).getY(), maior = 0;
		StringBuilder alturas = new StringBuilder();
		for (int passo = 0; passo <= 3; passo++) {
			BlockPos p = VilaDoceira.naPlanta(doceria(server, centro), saida[0] + saida[2] * passo, 0, saida[1] + saida[3] * passo);
			int altura = server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
			maior = Math.max(maior, Math.abs(altura - anterior));
			alturas.append(altura - anterior).append(' ');
			anterior = altura;
		}
		System.out.println("[" + NOME + "] degraus da saída: " + alturas);
		return maior;
	}

	/** Teleporta para um bloco da planta da Doceria. */
	private static void irPara(TestServerContext server, BlockPos centro, int x, int y, int z) {
		BlockPos p = server.computeOnServer(s -> VilaDoceira.naPlanta(doceria(s, centro), x, y, z));
		server.runCommand("tp @a %d.5 %d %d.5".formatted(p.getX(), p.getY(), p.getZ()));
	}

	private static void ver(ClientGameTestContext context, TestServerContext server, BlockPos de, BlockPos alvo, String nome) {
		server.runCommand("tp @a %d %d %d".formatted(de.getX(), de.getY(), de.getZ()));
		context.waitTicks(150); // o terreno ainda está sendo gerado
		limparTela(context);
		context.getInput().lookAt(alvo);
		context.waitTicks(40);
		context.takeScreenshot(nome);
	}

	private static int contar(MinecraftServer server, BlockPos centro, Class<? extends Entity> tipo) {
		return server.overworld().getEntitiesOfClass(tipo, new AABB(centro).inflate(80), e -> true).size();
	}

	private static Iterable<BlockPos> blocos(BoundingBox caixa) {
		return BlockPos.betweenClosed(caixa.minX(), caixa.minY(), caixa.minZ(), caixa.maxX(), caixa.maxY(), caixa.maxZ());
	}

	/** {quantos blocos de cerejeira, quantos de carvalho} há nas peças da vila (tábuas e troncos). */
	private static int[] madeiras(MinecraftServer server, BlockPos centro) {
		int[] total = new int[2];
		for (StructurePiece peca : vila(server, centro).getPieces()) {
			for (BlockPos pos : blocos(peca.getBoundingBox())) {
				if (!server.overworld().isLoaded(pos)) {
					continue;
				}
				BlockState estado = server.overworld().getBlockState(pos);
				if (estado.is(Blocks.CHERRY_PLANKS) || estado.is(Blocks.CHERRY_LOG)) {
					total[0]++;
				} else if (estado.is(Blocks.OAK_PLANKS)) { // tronco não conta: pode ser uma árvore do bosque ao lado
					total[1]++;
				}
			}
		}
		return total;
	}

	private static boolean temNaDoceria(MinecraftServer server, BlockPos centro, Block procurado) {
		for (BlockPos pos : blocos(VilaDoceira.porDentro(doceria(server, centro)))) {
			if (server.overworld().getBlockState(pos).is(procurado)) {
				return true;
			}
		}
		return false;
	}

	/** Quantos blocos do piso da casa não são mais os da planta. */
	static int pisoEstragado(MinecraftServer server, BlockPos centro) {
		int estragados = 0;
		for (int x = 2; x <= 7; x++) {
			for (int z = 1; z <= 7; z++) {
				BlockState piso = server.overworld().getBlockState(VilaDoceira.naPlanta(doceria(server, centro), x, 0, z));
				if (!piso.is(Blocks.CHERRY_PLANKS) && !piso.is(Blocks.BIRCH_PLANKS)) {
					estragados++;
				}
			}
		}
		return estragados;
	}

	private static String resumo(MinecraftServer server, BlockPos centro) {
		int[] m = madeiras(server, centro);
		return "peças=" + vila(server, centro).getPieces().size() + " aldeões=" + contar(server, centro, Villager.class)
				+ " cerejeira=" + m[0] + " carvalho=" + m[1];
	}
}
