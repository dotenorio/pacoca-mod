package com.fernando.pacoca.test;

import com.fernando.pacoca.treino.Aparelhos;
import com.fernando.pacoca.treino.Treino;

import static com.fernando.pacoca.test.Ajudante.jogador;
import static com.fernando.pacoca.test.Ajudante.limparTela;
import static com.fernando.pacoca.test.Ajudante.temConquista;
import static com.fernando.pacoca.test.Ajudante.usarBloco;
import static com.fernando.pacoca.test.Ajudante.usarItem;

import com.fernando.pacoca.Maldicao;
import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.SaudeDoJogador;
import com.fernando.pacoca.VidaNova;
import com.fernando.pacoca.treino.ProvaHibrida;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Testa a Prova Híbrida (passo 8) e o final (passo 9), do começo ao fim:
 * larga no pórtico, corre, faz as quatro estações, cruza a chegada, chega a 100% de saúde,
 * a maldição quebra e a Doceria Fit abre. Prints: a prova em andamento e o capítulo final.
 */
public class ProvaTeste implements FabricClientGameTest {
	private static final String NOME = "ProvaTeste";

	private static final BlockPos PORTICO = new BlockPos(0, -60, 0);
	private static final BlockPos TRENO = new BlockPos(3, -60, 0);
	private static final BlockPos REMO = new BlockPos(6, -60, 0);
	private static final BlockPos CORDA = new BlockPos(9, -60, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("difficulty peaceful");
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");
			server.runCommand("setblock 0 -60 0 pacoca:portico_da_prova[facing=south]");
			server.runCommand("setblock 3 -60 0 pacoca:treno[facing=south]");
			server.runCommand("setblock 6 -60 0 pacoca:remo[facing=south]");
			server.runCommand("setblock 9 -60 0 pacoca:corda_naval[facing=south]");
			// A Dona Benedita por perto, para ver a Doceria Fit abrir no final.
			server.runCommand("summon villager 4 -60 6 {NoAI:1b,VillagerData:{profession:\"pacoca:doceiro\",level:2,type:\"minecraft:plains\"}}");
			server.runCommand("tp @a 0.5 -60 2.5 180 0");
			context.waitTicks(5);

			// Sem o título Atleta, o pórtico não deixa largar.
			server.runOnServer(s -> SaudeDoJogador.set(jogador(s), 60));
			server.runOnServer(s -> usarBloco(s, PORTICO));
			Ajudante.verdade(server, NOME, "Funcional (60%) não pode largar", s -> !ProvaHibrida.emAndamento(jogador(s)));

			// Atleta (92%): larga.
			server.runOnServer(s -> SaudeDoJogador.set(jogador(s), 92));
			// Clique de verdade, mirando no vão entre as colunas (antes só as colunas, finas, aceitavam).
			server.runCommand("tp @a 0.5 -60 2.5 180 30");
			context.waitTicks(5);
			context.getInput().holdKeyFor(o -> o.keyUse, 2);
			context.waitTicks(3);
			Ajudante.verdade(server, NOME, "Atleta larga a prova", s -> ProvaHibrida.emAndamento(jogador(s)));

			correr(context, server);
			// Trenó: atrás dele (ao sul), olhando para ele (norte), segurando W.
			server.runCommand("tp @a 3.5 -60 1.5 180 20");
			context.waitTicks(3);
			context.getInput().holdKeyFor(o -> o.keyUp, 10 * 15 + 10);
			Ajudante.verdade(server, NOME, "empurrou o trenó 10 vezes", s -> Treino.repeticoes(jogador(s), Aparelhos.TRENO) >= 10);
			correr(context, server);
			// Remo: senta e rema segurando W, depois levanta com Shift.
			server.runOnServer(s -> usarBloco(s, REMO));
			context.waitTicks(3);
			context.getInput().holdKeyFor(o -> o.keyUp, 15 * 20 + 10);
			Ajudante.verdade(server, NOME, "remou 15 vezes", s -> Treino.repeticoes(jogador(s), Aparelhos.REMO) >= 15);
			context.getInput().holdKeyFor(o -> o.keyShift, 3);
			context.waitTicks(5);
			server.runCommand("tp @a 9.5 -60 2.5 180 0");
			context.waitTicks(3);

			// Print 20: no meio da prova (a linha da prova aparece em cima da barra de itens).
			correr(context, server);
			estacao(context, server, CORDA, 5, 7);
			limparTela(context);
			context.takeScreenshot("20-prova-hibrida");
			estacao(context, server, CORDA, 15, 7);

			correr(context, server);
			server.runOnServer(s -> jogador(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KETTLEBELL)));
			// Segura o botão direito: o braço sobe, conta, desce e sobe de novo, 10 vezes.
			context.getInput().holdKeyFor(o -> o.keyUse, 10 * 12 + 15);
			System.out.println("[ProvaTeste] kettlebell: " + server.computeOnServer(s -> Treino.repeticoes(jogador(s), Aparelhos.KETTLEBELL)));
			Ajudante.verdade(server, NOME, "a saúde para em 99% antes de completar a prova", s -> SaudeDoJogador.get(jogador(s)) <= 99);

