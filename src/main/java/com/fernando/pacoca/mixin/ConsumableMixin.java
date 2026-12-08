package com.fernando.pacoca.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.fernando.pacoca.PesoDoJogador;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;

/**
 * Avisa o PesoDoJogador sempre que alguém termina de comer ou beber.
 *
 * Toda comida e bebida do jogo tem um componente Consumable, e o jogo chama Consumable.onConsume()
 * no fim da mordida. Então um único ponto de entrada pega TODOS os doces, os nossos e os do Minecraft,
 * sem precisar de uma classe própria para cada item (como fizemos com a PacocaPicanteItem).
 */
@Mixin(Consumable.class)
public abstract class ConsumableMixin {

	// HEAD = logo no começo do método, quando a pilha ainda tem o item que está sendo comido.
	// O método original devolve um ItemStack, por isso o "callback" é CallbackInfoReturnable<ItemStack>.
	@Inject(method = "onConsume", at = @At("HEAD"))
	private void pacoca$contarPeso(Level level, LivingEntity entity, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
		if (!level.isClientSide() && entity instanceof ServerPlayer player) {
			PesoDoJogador.comeu(player, stack);
		}
	}
}
