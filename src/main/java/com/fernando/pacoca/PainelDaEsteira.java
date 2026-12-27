package com.fernando.pacoca;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Ajudas para quem está em cima da Esteira:
 *
 *  - clicar no painel funciona. O jogo só testa a mira contra o bloco da casinha (1x1x1) por onde ela passa.
 *    O painel sobe até 1,5 bloco, ou seja, entra na casinha de CIMA, e lá o jogo só vê ar;
 *  - correr na esteira desligada, ou com fome demais para correr, explica o motivo.
 */
public final class PainelDaEsteira {
	/** Com 3 coxinhas (6 pontos) ou menos, o Minecraft não deixa ninguém correr. */
	private static final int FOME_QUE_NAO_CORRE = 6;

	private PainelDaEsteira() {
	}

	public static void initialize() {
		UseBlockCallback.EVENT.register(PainelDaEsteira::aoClicar);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % 20 == 0) {
					avisar(player);
				}
			}
		});
	}

	/**
	 * Com comida na mão e a esteira ligada, o botão direito é para comer, não para desligar. Vale também para quem
	 * está no chão: quem come anda devagar, e a lona o leva para trás no meio da mordida.
	 */
	public static boolean querComer(ItemStack stack, BlockState esteira) {
		return stack.has(DataComponents.FOOD) && esteira.getValue(EsteiraBlock.LIGADA);
	}

	private static InteractionResult aoClicar(Player player, Level level, InteractionHand mao, BlockHitResult hit) {
		if (mao != InteractionHand.MAIN_HAND || player.isSpectator() || player.isShiftKeyDown()
				|| level.getBlockState(hit.getBlockPos()).getBlock() instanceof EsteiraBlock) {
			return InteractionResult.PASS; // a mira já achou uma esteira: o jogo cuida
		}
		BlockPos esteira = painelNaFrente(level, player.getEyePosition(), hit.getLocation());
		if (esteira == null || querComer(player.getItemInHand(mao), level.getBlockState(esteira))) {
			return InteractionResult.PASS;
		}
		EsteiraBlock.ligarOuDesligar(level, esteira, player);
		return InteractionResult.SUCCESS;
	}

	/** Anda pela mira, casinha por casinha, e procura uma esteira logo abaixo com o painel no caminho. */
	private static BlockPos painelNaFrente(Level level, Vec3 olhos, Vec3 alvo) {
		// O primeiro "null" é o contexto, que não usamos. Devolver null numa casinha quer dizer "continue".
		return BlockGetter.traverseBlocks(olhos, alvo, level, (mundo, casinha) -> {
			BlockPos embaixo = casinha.below();
			BlockState estado = mundo.getBlockState(embaixo);
			boolean acertou = estado.getBlock() instanceof EsteiraBlock
					&& estado.getShape(mundo, embaixo).clip(olhos, alvo, embaixo) != null;
			return acertou ? embaixo.immutable() : null;
		}, mundo -> null);
	}

	private static void avisar(ServerPlayer player) {
		// getLastClientInput = as teclas que o jogador está apertando agora.
		if (!player.onGround() || !player.getLastClientInput().forward()
				|| !(player.level().getBlockState(player.getOnPos()).getBlock() instanceof EsteiraBlock)) {
			return;
		}
		if (!EsteiraBlock.estaNaEsteira(player)) {
			player.sendOverlayMessage(Component.translatable("pacoca.esteira.ligue"));
		} else if (player.getFoodData().getFoodLevel() <= FOME_QUE_NAO_CORRE && !player.isCreative()) {
			player.sendOverlayMessage(Component.translatable("pacoca.esteira.com_fome"));
		}
	}
}
