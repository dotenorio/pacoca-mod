package com.fernando.pacoca.test;

import com.fernando.pacoca.PesoDoJogador;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/**
 * Testa os efeitos de cada faixa de peso: vida máxima, velocidade, e o vidro quebrando
 * quando alguém muito acima do peso cai em cima dele. Tira um print de duas faixas.
 */
public class EfeitosDoPesoTeste implements FabricClientGameTest {

	/** Velocidade base de andar do jogador, sem nada. */
	private static final double VELOCIDADE_BASE = 0.1;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule pacoca:maldicao_do_acucar true"); // os efeitos só valem com a maldição
			server.runCommand("tp @a 0.5 -60 0.5 0 -10");
			context.waitTicks(5);

			// Abaixo do peso: 20 de vida máxima vira 14 (7 corações).
			pesar(context, server, 10);
			conferir(server, "vida máxima abaixo do peso", 14, s -> jogador(s).getMaxHealth());
			print(context, "10-abaixo-do-peso");

			// Peso ideal: vida volta a 20 e anda 10% mais rápido.
			pesar(context, server, 50);
			conferir(server, "vida máxima no peso ideal", 20, s -> jogador(s).getMaxHealth());
			conferir(server, "velocidade no peso ideal", VELOCIDADE_BASE * 1.10, EfeitosDoPesoTeste::velocidade);

			// Acima do peso: 15% mais lento. Muito acima: 30% mais lento.
			pesar(context, server, 70);
			conferir(server, "velocidade acima do peso", VELOCIDADE_BASE * 0.85, EfeitosDoPesoTeste::velocidade);
			pesar(context, server, 90);
			conferir(server, "velocidade muito acima do peso", VELOCIDADE_BASE * 0.70, EfeitosDoPesoTeste::velocidade);
			print(context, "11-muito-acima-do-peso");

			// Muito acima do peso + queda de 5 blocos em cima de vidro = vidro quebrado.
			BlockPos vidro = new BlockPos(0, -61, 0); // o chão do mundo plano fica em y = -61
			server.runCommand("setblock 0 -61 0 minecraft:glass");
			server.runCommand("tp @a 0.5 -55 0.5");
			server.waitFor(s -> s.overworld().getBlockState(vidro).isAir(), 100);
			System.out.println("[EfeitosDoPesoTeste] o vidro quebrou com a queda");
		}
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static double velocidade(MinecraftServer server) {
		return jogador(server).getAttributeValue(Attributes.MOVEMENT_SPEED);
	}

	/** Muda o peso e espera um pouco: os efeitos são aplicados no tick seguinte. */
	private static void pesar(ClientGameTestContext context, TestServerContext server, double peso) {
		server.runOnServer(s -> PesoDoJogador.set(jogador(s), peso));
		context.waitTicks(3);
	}

	/**
	 * Confere um número calculado no servidor. ToDoubleFunction<MinecraftServer> é o mesmo que
	 * (server: MinecraftServer) => number no TS.
	 */
	private static void conferir(TestServerContext server, String oQue, double esperado,
			java.util.function.ToDoubleFunction<MinecraftServer> calcular) {
		double valor = server.computeOnServer(s -> calcular.applyAsDouble(s));
		if (Math.abs(valor - esperado) > 0.0001) {
			throw new AssertionError(oQue + ": esperava " + esperado + ", veio " + valor);
		}
		System.out.println("[EfeitosDoPesoTeste] " + oQue + " = " + valor);
	}

	private static void print(ClientGameTestContext context, String nome) {
		context.setScreen(() -> null);
		context.runOnClient(mc -> {
			mc.gui.hud.getChat().clearMessages(false);
			mc.gui.toastManager().clear();
		});
		context.waitTicks(5);
		context.takeScreenshot(nome);
	}
}
