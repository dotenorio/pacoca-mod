package com.fernando.pacoca.client;

import com.fernando.pacoca.FaixaDePeso;
import com.fernando.pacoca.Maldicao;
import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PacocaMod;
import com.fernando.pacoca.PesoDoJogador;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * Desenha a barra de peso no HUD, logo acima da barra de fome (lado direito da barra de itens).
 *
 *   [██████████░░░░░░░░]  50
 *
 * A cor muda conforme a faixa de peso do documento de design, e duas marquinhas mostram
 * onde começa e termina o peso ideal (40 a 60). O desenho da barra em si (desenharBarra) também
 * é usado pela BarraDeSaude.
 */
public final class BarraDePeso {
	private BarraDePeso() {
	}

	private static final Identifier ID = PacocaMod.id("barra_de_peso");

	/** Mesma largura da barra de fome: 10 coxinhas de 8 px, encostadas (81 px). */
	private static final int LARGURA_TOTAL = 81;
	/** Espaço que sobra à direita para o número (cabe "100%"). */
	private static final int LARGURA_BARRA = 47;
	/** O ícone à esquerda da barra: um item desenhado com metade do tamanho (8 px) e uma folga. */
	private static final int LARGURA_DO_ICONE = 11;
	/** A paçoca: é o doce que engorda. */
	private static final Item ICONE = ModItems.PACOCA;
	private static final int ALTURA_BARRA = 5;
	/** Cada linha de barras do HUD (corações, fome, ar...) ocupa 10 px de altura. */
	static final int ALTURA_DA_LINHA = 10;

	// Cores em hexadecimal no formato 0xAARRGGBB (AA = opacidade; FF = opaco). Igual a "#RRGGBB" no CSS, com alfa na frente.
	private static final int COR_FUNDO = 0xFF2B2B2B;
	private static final int COR_BORDA = 0xFF000000;
	private static final int COR_MARCA = 0xFFFFFFFF;
	private static final int COR_TEXTO = 0xFFFFFFFF;

	public static void initialize() {
		// Diz ao Fabric que existe mais uma linha na pilha do lado direito (fome, ar, ...).
		// Ele calcula a altura de cada uma, então nada fica por cima de nada: debaixo d'água
		// as bolhas de ar aparecem e a nossa barra sobe uma linha.
		HudStatusBarHeightRegistry.addRight(ID, player -> aparece(player) ? ALTURA_DA_LINHA : 0);

		// E registra o desenho, logo depois da barra de fome. "BarraDePeso::desenhar" passa o método como função.
		HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, ID, BarraDePeso::desenhar);
	}

	/**
	 * Só aparece com a Maldição do Açúcar, e quando os corações e a fome aparecem
	 * (não aparece no Criativo nem no Espectador).
	 */
	static boolean aparece(Player player) {
		Minecraft mc = Minecraft.getInstance();
		return mc.gameMode != null && mc.gameMode.canHurtPlayer() && player == mc.player && Maldicao.estaAmaldicoado(player);
	}

	private static void desenhar(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Player player = Minecraft.getInstance().player;
		if (player == null || !aparece(player)) {
			return;
		}
		double peso = PesoDoJogador.get(player);
		desenharBarra(graphics, ID, true, ICONE, peso / PesoDoJogador.MAXIMO, FaixaDePeso.de(peso).corDaBarra,
				String.valueOf(Math.round(peso)), 40, 60);
	}

	/**
	 * Desenha uma barra na linha "id" de uma das pilhas: a da direita (fome) ou a da esquerda (corações).
	 * "int... marcas" é um parâmetro que aceita quantos números você quiser, como (...marcas: number[]) no TS.
	 */
	static void desenharBarra(GuiGraphicsExtractor graphics, Identifier id, boolean naDireita, Item icone, double fracao, int cor, String texto, int... marcas) {
		// getHeight devolve a que altura (contando de baixo da tela) fica esta linha.
		int topo = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(id);
		// A barra de fome termina em "meio + 91"; a de corações começa em "meio - 91".
		int esquerda = naDireita ? graphics.guiWidth() / 2 + 91 - LARGURA_TOTAL : graphics.guiWidth() / 2 - 91;

		// O item tem 16x16. A "pose" é como o transform do CSS: translate + scale(0.5) deixa com 8x8.
		graphics.pose().pushMatrix();
		graphics.pose().translate(esquerda, topo);
		graphics.pose().scale(0.5f, 0.5f);
		graphics.item(icone.getDefaultInstance(), 0, 0);
		graphics.pose().popMatrix();

		int inicioDaLinha = esquerda;
		esquerda += LARGURA_DO_ICONE; // a barra começa depois do ícone
		int y = topo + 2; // centraliza os 5 px da barra na linha de 9 px

		// fill(x1, y1, x2, y2, cor) pinta um retângulo. x2/y2 NÃO entram (como slice(início, fim) no JS).
		graphics.fill(esquerda - 1, y - 1, esquerda + LARGURA_BARRA + 1, y + ALTURA_BARRA + 1, COR_BORDA);
		graphics.fill(esquerda, y, esquerda + LARGURA_BARRA, y + ALTURA_BARRA, COR_FUNDO);
		int cheio = (int) Math.round(LARGURA_BARRA * Math.clamp(fracao, 0, 1));
		graphics.fill(esquerda, y, esquerda + cheio, y + ALTURA_BARRA, cor);

		// Marquinhas: um pixel mais alto que a barra, em cima e embaixo.
		for (int marca : marcas) {
			int x = esquerda + LARGURA_BARRA * marca / 100;
			graphics.fill(x, y - 1, x + 1, y + ALTURA_BARRA + 1, COR_MARCA);
		}

		// O texto, encostado à direita. O "true" no fim desenha com sombra, como os números do HUD.
		Font font = Minecraft.getInstance().font;
		graphics.text(font, texto, inicioDaLinha + LARGURA_TOTAL - font.width(texto), topo + 1, COR_TEXTO, true);
	}
}
