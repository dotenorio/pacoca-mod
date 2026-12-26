package com.fernando.pacoca;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * As receitas da academia e as comidas fit só aparecem no livro de receitas quando dá para fabricar:
 * cada título de saúde mostra as suas (a tabela é a SaudeDoJogador.RECEITAS_BLOQUEADAS).
 * Assim ninguém vê a Caixa de Salto antes de saber que precisa treinar.
 *
 * Num mundo sem a maldição, a academia fica escondida (não faz nada lá) e as comidas fit aparecem
 * com o Caderno da Vovó, que é onde elas estão escritas.
 *
 * As outras receitas do mod são liberadas pelos arquivos em data/pacoca/advancement/recipes.
 */
public final class ReceitasPorTitulo {
	private ReceitasPorTitulo() {
	}

	public static void initialize() {
		// Uma vez por segundo já basta: é só comparar o livro do jogador com o que ele pode ver.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % 20 == 0) {
					sincronizar(player);
				}
			}
		});
	}

	/** Põe no livro o que o jogador já pode ver e tira o que ainda é segredo. */
	public static void sincronizar(ServerPlayer player) {
		List<ResourceKey<Recipe<?>>> mostrar = new ArrayList<>();
		List<RecipeHolder<?>> esconder = new ArrayList<>();
		// Map.Entry<Item, Titulo> é o par [chave, valor], como em Object.entries() no TS.
		for (Map.Entry<Item, TituloDeSaude> par : SaudeDoJogador.RECEITAS_BLOQUEADAS.entrySet()) {
			// A receita tem o mesmo id do item que ela faz (pacoca:esteira faz pacoca:esteira).
			ResourceKey<Recipe<?>> chave = ResourceKey.create(Registries.RECIPE, BuiltInRegistries.ITEM.getKey(par.getKey()));
			boolean noLivro = player.getRecipeBook().contains(chave);
			boolean pode = podeVer(player, par.getKey(), par.getValue());
			if (pode && !noLivro) {
				mostrar.add(chave);
			} else if (!pode && noLivro) {
				player.level().getServer().getRecipeManager().byKey(chave).ifPresent(esconder::add);
			}
		}
		if (!mostrar.isEmpty()) {
			player.awardRecipesByKey(mostrar);
		}
		if (!esconder.isEmpty()) {
			player.resetRecipes(esconder);
		}
	}

	private static boolean podeVer(ServerPlayer player, Item item, TituloDeSaude titulo) {
		if (Maldicao.estaAmaldicoado(player)) {
			return SaudeDoJogador.titulo(player).aPartirDe >= titulo.aPartirDe;
		}
		if (VidaNova.curado(player)) {
			return true; // já passou por tudo
		}
		return item.getDefaultInstance().is(ComidaFit.COMIDA_FIT) && Conquistas.tem(player, "caderno_da_vovo");
	}
}
