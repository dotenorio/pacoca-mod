package com.fernando.pacoca.test;

import com.fernando.pacoca.FaixaDePeso;
import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PesoDoJogador;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Testa a barra de peso: começa em 75, doce faz subir, correr e pular fazem descer,
 * e o número chega certinho no cliente (é o que a barra desenha). Tira dois prints da barra.
 */
public class PesoTeste implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule pacoca:maldicao_do_acucar true"); // o peso só vale com a maldição
			server.runCommand("tp @a ~ ~ ~ 0 -10"); // olha para o horizonte

			conferir(context, server, PesoDoJogador.INICIAL, "o peso inicial");
			if (server.computeOnServer(s -> FaixaDePeso.de(PesoDoJogador.get(jogador(s)))) != FaixaDePeso.ACIMA_DO_PESO) {
				throw new AssertionError("O jogador devia começar Acima do peso");
			}

			server.runOnServer(s -> PesoDoJogador.set(jogador(s), 50));
			conferir(context, server, 50, "no meio do ideal");
			print(context, "08-peso-ideal");

			if (server.computeOnServer(s -> jogador(s).entityTags().contains("pacoca.lembrou_doce"))) {
				throw new AssertionError("O lembrete do doce só devia vir depois de comer um");
			}
			// 8 Pés de Moleque (4 cada) = +32 → 82, já na faixa "muito acima".
			comer(server, ModItems.PE_DE_MOLEQUE, 8);
			conferir(context, server, 82, "depois de 8 pés de moleque");
			if (!server.computeOnServer(s -> jogador(s).entityTags().contains("pacoca.lembrou_doce"))) {
				throw new AssertionError("O primeiro doce devia trazer o lembrete");
			}
			print(context, "09-peso-muito-acima");

			// Correr 1.200 blocos (1 a cada 200 → -6), nadar 250 (1 a cada 125 → -2) e pular 40 vezes (-1): 82 - 9 = 73.
			// Em vez de correr de verdade, somamos direto nas estatísticas que o PesoDoJogador lê.
			server.runOnServer(s -> {
				ServerPlayer player = jogador(s);
				player.awardStat(Stats.SPRINT_ONE_CM, 1200 * 100);
				player.awardStat(Stats.SWIM_ONE_CM, 250 * 100);
				player.awardStat(Stats.JUMP, 40);
			});
			conferir(context, server, 73, "depois de correr, nadar e pular");

			// O peso nunca passa de 100: comer além disso não estoura a barra.
			server.runOnServer(s -> PesoDoJogador.set(jogador(s), 98));
			comer(server, ModItems.PACOCA_DOURADA, 1);
			conferir(context, server, 100, "no limite de 100");
		}
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** Come de verdade: finishUsingItem é o que o jogo chama quando a animação de comer termina. */
	private static void comer(TestServerContext server, Item doce, int quantos) {
		server.runOnServer(s -> {
			ServerPlayer player = jogador(s);
			for (int i = 0; i < quantos; i++) {
				new ItemStack(doce).finishUsingItem(player.level(), player);
			}
		});
	}

	/** Confere o peso no servidor e espera o mesmo valor chegar no cliente. */
	private static void conferir(ClientGameTestContext context, TestServerContext server, double esperado, String quando) {
		context.waitTicks(5); // um tick para o PesoDoJogador contar o exercício, mais uns para o pacote chegar
		double noServidor = server.computeOnServer(s -> PesoDoJogador.get(jogador(s)));
		if (Math.abs(noServidor - esperado) > 0.01) {
			throw new AssertionError("Peso " + quando + ": esperava " + esperado + ", o servidor tem " + noServidor);
		}
		context.waitFor(mc -> Math.abs(PesoDoJogador.get(mc.player) - esperado) <= 0.01, 40);
		System.out.println("[PesoTeste] peso " + quando + " = " + noServidor);
	}

	private static void print(ClientGameTestContext context, String nome) {
		context.setScreen(() -> null); // fecha a tela da lenda, se a conquista da paçoca abriu
		context.runOnClient(mc -> {
			mc.gui.hud.getChat().clearMessages(false);
			mc.gui.toastManager().clear();
		});
		context.waitTicks(5);
		context.takeScreenshot(nome);
	}
}
