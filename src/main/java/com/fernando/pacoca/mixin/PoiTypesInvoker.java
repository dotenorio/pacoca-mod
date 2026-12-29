package com.fernando.pacoca.mixin;

import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Abre a porta para um método privado do jogo: o que cadastra um local de trabalho e liga os blocos a ele.
 * Até o 26.3 o Fabric fazia isso por nós (PoiHelper); no 26.4 essa ajuda saiu.
 */
@Mixin(PoiTypes.class)
public interface PoiTypesInvoker {
	@Invoker("register")
	static Holder<PoiType> pacoca$register(ResourceKey<PoiType> chave, Set<BlockState> blocos, int vagas, int distancia) {
		throw new AssertionError(); // o Mixin troca este corpo pela chamada de verdade
	}
}
