package com.fernando.pacoca;

import net.minecraft.server.level.ServerLevel;

/**
 * (Fica fora da pasta mixin de propósito: o Mixin não deixa o resto do código carregar classes de lá.)
 *
 * Uma "interface de pato" (duck interface): o VillagerMixin faz o Villager implementar esta interface,
 * então, em qualquer lugar do mod, dá para escrever ((DoceriaFit) aldeao).pacoca$abrirDoceriaFit(level).
 * É como acrescentar um método numa classe de uma biblioteca e avisar o TypeScript com um "declare module".
 */
public interface DoceriaFit {
	/** Acrescenta as trocas da Doceria Fit (data/pacoca/trade_set/doceiro/fit.json) a este Doceiro. */
	void pacoca$abrirDoceriaFit(ServerLevel level);
}
