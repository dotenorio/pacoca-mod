package com.fernando.pacoca.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Tamanho da tela dos testes.
 *
 * Por padrão a janela fica normal, para dar para assistir o que está sendo testado.
 *
 * Para atualizar os prints de docs/prints:  .\gradlew runClientGameTest -Pprints
 * Aí o jogo passa a desenhar em 1280x720, para os prints saírem sempre do mesmo tamanho. Como a janela
 * continua do tamanho que estava, a imagem aparece esticada enquanto o teste roda.
 */
final class Janela {
	private Janela() {
	}

	static void ajustar(ClientGameTestContext context) {
		if (Boolean.getBoolean("pacoca.prints")) {
			context.getInput().resizeWindow(1280, 720);
		}
	}
}
