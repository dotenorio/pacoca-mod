package com.fernando.pacoca.test;

import com.fernando.pacoca.Maldicao;
import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PacocaMod;
import com.fernando.pacoca.PesoDoJogador;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Testa a regra pacoca:maldicao_do_acucar:
 *  - desligada: come de tudo, doce não engorda, nenhum efeito de peso;
 *  - ligada: pão é recusado, doce é aceito e engorda;
 *  - desligar de novo tira os efeitos do peso.
 */
public class MaldicaoTeste implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(Mundos::semMaldicao).create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("tp @a ~ ~ ~ 0 -10");
			// Com fome, senão o jogo nem deixa começar a comer pão (a paçoca dá para comer sempre).
			server.runOnServer(s -> jogador(s).getFoodData().setFoodLevel(10));
			context.waitTicks(5);

			// --- Sem a maldição ---
			verdade(server, "sem maldição o jogador não está amaldiçoado", s -> !Maldicao.estaAmaldicoado(jogador(s)));
			verdade(server, "sem maldição dá para comer pão", s -> tentaComer(jogador(s), Items.BREAD));
			comer(server, ModItems.PACOCA);
			verdade(server, "sem maldição a paçoca não engorda", s -> PesoDoJogador.get(jogador(s)) == PesoDoJogador.INICIAL);

			// --- Com a maldição ---
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");
			context.waitTicks(3);
			verdade(server, "a regra amaldiçoa o jogador", s -> Maldicao.estaAmaldicoado(jogador(s)));
			context.waitFor(mc -> Maldicao.estaAmaldicoado(mc.player), 20); // e o cliente fica sabendo
			verdade(server, "com maldição o pão é recusado", s -> !tentaComer(jogador(s), Items.BREAD));
			verdade(server, "com maldição a paçoca é aceita", s -> tentaComer(jogador(s), ModItems.PACOCA));
			comer(server, ModItems.PACOCA);
			verdade(server, "com maldição a paçoca engorda 3", s -> PesoDoJogador.get(jogador(s)) == PesoDoJogador.INICIAL + 3);

			// Print: pão na mão e a mensagem da recusa.
			server.runOnServer(s -> tentaComer(jogador(s), Items.BREAD));
			context.setScreen(() -> null);
			context.runOnClient(mc -> {
				mc.gui.hud.getChat().clearMessages(false);
				mc.gui.toastManager().clear();
			});
			context.waitTicks(10);
			context.takeScreenshot("12-so-doces");

			// --- Desligando: os efeitos do peso somem, mesmo muito acima do peso ---
			server.runOnServer(s -> PesoDoJogador.set(jogador(s), 90));
			context.waitTicks(3);
			// Olhamos o nosso modificador, e não o número da velocidade: a paçoca comida acima ainda
			// está dando o efeito Velocidade, que também mexe nesse número.
			verdade(server, "muito acima do peso fica lento", s -> temModificadorDePeso(s));
			server.runCommand("gamerule pacoca:maldicao_do_acucar false");
			context.waitTicks(3);
			verdade(server, "sem maldição o peso não mexe mais na velocidade", s -> !temModificadorDePeso(s));
		}
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** O EfeitosDoPeso usa o ID pacoca:peso em todos os seus modificadores. */
	private static boolean temModificadorDePeso(MinecraftServer server) {
		return jogador(server).getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(PacocaMod.id("peso"));
	}

	/**
	 * Põe o item na mão e aperta "usar", como o botão direito. Devolve se o jogador começou a comer.
	 * Depois para de comer, para o teste seguir.
	 */
	private static boolean tentaComer(ServerPlayer player, Item comida) {
		ItemStack stack = new ItemStack(comida);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		InteractionResult resultado = stack.use(player.level(), player, InteractionHand.MAIN_HAND);
		boolean comecou = resultado != InteractionResult.FAIL && player.isUsingItem();
		player.stopUsingItem();
		return comecou;
	}

	private static void comer(TestServerContext server, Item doce) {
		server.runOnServer(s -> {
			ServerPlayer player = jogador(s);
			new ItemStack(doce).finishUsingItem(player.level(), player);
		});
	}

	/** Predicate<MinecraftServer> é (server) => boolean no TS. */
	private static void verdade(TestServerContext server, String oQue, java.util.function.Predicate<MinecraftServer> teste) {
		if (!server.computeOnServer(teste::test)) {
			throw new AssertionError("Falhou: " + oQue);
		}
		System.out.println("[MaldicaoTeste] ok: " + oQue);
	}
}
