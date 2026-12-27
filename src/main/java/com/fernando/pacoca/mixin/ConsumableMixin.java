package com.fernando.pacoca.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.fernando.pacoca.ComidaFit;
import com.fernando.pacoca.Maldicao;
import com.fernando.pacoca.PesoDoJogador;
import com.fernando.pacoca.SaudeDoJogador;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;

/**
 * Toda comida e bebida do jogo tem um componente Consumable. Ele tem dois momentos que nos interessam:
 *  - startConsuming(): o jogador apertou o botão direito e vai começar a comer;
 *  - onConsume(): a mordida terminou.
 * Mexendo só aqui, pegamos TODAS as comidas (as nossas e as do Minecraft) sem uma classe para cada item.
 */
@Mixin(Consumable.class)
public abstract class ConsumableMixin {

	/**
	 * A maldição: se não for doce, nem começa a comer. setReturnValue() faz o método original devolver
	 * este valor e parar ali mesmo, como um "return" antecipado injetado no começo da função.
	 * Roda no cliente e no servidor, então a animação de comer nem aparece.
	 */
	@Inject(method = "startConsuming", at = @At("HEAD"), cancellable = true)
	private void pacoca$soDoces(LivingEntity entity, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (entity instanceof Player player && !Maldicao.podeComer(player, stack)) {
			Maldicao.recusouComida(player, stack);
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}

	/**
	 * Abaixo do peso, qualquer doce entra mesmo de barriga cheia. A paçoca sempre foi assim (alwaysEdible);
	 * isto vale para os que não são, como o biscoito e a torta de abóbora.
	 */
	@Inject(method = "canConsume", at = @At("HEAD"), cancellable = true)
	private void pacoca$magroPodeComerDoce(LivingEntity entity, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof Player player && SaudeDoJogador.fracoDemais(player) && PesoDoJogador.engorda(stack)) {
			cir.setReturnValue(true);
		}
	}

	// HEAD = logo no começo do método, quando a pilha ainda tem o item que está sendo comido.
	// O método original devolve um ItemStack, por isso o "callback" é CallbackInfoReturnable<ItemStack>.
	@Inject(method = "onConsume", at = @At("HEAD"))
	private void pacoca$contarPeso(Level level, LivingEntity entity, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
		if (!level.isClientSide() && entity instanceof ServerPlayer player) {
			PesoDoJogador.comeu(player, stack);
			ComidaFit.comeu(player, stack);
		}
	}
}
