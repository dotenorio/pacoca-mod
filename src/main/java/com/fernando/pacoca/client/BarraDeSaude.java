package com.fernando.pacoca.client;

import com.fernando.pacoca.PacocaMod;
import com.fernando.pacoca.SaudeDoJogador;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/**
 * A barra do Nível de Saúde, do lado esquerdo, em cima dos corações (e da armadura). Ficar do lado
 * oposto ao da barra de peso equilibra as duas pilhas, e o nome do item na mão não fica por cima delas.
 *
 *
 *   [████░░░░░░░░░░░░░░] 23%
 *
 * As marquinhas mostram onde começa cada título (20%, 40%, 60%, 80%).
 */
public final class BarraDeSaude {
	private BarraDeSaude() {
	}

	private static final Identifier ID = PacocaMod.id("barra_de_saude");
	private static final int COR = 0xFFE85B9A; // rosa

	public static void initialize() {
		HudStatusBarHeightRegistry.addLeft(ID, player -> BarraDePeso.aparece(player) ? BarraDePeso.ALTURA_DA_LINHA : 0);
		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, ID, BarraDeSaude::desenhar);
	}

	private static void desenhar(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Player player = Minecraft.getInstance().player;
		if (player == null || !BarraDePeso.aparece(player)) {
			return;
		}
		double saude = SaudeDoJogador.get(player);
		// (int) corta as casas decimais: 19,9% aparece como 19%, para ninguém achar que já é Iniciante.
		BarraDePeso.desenharBarra(graphics, ID, false, saude / SaudeDoJogador.MAXIMO, COR, (int) saude + "%", 20, 40, 60, 80);
	}
}
