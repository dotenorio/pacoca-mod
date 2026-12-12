package com.fernando.pacoca;

import java.util.List;
import java.util.Optional;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * As receitas da academia (aparelhos e acessórios de treino) só aparecem no livro de receitas
 * de quem está com a Maldição do Açúcar. Sem a maldição, a academia não faz nada, então não
 * faz sentido encher o livro com ela. Montar na bancada à mão continua funcionando (decoração).
 *
 * As outras receitas do mod são liberadas pelos arquivos em data/pacoca/advancement/recipes.
 * Estas não têm arquivo lá: quem libera é a Maldicao, chamando liberar() quando o jogador fica amaldiçoado.
 */
public final class ReceitasDaAcademia {
	private ReceitasDaAcademia() {
	}

	private static final List<ResourceKey<Recipe<?>>> RECEITAS = List.of(
			"barra_fixa", "bicicleta", "caixa_de_salto", "cinto_de_levantar", "corda_naval", "esteira",
			"garrafinha", "halteres", "kettlebell", "luvas_de_treino", "pneu", "portico_da_prova",
			"rack", "relogio_esportivo", "remo", "supino", "tenis_de_corrida", "treno")
			.stream()
			.map(nome -> ResourceKey.create(Registries.RECIPE, PacocaMod.id(nome)))
			.toList();

	public static void initialize() {
		// Quem jogou uma versão anterior ganhou estas receitas só por pegar ferro. Na entrada, tiramos do livro
		// de quem nunca foi amaldiçoado. Se a regra estiver ligada, a Maldicao devolve tudo no tick seguinte.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			if (!jaFoiAmaldicoado(server, player)) {
				player.resetRecipes(RECEITAS.stream()
						.map(chave -> server.getRecipeManager().byKey(chave))
						.flatMap(Optional::stream) // Optional vira 0 ou 1 item (como filtrar os undefined no TS)
						.<RecipeHolder<?>>map(receita -> receita)
						.toList());
			}
		});
	}

	/** Coloca as receitas da academia no livro do jogador. Chamado quando ele fica amaldiçoado. */
	public static void liberar(ServerPlayer player) {
		player.awardRecipesByKey(RECEITAS);
	}

	/** Tem ou já teve a maldição: a regra está ligada, ele já a quebrou, ou ganhou a conquista "Amaldiçoado". */
	private static boolean jaFoiAmaldicoado(MinecraftServer server, ServerPlayer player) {
		boolean regraLigada = server.getGameRules().get(Maldicao.MALDICAO_DO_ACUCAR);
		if (regraLigada || Maldicao.estaAmaldicoado(player) || VidaNova.curado(player)) {
			return true;
		}
		AdvancementHolder amaldicoado = server.getAdvancements().get(PacocaMod.id("lenda/amaldicoado"));
		return amaldicoado != null && player.getAdvancements().getOrStartProgress(amaldicoado).isDone();
	}
}
