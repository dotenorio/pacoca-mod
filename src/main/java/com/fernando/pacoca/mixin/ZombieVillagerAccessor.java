package com.fernando.pacoca.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.monster.zombie.ZombieVillager;

/** Dá acesso a um campo private do jogo: quantos ticks faltam para o aldeão zumbi ser curado. */
@Mixin(ZombieVillager.class)
public interface ZombieVillagerAccessor {
	@Accessor("villagerConversionTime")
	int pacoca$ticksParaCurar();
}
