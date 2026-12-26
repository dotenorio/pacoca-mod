package com.fernando.pacoca.treino;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * Aparelho que se segura na mão: Halteres e Kettlebell.
 *
 * Segure o botão direito: o braço sobe (como ao usar uma luneta ou um tridente) e, quando chega lá em cima,
 * conta uma repetição. Continuando a segurar, ele desce e sobe de novo, e assim por diante. É o mesmo
 * mecanismo de comer: "começa a usar" e, depois de alguns ticks, "terminou de usar".
 */
public class AparelhoItem extends Item {
	private final Aparelho aparelho;

	public AparelhoItem(Item.Properties properties, Aparelho aparelho) {
		super(properties);
		this.aparelho = aparelho;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	/** Halteres: o braço sobe até o rosto (rosca). Kettlebell: o braço vai lá em cima (swing). */
	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return aparelho == Aparelhos.KETTLEBELL ? ItemUseAnimation.TRIDENT : ItemUseAnimation.SPYGLASS;
	}

	/** Quantos ticks leva uma subida: o mesmo tempo mínimo entre repetições do aparelho. */
	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return aparelho.ticksEntreReps();
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (entity instanceof ServerPlayer player) {
			Treino.repeticao(player, aparelho);
		}
		return stack;
	}

	/** Soltou o botão antes de completar a subida: explica que é para segurar. */
	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int ticksQueFaltavam) {
		if (entity instanceof ServerPlayer player && Treino.repeticoes(player, aparelho) == 0) {
			player.sendSystemMessage(Component.translatable("pacoca.treino.segure"));
		}
		return false;
	}
}
