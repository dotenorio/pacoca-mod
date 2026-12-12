package com.fernando.pacoca.mixin;

import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.fernando.pacoca.OficioDeDoceiro;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;

/**
 * ALL_ACQUIRABLE_JOBS é a regra "que locais de trabalho um aldeão desempregado pode pegar".
 * O jogo usa essa mesma constante em dois lugares: para o desempregado procurar um emprego e para
 * ele não "esquecer" o emprego que achou no caminho. Trocando a constante, os dois passam a aceitar a panela.
 *
 * Em TS seria algo como: const original = ALL_ACQUIRABLE_JOBS; ALL_ACQUIRABLE_JOBS = p => original(p) || podeAprender(p).
 * O campo é "static final", então o @Mutable tira o final só para esta troca, feita no fim do bloco static da classe.
 */
@Mixin(VillagerProfession.class)
public abstract class VillagerProfessionMixin {
	@Shadow
	@Final
	@Mutable
	public static Predicate<Holder<PoiType>> ALL_ACQUIRABLE_JOBS;

	@Inject(method = "<clinit>", at = @At("TAIL"))
	private static void pacoca$panelaParaAprendizes(CallbackInfo ci) {
		Predicate<Holder<PoiType>> original = ALL_ACQUIRABLE_JOBS;
		// O lambda só roda depois, com o jogo já carregado; por isso pode chamar o OficioDeDoceiro sem problema.
		ALL_ACQUIRABLE_JOBS = poi -> original.test(poi) || OficioDeDoceiro.podeAprender(poi);
	}
}
