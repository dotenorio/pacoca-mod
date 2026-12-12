package com.fernando.pacoca.client;

import com.fernando.pacoca.PacocaMod;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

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
		PacocaMod.definirJogadorDoCliente(() -> Minecraft.getInstance().player);
		BarraDePeso.initialize();
		BarraDeSaude.initialize();
		RelogioHud.initialize();
		DicasDosAcessorios.initialize();
	}
}
