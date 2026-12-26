package com.fernando.pacoca.test;

import com.fernando.pacoca.ModVillagers;
import com.fernando.pacoca.PacocaMod;
import com.fernando.pacoca.SaudeDoJogador;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.phys.AABB;

/**
 * Testa duas regras:
 *  1. Livro de receitas: sem a maldição, pegar ferro NÃO mostra a academia (mas o Bloco de Paçoca
 *     mostra a receita de volta para paçoca); com a maldição, cada título mostra só as suas.
 *  2. Ofício de Doceiro: antes da "Cura Doce", um aldeão desempregado ignora a Panela de Doces;
 *     depois, ele vira Doceiro nela.
 */
public class OficioEAcademiaTeste implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(Mundos::semMaldicao).create()) {
			TestServerContext server = world.getServer();

			// --- 1. Livro de receitas ---
			server.runCommand("give @a minecraft:iron_ingot 3");
			server.runCommand("give @a pacoca:pacoca_block");
			context.waitTicks(5);
			verdade(server, "o bloco mostra a receita de volta para paçoca", s -> temReceita(s, "pacoca_from_block"));
			verdade(server, "sem maldição o ferro não mostra a esteira", s -> !temReceita(s, "esteira"));
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");
			context.waitTicks(5);
			server.runCommand("give @a minecraft:wheat");
			server.runCommand("give @a minecraft:potato");
			server.runCommand("give @a minecraft:bowl");
			context.waitTicks(25);
			for (String segredo : new String[] {"esteira", "caixa_de_salto", "portico_da_prova", "pacoca_fit", "tapioca", "acai"}) {
				verdade(server, "antes de curar a Benedita não aparece: " + segredo, s -> !temReceita(s, segredo));
			}
			server.runOnServer(s -> SaudeDoJogador.set(jogador(s), 20));
			verdade(server, "Iniciante vê a esteira e a Paçoca Fit", s -> temReceita(s, "esteira") && temReceita(s, "pacoca_fit"));
			verdade(server, "Iniciante não vê a Caixa de Salto nem o supino", s -> !temReceita(s, "caixa_de_salto") && !temReceita(s, "supino"));
			server.runOnServer(s -> SaudeDoJogador.set(jogador(s), 60));
			verdade(server, "Funcional vê a Caixa de Salto, mas não o pórtico", s -> temReceita(s, "caixa_de_salto") && !temReceita(s, "portico_da_prova"));
			server.runCommand("gamerule pacoca:maldicao_do_acucar false");

			// --- /pacoca academia: monta os 11 aparelhos em fila na frente do jogador ---
			server.runCommand("execute as @p at @p rotated 0 0 run pacoca academia");
			context.waitTicks(2);
			verdade(server, "o comando montou todos os aparelhos", s -> contarAparelhos(s) == 11);
			verdade(server, "o comando deu os halteres", s -> jogador(s).getInventory().countItem(com.fernando.pacoca.ModItems.HALTERES) == 1);
			server.runCommand("tp @p ~ ~ ~ 0 25");
			context.setScreen(() -> null);
			context.runOnClient(mc -> mc.gui.toastManager().clear());
			context.waitTicks(20);
			context.takeScreenshot("22-academia-montada");

			// --- 2. Ofício de Doceiro ---
			verdade(server, "antes da cura o desempregado ignora a panela", s -> !desempregadoAceitaPanela(s));
			server.runCommand("advancement grant @a only pacoca:lenda/cura_doce");
			// A conquista abre o capítulo da lenda; com uma tela aberta o jogo fica pausado. Fechamos.
			context.waitTicks(5);
			context.setScreen(() -> null);
			esperar(context, server, "depois da cura o desempregado aceita a panela", OficioEAcademiaTeste::desempregadoAceitaPanela, 100);

