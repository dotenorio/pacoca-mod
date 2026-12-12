package com.fernando.pacoca.test;

import com.fernando.pacoca.Maldicao;

import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Ajustes da tela "Criar mundo" usados pelos testes.
 *
 * A Maldição do Açúcar vem ligada por padrão. Os testes que precisam do jogo sem ela criam o mundo já
 * com a regra desligada: se desligassem depois, o jogador já teria entrado amaldiçoado (e ganhado as
 * receitas da academia, por exemplo).
 *
 * Uso: context.worldBuilder().adjustSettings(Mundos::semMaldicao).create()
 */
final class Mundos {
	private Mundos() {
	}

	static void semMaldicao(WorldCreationUiState tela) {
		GameRules regras = tela.getGameRules();
		regras.set(Maldicao.MALDICAO_DO_ACUCAR, false, null); // null = ainda não há servidor para avisar
		tela.setGameRules(regras);
	}
}
