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
			painelEComida(context, server);
			server.runCommand("setblock 3 -60 0 pacoca:esteira[facing=north,ligada=true]");

			// Barriga cheia e sem saturação (a reserva escondida), para medir a fome que o treino dá.
			server.runOnServer(s -> {
				jogador(s).getFoodData().setFoodLevel(20);
				jogador(s).getFoodData().setSaturation(0);
			});
			// Rodada 1: descalço.
			double semTenis = correrNaEsteira(context, server, 60);
			System.out.println("[EsteiraTeste] queimou sem tênis: " + semTenis);
			if (semTenis < 0.5) {
				throw new AssertionError("Correr 5 s na esteira devia queimar pelo menos 0,5 de peso, queimou " + semTenis);
			}

			// Pesado, o jogador corre mais devagar (15% ou 30%), e a lona tem que acompanhar: ele fica em cima e
			// queima o mesmo. 95 = muito acima do peso; 75 = o peso em que todo mundo começa; 50 = ideal, mais rápido.
			for (int peso : new int[] {95, 75, 50}) {
				double queimou = correrNaEsteira(context, server, peso);
				System.out.println("[EsteiraTeste] queimou com peso " + peso + ": " + queimou);
				// 0,0105 por tick, correndo o tempo todo: 1,05. Quem cai e sobe de volta queima bem menos.
				if (queimou < 0.9 || queimou > 1.2) {
					throw new AssertionError("Com peso " + peso + " devia queimar uns 1,05, queimou " + queimou);
				}
			}
			// Quatro rodadas queimaram uns 4 de peso: umas duas coxinhas (4 pontos) a menos.
			int fome = server.computeOnServer(s -> jogador(s).getFoodData().getFoodLevel());
			System.out.println("[EsteiraTeste] fome depois de 4 rodadas: " + fome);
			if (fome > 17 || fome < 13) {
				throw new AssertionError("Quatro rodadas na esteira deviam deixar a fome perto de 16, ficou " + fome);
			}
			// Mas parado, mesmo pesado, a lona leva embora.
			server.runOnServer(s -> PesoDoJogador.set(jogador(s), 95));
			server.runCommand("tp @a 0.5 -59.75 0.6 180 0");
			context.waitTicks(40);
			if (server.computeOnServer(s -> jogador(s).blockPosition().equals(new BlockPos(0, -60, 0)))) {
				throw new AssertionError("Parado na esteira ligada, o jogador devia ser levado para trás");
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
			double comTenis = correrNaEsteira(context, server, 60);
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

	/** Encostado no painel, olhando para ele: clicar liga e desliga. Com doce na mão, a esteira ligada deixa comer. */
	private static void painelEComida(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("setblock 0 -60 0 pacoca:esteira[facing=north]");
		server.runCommand("tp @a 0.5 -59.75 0.49 180 50");
		context.waitTicks(5);
		context.setScreen(() -> null); // a carta do capítulo 1 pode ter aberto por cima
		context.getInput().pressKey(o -> o.keyUse);
		context.waitTicks(3);
		if (!ligada(server)) {
			throw new AssertionError("Clicar no painel, de cima da esteira, devia ligar");
		}
		server.runCommand("setblock 0 -60 0 pacoca:esteira[facing=north,ligada=true]");
		server.runOnServer(s -> jogador(s).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PACOCA)));
		server.runCommand("tp @a 0.5 -59.75 0.49 180 50");
		context.waitTicks(2);
		context.setScreen(() -> null);
		context.getInput().holdKey(o -> o.keyUse);
		boolean comendo = false;
		for (int i = 0; i < 30 && !comendo; i++) { // até 1,5 s: o jogo espera um pouco entre um clique e outro
			context.waitTicks(1);
			comendo = server.computeOnServer(s -> jogador(s).isUsingItem());
		}
		if (!comendo) {
			System.out.println("[EsteiraTeste] mão: " + server.computeOnServer(s -> jogador(s).getMainHandItem() + " em " + jogador(s).position())
					+ " mira: " + context.computeOnClient(mc -> mc.hitResult.getType() + " tela: " + mc.gui.screen() + " mão: " + mc.player.getMainHandItem()));
		}
		context.getInput().releaseKey(o -> o.keyUse);
		context.waitTicks(3);
		if (!comendo || !ligada(server)) {
			throw new AssertionError("Com doce na mão devia comer sem desligar. Comendo: " + comendo + ", ligada: " + ligada(server));
		}
		server.runOnServer(s -> jogador(s).setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY));
		// Pular as mordidas que sobraram e subir de novo: o resto do teste começa com a esteira ligada e livre.
		context.waitTicks(20);
		System.out.println("[EsteiraTeste] ok: clicar no painel e comer em cima da esteira");
	}

	private static boolean ligada(TestServerContext server) {
		return server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(0, -60, 0)).getValue(com.fernando.pacoca.EsteiraBlock.LIGADA));
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/**
	 * Põe o jogador no meio da esteira olhando para o painel, com este peso, e corre por 5 s.
	 * Devolve quanto peso queimou. Também confere que ele continuou em cima da esteira.
	 */
	private static double correrNaEsteira(ClientGameTestContext context, TestServerContext server, int peso) {
		server.runOnServer(s -> {
			PesoDoJogador.set(jogador(s), peso);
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
		return peso - server.computeOnServer(s -> PesoDoJogador.get(jogador(s)));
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