			// Chegada: basta passar por baixo do arco.
			server.runOnServer(s -> jogador(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
			server.runCommand("tp @a 0.5 -60 0.5 180 0");
			context.waitTicks(5);
			Ajudante.verdade(server, NOME, "completou a prova", s -> ProvaHibrida.completou(jogador(s)));
			Ajudante.verdade(server, NOME, "ganhou a conquista Prova Híbrida", s -> temConquista(s, "prova_hibrida"));
			// Falta a Paçoca Dourada: sem ela a maldição não quebra.
			Ajudante.verdade(server, NOME, "sem a Paçoca Dourada, para em 99%",
					s -> SaudeDoJogador.get(jogador(s)) == 99 && !VidaNova.curado(jogador(s)));
			server.runCommand("advancement grant @a only pacoca:lenda/mestre_pacoqueiro");
			context.waitTicks(5);
			Ajudante.verdade(server, NOME, "chegou a 100% de saúde", s -> SaudeDoJogador.get(jogador(s)) == 100);
			Ajudante.verdade(server, NOME, "a maldição quebrou", s -> VidaNova.curado(jogador(s)));
			Ajudante.verdade(server, NOME, "ganhou a conquista Vida Nova", s -> temConquista(s, "vida_nova"));
			Ajudante.verdade(server, NOME, "a Dona Benedita vende Açaí (Doceria Fit)", ProvaTeste::doceiraVendeAcai);

			// Print 21: o capítulo final da lenda (a recompensa da conquista abre o diálogo).
			context.waitTicks(20);
			context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
			context.takeScreenshot("21-vida-nova");
			context.setScreen(() -> null);
			context.waitTicks(3); // o capítulo aberto pausa o jogo; fechado, o servidor volta a rodar
			Ajudante.verdade(server, NOME, "o jogador não está mais amaldiçoado", s -> !Maldicao.estaAmaldicoado(jogador(s)));
		}
	}

	/** Soma 100 blocos de corrida nas estatísticas (como se o jogador tivesse corrido) e espera a prova perceber. */
	private static void correr(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> jogador(s).awardStat(Stats.SPRINT_ONE_CM, ProvaHibrida.BLOCOS_POR_CORRIDA * 100));
		context.waitTicks(3);
	}

	/** Faz "vezes" repetições no aparelho, esperando o tempo mínimo entre elas. */
	private static void estacao(ClientGameTestContext context, TestServerContext server, BlockPos aparelho, int vezes, int ticksEntre) {
		for (int i = 0; i < vezes; i++) {
			server.runOnServer(s -> usarBloco(s, aparelho));
			context.waitTicks(ticksEntre);
		}
	}

	private static boolean doceiraVendeAcai(MinecraftServer server) {
		AABB area = jogador(server).getBoundingBox().inflate(20);
		return jogador(server).level().getEntitiesOfClass(Villager.class, area, v -> true).stream()
				.anyMatch(v -> v.getOffers().stream().anyMatch(oferta -> oferta.getResult().is(ModItems.ACAI)));
	}
}
