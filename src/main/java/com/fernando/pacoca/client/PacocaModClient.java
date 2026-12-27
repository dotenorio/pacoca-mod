package com.fernando.pacoca.client;

import net.fabricmc.api.ClientModInitializer;

/**
 * Ponto de entrada do lado do CLIENTE (a tela do jogador).
 *
 * O PacocaMod roda nos dois lados; esta classe só roda no jogo com janela, nunca num servidor dedicado.
 * Tudo que desenha na tela (HUD, telas, modelos) começa aqui, porque um servidor nem tem as classes
 * de desenho e travaria ao tentar carregá-las.
 */
public class PacocaModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BarraDePeso.initialize();
		BarraDeSaude.initialize();
		RelogioHud.initialize();
		DicasDosAcessorios.initialize();
	}
}
