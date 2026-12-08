package com.fernando.pacoca.treino;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Aparelho que se segura na mão: Halteres e Kettlebell. Botão direito = uma repetição.
 * O "cooldown" do item (a sombra cinza que desce no ícone) mostra quando dá para fazer a próxima.
 */
public class AparelhoItem extends Item {
	private final Aparelho aparelho;

	public AparelhoItem(Item.Properties properties, Aparelho aparelho) {
		super(properties);
		this.aparelho = aparelho;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer && Treino.repeticao(serverPlayer, aparelho)) {
			player.getCooldowns().addCooldown(player.getItemInHand(hand), aparelho.ticksEntreReps());
		}
		return InteractionResult.SUCCESS;
	}
}
