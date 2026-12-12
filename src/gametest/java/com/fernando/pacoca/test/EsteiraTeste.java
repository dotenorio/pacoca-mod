package com.fernando.pacoca.test;

import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PesoDoJogador;
import com.fernando.pacoca.SaudeDoJogador;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Testa a Esteira e o Tênis de Corrida de verdade: o robô segura W e Ctrl (correr) em cima da esteira.
 * Confere que o jogador não sai do lugar, que o peso desce, e que com o tênis desce mais.
 */
public class EsteiraTeste implements FabricClientGameTest {

	/** Quantos ticks correndo em cada rodada (5 segundos). */
	private static final int TICKS_CORRENDO = 100;

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			// Mundo novo sem mexer em nada: a Maldição já vem ligada (é o padrão).
			if (!server.computeOnServer(s -> s.getGameRules().get(com.fernando.pacoca.Maldicao.MALDICAO_DO_ACUCAR))) {
				throw new AssertionError("A Maldição do Açúcar devia vir ligada por padrão");
			}
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");
			// Esteira virada para o norte em (0, -60, 0), em cima do chão do mundo plano, e outra ao lado para o print.
			server.runCommand("setblock 0 -60 0 pacoca:esteira[facing=north]");
			server.runCommand("setblock 3 -60 0 pacoca:esteira[facing=north]");
			context.waitTicks(5);

			// Desligada (é assim que ela nasce): parado em cima, o jogador não é levado e não treina nada.
			server.runCommand("tp @a 0.5 -59.75 0.6 180 30");
			context.waitTicks(30);
			if (!server.computeOnServer(s -> jogador(s).blockPosition().equals(new BlockPos(0, -60, 0)))) {
				throw new AssertionError("Desligada, a esteira não devia levar o jogador");
			}
			// Liga com o botão direito, mirando na esteira (como o jogador faria).
			context.getInput().lookAt(new BlockPos(0, -60, 0));
			context.waitTicks(2);
			context.getInput().pressKey(o -> o.keyUse);
			context.waitTicks(5);
			if (!server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(0, -60, 0)).getValue(com.fernando.pacoca.EsteiraBlock.LIGADA))) {
				throw new AssertionError("O botão direito devia ligar a esteira");
			}
			System.out.println("[EsteiraTeste] ok: desligada não leva, botão direito liga");
			server.runCommand("setblock 3 -60 0 pacoca:esteira[facing=north,ligada=true]");

			// Rodada 1: descalço.
			double semTenis = correrNaEsteira(context, server);
			System.out.println("[EsteiraTeste] queimou sem tênis: " + semTenis);
			if (semTenis < 0.5) {
				throw new AssertionError("Correr 5 s na esteira devia queimar pelo menos 0,5 de peso, queimou " + semTenis);
			}

			// Treinar na esteira também dá saúde (0,5% para cada 1 de peso queimado nela).
			double saude = server.computeOnServer(s -> SaudeDoJogador.get(jogador(s)));
			System.out.println("[EsteiraTeste] saúde depois do treino: " + saude);
			if (saude < 0.2) {
				throw new AssertionError("Treinar na esteira devia dar saúde, deu " + saude);
			}

			// Rato de Academia: já correu na esteira; falta uma repetição em cada aparelho.
			if (server.computeOnServer(s -> temConquista(s, "rato_de_academia"))) {
				throw new AssertionError("Rato de Academia não devia sair só com a esteira");
			}
			server.runOnServer(s -> {
				for (var aparelho : com.fernando.pacoca.treino.Aparelhos.TODOS) {
					com.fernando.pacoca.treino.Treino.repeticao(jogador(s), aparelho);
				}
			});
			context.waitTicks(2);
			if (!server.computeOnServer(s -> temConquista(s, "rato_de_academia"))) {
				throw new AssertionError("Esteira + uma repetição em cada aparelho devia dar o Rato de Academia");
			}
			System.out.println("[EsteiraTeste] ok: Rato de Academia");
			context.setScreen(() -> null);

			// Rodada 2: de tênis.
			server.runOnServer(s -> jogador(s).setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.TENIS_DE_CORRIDA)));
			double comTenis = correrNaEsteira(context, server);
			System.out.println("[EsteiraTeste] queimou com tênis: " + comTenis);
			if (comTenis < semTenis * 1.3) {
				throw new AssertionError("Com o tênis devia queimar bem mais: " + comTenis + " contra " + semTenis);
			}

			// Print 13: correndo de tênis, câmera atrás do jogador (como apertar F5).
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.getInput().holdKey(o -> o.keyUp);
			context.getInput().holdKey(o -> o.keySprint);
			context.waitTicks(30);
			limparTela(context);
			context.takeScreenshot("13-correndo-na-esteira");
			context.getInput().releaseKey(o -> o.keyUp);
			context.getInput().releaseKey(o -> o.keySprint);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			// Print 14: a outra esteira vista de lado, com o tênis na mão.
			server.runOnServer(s -> jogador(s).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.TENIS_DE_CORRIDA)));
			server.runCommand("tp @a 5.5 -60 3.2");
			context.waitTicks(10);
			context.getInput().lookAt(new BlockPos(3, -60, 0));
			context.waitTicks(20);
			limparTela(context);
			context.takeScreenshot("14-esteira-e-tenis");
		}
	}

	private static boolean temConquista(MinecraftServer server, String nome) {
		var conquista = server.getAdvancements().get(com.fernando.pacoca.PacocaMod.id("lenda/" + nome));
		return conquista != null && jogador(server).getAdvancements().getOrStartProgress(conquista).isDone();
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/**
	 * Põe o jogador no meio da esteira olhando para o painel, peso 60, e corre por 5 s.
	 * Devolve quanto peso queimou. Também confere que ele continuou em cima da esteira.
	 */
	private static double correrNaEsteira(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			PesoDoJogador.set(jogador(s), 60);
			jogador(s).getFoodData().setFoodLevel(20); // com fome o jogador não consegue correr
		});
		server.runCommand("tp @a 0.5 -59.75 0.6 180 0"); // rotação 180 = olhando para o norte
		context.waitTicks(10);

		context.getInput().holdKey(o -> o.keyUp);     // W
		context.getInput().holdKey(o -> o.keySprint); // Ctrl
		context.waitTicks(TICKS_CORRENDO);
		context.getInput().releaseKey(o -> o.keyUp);
		context.getInput().releaseKey(o -> o.keySprint);

		String onde = server.computeOnServer(s -> jogador(s).position().toString());
		boolean naEsteira = server.computeOnServer(s -> jogador(s).blockPosition().equals(new BlockPos(0, -60, 0)));
		System.out.println("[EsteiraTeste] depois de correr o jogador está em " + onde);
		if (!naEsteira) {
			throw new AssertionError("O jogador saiu da esteira: " + onde);
		}
		context.waitTicks(5); // o resto que ficou acumulado é aplicado na próxima conta
		return 60 - server.computeOnServer(s -> PesoDoJogador.get(jogador(s)));
	}

	private static void limparTela(ClientGameTestContext context) {
		context.setScreen(() -> null);
		context.runOnClient(mc -> {
			mc.gui.hud.getChat().clearMessages(false);
			mc.gui.toastManager().clear();
		});
		context.waitTicks(3);
	}
}
