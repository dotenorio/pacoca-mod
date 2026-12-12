package com.fernando.pacoca.client;

import java.util.Map;

import com.fernando.pacoca.ModItems;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/**
 * O texto que aparece ao passar o mouse nos acessórios do treino, explicando onde usar e o que fazem.
 * Cada dica tem duas linhas: "pacoca.dica.<item>.1" e ".2" nos arquivos de idioma.
 *
 * ItemTooltipCallback é um evento do cliente: o jogo chama a gente sempre que monta o tooltip de um item,
 * e a gente acrescenta linhas na lista (como um middleware que mexe na resposta antes de ela sair).
 */
public final class DicasDosAcessorios {
	private DicasDosAcessorios() {
	}

	private static final Map<Item, String> DICAS = Map.of(
			ModItems.STRAP, "strap",
			ModItems.GARRAFINHA, "garrafinha",
			ModItems.CINTO_DE_LEVANTAR, "cinto_de_levantar",
			ModItems.TENIS_DE_CORRIDA, "tenis_de_corrida",
			ModItems.RELOGIO_ESPORTIVO, "relogio_esportivo");

	public static void initialize() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, linhas) -> {
			String dica = DICAS.get(stack.getItem());
			if (dica != null) {
				linhas.add(1, Component.translatable("pacoca.dica." + dica + ".1").withStyle(ChatFormatting.GRAY));
				linhas.add(2, Component.translatable("pacoca.dica." + dica + ".2").withStyle(ChatFormatting.GRAY));
			}
		});
	}
}
