package com.fernando.pacoca.client;

import com.fernando.pacoca.ModItems;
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
import net.minecraft.world.item.Item;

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
	/** O haltere: saúde se ganha treinando. */
	private static final Item ICONE = ModItems.HALTERES;

	public static void initialize() {
		HudStatusBarHeightRegistry.addLeft(ID, player -> aparece(player) ? BarraDePeso.ALTURA_DA_LINHA : 0);
		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, ID, BarraDeSaude::desenhar);
	}

	/**
	 * Só aparece depois que a saúde sai do zero (ao curar a Dona Benedita, que explica para que ela serve).
	 * Antes disso seria uma barra vazia que ninguém sabe o que é.
	 */
	private static boolean aparece(Player player) {
		return BarraDePeso.aparece(player) && SaudeDoJogador.get(player) > 0;
	}

	private static void desenhar(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Player player = Minecraft.getInstance().player;
		if (player == null || !aparece(player)) {
			return;
		}
		double saude = SaudeDoJogador.get(player);
		// (int) corta as casas decimais: 19,9% aparece como 19%, para ninguém achar que já é Iniciante.
		BarraDePeso.desenharBarra(graphics, ID, false, ICONE, saude / SaudeDoJogador.MAXIMO, COR, (int) saude + "%", 20, 40, 60, 80);
	}
}
