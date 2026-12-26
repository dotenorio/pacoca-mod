package com.fernando.pacoca;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Dá as conquistas novas da Maldição do Açúcar (aba A Lenda da Paçoca) pelo código.
 *
 * As conquistas antigas usam gatilhos prontos do jogo (pegar um item, comer um item...). As novas dependem
 * de coisas que o jogo não sabe (peso, repetições, a prova), então o JSON delas usa o gatilho
 * "minecraft:impossible" (nunca acontece sozinho) e quem completa é este método.
 */
public final class Conquistas {
	private Conquistas() {
	}

	/** O jogador já tem a conquista lenda/<nome>? */
	public static boolean tem(ServerPlayer player, String nome) {
		AdvancementHolder conquista = player.level().getServer().getAdvancements().get(PacocaMod.id("lenda/" + nome));
		return conquista != null && player.getAdvancements().getOrStartProgress(conquista).isDone();
	}

	/** Dá a conquista data/pacoca/advancement/lenda/<nome>.json, se o jogador ainda não tem. */
	public static void dar(ServerPlayer player, String nome) {
		AdvancementHolder conquista = player.level().getServer().getAdvancements().get(PacocaMod.id("lenda/" + nome));
		if (conquista != null) {
			// "feito" é o nome do critério no JSON. award() não faz nada se já estiver completo.
			player.getAdvancements().award(conquista, "feito");
		}
	}
}
