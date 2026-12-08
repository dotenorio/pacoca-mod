package com.fernando.pacoca.client;

import com.fernando.pacoca.PacocaMod;
import com.fernando.pacoca.PesoDoJogador;
import com.fernando.pacoca.SaudeDoJogador;
import com.fernando.pacoca.treino.RelogioEsportivo;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * A tela do Relógio Esportivo, no canto de cima à esquerda, para quem tem o relógio no inventário:
 *
 *   ┌──────────────────┐
 *   │ Atleta · 83%     │
 *   │ Peso 52          │
 *   │ ♥ 128 bpm        │
 *   └──────────────────┘
 */
public final class RelogioHud {
	private RelogioHud() {
	}

	private static final int MARGEM = 4;
	private static final int ALTURA_DA_LINHA = 10;
	private static final int COR_FUNDO = 0x90000000; // preto meio transparente (0x90 de opacidade)

	public static void initialize() {
		HudElementRegistry.addLast(PacocaMod.id("relogio_esportivo"), RelogioHud::desenhar);
	}

	private static void desenhar(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || !BarraDePeso.aparece(player) || !RelogioEsportivo.temRelogio(player)) {
			return;
		}
		int bpm = RelogioEsportivo.batimentos(player);
		// Component[] = um array de textos. "new Component[] {a, b, c}" é como [a, b, c] no TS.
		Component[] linhas = {
				Component.translatable("pacoca.relogio.saude",
						Component.translatable(SaudeDoJogador.titulo(player).chaveDoNome()), (int) SaudeDoJogador.get(player)),
				Component.translatable("pacoca.relogio.peso", Math.round(PesoDoJogador.get(player))),
				Component.translatable("pacoca.relogio.batimentos", bpm),
		};

		Font font = mc.font;
		int largura = 0;
		for (Component linha : linhas) {
			largura = Math.max(largura, font.width(linha));
		}
		graphics.fill(MARGEM - 2, MARGEM - 2, MARGEM + largura + 2, MARGEM + linhas.length * ALTURA_DA_LINHA, COR_FUNDO);
		for (int i = 0; i < linhas.length; i++) {
			// O coração pisca mais rápido quanto mais alto o batimento: vermelho forte ou mais claro.
			int cor = i == 2 && (mc.gui.hud.getGuiTicks() * bpm / 600) % 2 == 0 ? 0xFFFF5555 : 0xFFFFFFFF;
			graphics.text(font, linhas[i], MARGEM, MARGEM + i * ALTURA_DA_LINHA, cor, true);
		}
	}
}
