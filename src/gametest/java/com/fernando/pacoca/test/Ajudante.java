package com.fernando.pacoca.test;

import java.util.function.Predicate;

import com.fernando.pacoca.PacocaMod;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Funções que os testes dos passos 7 a 9 usam (como um "utils.ts" dos testes). */
final class Ajudante {
	private Ajudante() {
	}

	static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/**
	 * Botão direito no bloco, com a mão principal, pelo mesmo caminho que o jogo usa quando o pacote
	 * de clique chega do cliente (gameMode.useItemOn). Assim o teste passa pelo AparelhoBlock de verdade.
	 */
	static void usarBloco(MinecraftServer server, BlockPos pos) {
		ServerPlayer player = jogador(server);
		BlockHitResult mira = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, mira);
	}

	/** Botão direito "no ar" com o item da mão (halteres, kettlebell). */
	static void usarItem(MinecraftServer server) {
		ServerPlayer player = jogador(server);
		player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
	}

	static boolean temConquista(MinecraftServer server, String nome) {
		AdvancementHolder conquista = server.getAdvancements().get(PacocaMod.id("lenda/" + nome));
		return conquista != null && jogador(server).getAdvancements().getOrStartProgress(conquista).isDone();
	}

	/** Confere algo no servidor; se for falso, o teste falha com a frase. */
	static void verdade(TestServerContext server, String teste, String oQue, Predicate<MinecraftServer> condicao) {
		if (!server.computeOnServer(condicao::test)) {
			throw new AssertionError("Falhou: " + oQue);
		}
		System.out.println("[" + teste + "] ok: " + oQue);
	}

	/** Fecha telas e limpa chat e avisos antes de um print. */
	static void limparTela(ClientGameTestContext context) {
		context.setScreen(() -> null);
		context.runOnClient(mc -> {
			mc.gui.hud.getChat().clearMessages(false);
			mc.gui.toastManager().clear();
		});
		context.waitTicks(3);
	}
}
