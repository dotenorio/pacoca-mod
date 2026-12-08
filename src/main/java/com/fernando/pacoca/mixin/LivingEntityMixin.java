package com.fernando.pacoca.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.fernando.pacoca.EfeitosDoPeso;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * O jogo chama causeFallDamage() quando uma criatura termina uma queda e toca o chão,
 * com a altura da queda em blocos. Aproveitamos esse momento para o "quebra vidro ao cair"
 * de quem está muito acima do peso.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	@Inject(method = "causeFallDamage", at = @At("HEAD"))
	private void pacoca$quebrarBlocoFragil(double alturaDaQueda, float multiplicador, DamageSource fonte,
			CallbackInfoReturnable<Boolean> cir) {
		// (Object) this: o Java acha que "this" é um LivingEntityMixin, mas na hora de rodar ele é a criatura de verdade.
		if ((Object) this instanceof ServerPlayer player) {
			EfeitosDoPeso.caiu(player, alturaDaQueda);
		}
	}
}