			// Um aldeão de verdade pegando o emprego: panela ao lado dele, e esperamos até 60 s.
			// De dia e no Pacífico: sem zumbis, o aldeão não entra em pânico e foge para longe da panela.
			server.runCommand("time set noon");
			server.runCommand("difficulty peaceful");
			server.runCommand("setblock ~3 ~ ~ pacoca:panela_de_doces");
			server.runCommand("summon minecraft:villager ~2 ~ ~2 {VillagerData:{profession:\"minecraft:none\",level:1,type:\"minecraft:plains\"}}");
			// A IA do aldeão sorteia quando procurar emprego, então damos até 2 minutos de jogo.
			try {
				esperar(context, server, "o aldeão virou Doceiro na panela", OficioEAcademiaTeste::temDoceiroPerto, 2400);
			} catch (AssertionError falhou) {
				System.out.println("[OficioEAcademiaTeste] aldeões: " + server.computeOnServer(OficioEAcademiaTeste::diagnostico));
				throw falhou;
			}
		}
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static boolean temReceita(MinecraftServer server, String nome) {
		ResourceKey<Recipe<?>> chave = ResourceKey.create(Registries.RECIPE, PacocaMod.id(nome));
		return jogador(server).getRecipeBook().contains(chave);
	}

	private static boolean desempregadoAceitaPanela(MinecraftServer server) {
		var panela = server.registryAccess().lookupOrThrow(Registries.POINT_OF_INTEREST_TYPE).getOrThrow(ModVillagers.PANELA_POI_KEY);
		return VillagerProfession.ALL_ACQUIRABLE_JOBS.test(panela);
	}

	/** Onde está cada aldeão, que profissão tem e o que ele lembra de emprego (para entender uma falha). */
	private static String diagnostico(MinecraftServer server) {
		ServerPlayer player = jogador(server);
		StringBuilder texto = new StringBuilder();
		for (Villager v : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(64), v -> true)) {
			texto.append(v.blockPosition()).append(' ').append(v.getVillagerData().profession().getRegisteredName())
					.append(" potencial=").append(v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.POTENTIAL_JOB_SITE))
					.append(" emprego=").append(v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE))
					.append("; ");
		}
		return texto.toString();
	}

	private static int contarAparelhos(MinecraftServer server) {
		ServerPlayer player = jogador(server);
		int total = 0;
		for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(
				player.blockPosition().offset(-20, -1, -20), player.blockPosition().offset(20, 2, 20))) {
			var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(pos).getBlock());
			if (id.getNamespace().equals("pacoca") && !id.getPath().equals("panela_de_doces")) {
				total++;
			}
		}
		return total;
	}

	private static boolean temDoceiroPerto(MinecraftServer server) {
		ServerPlayer player = jogador(server);
		AABB area = player.getBoundingBox().inflate(16);
		return !player.level().getEntitiesOfClass(Villager.class, area,
				v -> v.getVillagerData().profession().is(ModVillagers.DOCEIRO_KEY)).isEmpty();
	}

	/**
	 * Espera até a condição ficar verdadeira, andando o jogo de 20 em 20 ticks. O servidor de teste fica
	 * parado entre um passo e outro, então só context.waitTicks faz o tempo do jogo andar.
	 */
	private static void esperar(ClientGameTestContext context, TestServerContext server, String oQue,
			java.util.function.Predicate<MinecraftServer> teste, int maxTicks) {
		for (int t = 0; t <= maxTicks; t += 20) {
			if (server.computeOnServer(teste::test)) {
				System.out.println("[OficioEAcademiaTeste] ok: " + oQue + " (" + t + " ticks)");
				return;
			}
			context.waitTicks(20);
		}
		throw new AssertionError("Falhou (tempo esgotado): " + oQue);
	}

	private static void verdade(TestServerContext server, String oQue, java.util.function.Predicate<MinecraftServer> teste) {
		if (!server.computeOnServer(teste::test)) {
			throw new AssertionError("Falhou: " + oQue);
		}
		System.out.println("[OficioEAcademiaTeste] ok: " + oQue);
	}
}
