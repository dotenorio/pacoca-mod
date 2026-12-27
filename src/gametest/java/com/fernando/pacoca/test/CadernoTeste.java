package com.fernando.pacoca.test;

import java.util.List;

import com.fernando.pacoca.CadernoDaVovo;
import com.fernando.pacoca.Maldicao;
import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.SaudeDoJogador;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Testa o Caderno da Vovó: o botão direito abre a tela de livro, as páginas crescem com a saúde, todas cabem
 * (nos dois idiomas) e o link reabre a história.
 */
public class CadernoTeste implements FabricClientGameTest {
	private static final String NOME = "CadernoTeste";
	/** A página de livro do Minecraft: 114 pixels de largura e 14 linhas. */
	private static final int LARGURA = 114;
	private static final int LINHAS = 14;

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");
			server.runOnServer(s -> Ajudante.jogador(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RECEITA_DA_VOVO)));
			context.waitTicks(40); // deixa a lenda e as mensagens do começo passarem

			String idioma = context.computeOnClient(mc -> mc.getLanguageManager().getSelected());
			try {
				for (String lingua : new String[] {"en_us", "pt_br"}) {
					trocarIdioma(context, lingua);
					int antes = 0;
					for (int saude : new int[] {0, 20, 40, 60, 80}) {
						server.runOnServer(s -> SaudeDoJogador.set(Ajudante.jogador(s), saude));
						context.waitTicks(3);
						List<Component> paginas = server.computeOnServer(s -> CadernoDaVovo.para(Ajudante.jogador(s)).getPages(false));
						conferirTamanho(context, paginas, lingua + " com saúde " + saude);
						if (paginas.size() < antes) {
							throw new AssertionError("O caderno encolheu com saúde " + saude);
						}
						antes = paginas.size();
					}
				}

				// Em português: abre com o botão direito e fotografa todas as páginas de quem acabou de curar a Benedita.
				server.runOnServer(s -> SaudeDoJogador.set(Ajudante.jogador(s), 20));
				Ajudante.limparTela(context);
				server.runOnServer(Ajudante::usarItem);
				context.waitFor(mc -> mc.gui.screen() instanceof BookViewScreen, 60);
				int quantas = server.computeOnServer(s -> Ajudante.jogador(s).getMainHandItem().get(DataComponents.WRITTEN_BOOK_CONTENT).pages().size());
				for (int i = 0; i < quantas; i++) {
					int pagina = i;
					context.runOnClient(mc -> ((BookViewScreen) mc.gui.screen()).setPage(pagina));
					context.waitTicks(3);
					context.takeScreenshot("31-caderno-pagina-" + (i + 1));
				}
				Ajudante.verdade(server, NOME, "o livro não muda o nome do item",
						s -> Ajudante.jogador(s).getMainHandItem().getCustomName() == null);

				// O link da página 2 reabre a história: clica em cada linha até achar.
				context.runOnClient(mc -> ((BookViewScreen) mc.gui.screen()).setPage(1));
				context.waitTicks(3);
				double escala = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
				int largura = context.computeOnClient(mc -> mc.getWindow().getGuiScaledWidth());
				boolean abriu = false;
				for (int y = 30; y < 170 && !abriu; y += 5) {
					context.getInput().setCursorPos((largura / 2.0 - 40) * escala, y * escala);
					context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
					context.waitTicks(1);
					abriu = context.computeOnClient(mc -> mc.gui.screen() instanceof DialogScreen);
				}
				if (!abriu) {
					throw new AssertionError("O link do caderno devia reabrir a história");
				}
				System.out.println("[CadernoTeste] ok: o link reabre a história");
				context.setScreen(() -> null);
			} finally {
				trocarIdioma(context, idioma);
			}

			// Sem a maldição: o caderno mostra as receitas fit e não fala da academia.
			server.runOnServer(s -> s.getGameRules().set(Maldicao.MALDICAO_DO_ACUCAR, false, s));
			context.waitTicks(5);
			Ajudante.verdade(server, NOME, "sem maldição são 8 páginas",
					s -> CadernoDaVovo.para(Ajudante.jogador(s)).pages().size() == 8);
		}
	}

	private static void trocarIdioma(ClientGameTestContext context, String lingua) {
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected(lingua);
			mc.options.languageCode = lingua;
			mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
		});
		context.waitTicks(2);
	}

	private static void conferirTamanho(ClientGameTestContext context, List<Component> paginas, String quando) {
		StringBuilder grandes = new StringBuilder();
		for (int i = 0; i < paginas.size(); i++) {
			Component pagina = paginas.get(i);
			int linhas = context.computeOnClient(mc -> mc.font.split(pagina, LARGURA).size());
			String texto = context.computeOnClient(mc -> pagina.getString());
			if (texto.contains("pacoca.caderno.")) {
				throw new AssertionError("Falta tradução na página " + (i + 1) + ", " + quando + ": " + texto);
			}
			if (linhas > LINHAS) {
				grandes.append("\nPágina ").append(i + 1).append(" com ").append(linhas).append(" linhas: ").append(texto.replace("\n", " / "));
			}
		}
		if (!grandes.isEmpty()) {
			throw new AssertionError("Não cabe, " + quando + ":" + grandes);
		}
		System.out.println("[CadernoTeste] ok: " + paginas.size() + " páginas cabem, " + quando);
	}
}
