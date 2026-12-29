package com.fernando.pacoca.test;

import com.fernando.pacoca.PacocaMod;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.resources.language.I18n;

/** As cartas da história abrem e têm texto nos dois idiomas (antes, só existiam em português). */
public class HistoriaTeste implements FabricClientGameTest {
	private static final String[] CAPITULOS = {"1", "2", "3", "4", "5", "5_amaldicoado", "6"};
	private static final String[] PARTES = {"titulo", "botao", "1", "2", "3"}; // o menor capítulo tem 3 parágrafos

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(Mundos::semMaldicao).create()) {
			TestServerContext server = world.getServer();
			context.waitTicks(20);
			String idioma = context.computeOnClient(mc -> mc.getLanguageManager().getSelected());
			try {
				for (String lingua : new String[] {"en_us", "pt_br"}) {
					CadernoTeste.trocarIdioma(context, lingua);
					for (String capitulo : CAPITULOS) {
						conferirTextos(context, lingua, capitulo);
						Ajudante.limparTela(context);
						server.runCommand("dialog show @a " + PacocaMod.id("lenda/capitulo_" + capitulo));
						context.waitFor(mc -> mc.gui.screen() instanceof DialogScreen, 60);
						context.waitTicks(5);
						context.takeScreenshot("32-historia-" + lingua + "-" + capitulo);
					}
					System.out.println("[HistoriaTeste] ok: " + CAPITULOS.length + " cartas em " + lingua);
				}
				context.setScreen(() -> null);
			} finally {
				CadernoTeste.trocarIdioma(context, idioma);
			}
		}
	}

	private static void conferirTextos(ClientGameTestContext context, String lingua, String capitulo) {
		for (String parte : PARTES) {
			String chave = "pacoca.lenda.capitulo_" + capitulo + "." + parte;
			String texto = context.computeOnClient(mc -> I18n.get(chave));
			// Sem tradução, o jogo mostra a própria chave; com um "%" sozinho, mostra "Format error".
			if (texto.equals(chave) || texto.startsWith("Format error")) {
				throw new AssertionError("Texto com problema em " + lingua + ": " + chave + " = " + texto);
			}
		}
	}
}
