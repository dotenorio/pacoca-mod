package com.fernando.pacoca;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * As páginas do Caderno de Receitas da Vovó. Ele é um livro de verdade: usa a tela de livro do Minecraft.
 *
 * As páginas são montadas de novo toda vez que o jogador abre o caderno, porque dependem dele: em que passo da
 * história está e quais receitas a saúde dele já liberou. Cabem 14 linhas por página (o CadernoTeste confere).
 */
public final class CadernoDaVovo {
	private CadernoDaVovo() {
	}

	private static final int RECEITAS_POR_PAGINA = 2;

	private static final List<Item> DOCES = List.of(ModItems.PACOCA, ModItems.PE_DE_MOLEQUE, ModItems.BRIGADEIRO,
			ModItems.PACOCA_PICANTE, ModItems.PACOCA_DOURADA);
	private static final List<Item> COMIDAS_FIT = List.of(ModItems.PACOCA_FIT, ModItems.SALADA_DE_FRUTAS, ModItems.TAPIOCA,
			ModItems.ACAI, ModItems.FRANGO_COM_BATATA_DOCE, ModItems.VITAMINA);
	/** Na ordem em que a saúde libera. */
	private static final List<Item> APARELHOS = List.of(
			ModBlocks.ESTEIRA.asItem(), ModItems.TENIS_DE_CORRIDA,
			ModBlocks.SUPINO.asItem(), ModBlocks.BARRA_FIXA.asItem(), ModBlocks.BICICLETA.asItem(), ModBlocks.REMO.asItem(),
			ModBlocks.RACK.asItem(), ModItems.HALTERES, ModItems.GARRAFINHA,
			ModBlocks.CAIXA_DE_SALTO.asItem(), ModBlocks.CORDA_NAVAL.asItem(), ModBlocks.PNEU.asItem(), ModBlocks.TRENO.asItem(),
			ModItems.KETTLEBELL, ModItems.STRAP, ModItems.CINTO_DE_LEVANTAR,
			ModBlocks.PORTICO_DA_PROVA.asItem(), ModItems.RELOGIO_ESPORTIVO);

	/** O conteúdo do livro para este jogador, agora. O título vazio faz o item manter o nome dele. */
	public static WrittenBookContent para(ServerPlayer player) {
		List<Filterable<Component>> paginas = new ArrayList<>();
		for (Component pagina : paginas(player)) {
			paginas.add(Filterable.passThrough(pagina));
		}
		return new WrittenBookContent(Filterable.passThrough(""), "", 0, paginas, true);
	}

	private static List<Component> paginas(ServerPlayer player) {
		List<Component> paginas = new ArrayList<>();
		paginas.add(titulo("capa").append(texto("pacoca.caderno.capa.texto").withStyle(ChatFormatting.ITALIC)));
		paginas.add(agora(player));
		receitas("doces", DOCES, player, paginas);
		receitas("fit", COMIDAS_FIT, player, paginas);
		// Num mundo sem a maldição a academia não faz nada, então o caderno não fala dela.
		if (Maldicao.estaAmaldicoado(player) || VidaNova.curado(player)) {
			receitas("aparelhos", APARELHOS, player, paginas);
		}
		return paginas;
	}

	/** "O que fazer agora": o próximo passo e um link que reabre o capítulo da história. */
	private static Component agora(ServerPlayer player) {
		int capitulo = Capitulos.atual(player);
		// Comer a Dourada só é o fim da história para quem não tem a maldição.
		String passo = capitulo == 5 && !Maldicao.estaAmaldicoado(player) ? "6" : String.valueOf(capitulo);
		if (capitulo == 2 && TempoDaCura.curandoPerto(player)) {
			passo = "curando"; // a poção e a maçã já foram: agora é esperar
		}
		MutableComponent pagina = titulo("agora").append(texto("pacoca.caderno.agora." + passo));
		Capitulos.achar(player, capitulo).ifPresent(dialogo -> pagina.append("\n\n").append(
				texto("pacoca.caderno.reler").withStyle(estilo -> estilo
						.withColor(ChatFormatting.DARK_PURPLE).withUnderlined(true)
						.withClickEvent(new ClickEvent.ShowDialog(dialogo)))));
		return pagina;
	}

	/**
	 * As páginas de uma parte do caderno. Só entram as receitas que a saúde do jogador já liberou (a mesma tabela
	 * que manda no livro de receitas); se faltar alguma, a última página aparece grudada.
	 */
	private static void receitas(String titulo, List<Item> itens, ServerPlayer player, List<Component> paginas) {
		// filter/toList: igual ao itens.filter(...) do TS.
		List<Item> liberados = itens.stream().filter(item -> SaudeDoJogador.liberou(player,
				SaudeDoJogador.RECEITAS_BLOQUEADAS.getOrDefault(item, TituloDeSaude.FORMIGUINHA))).toList();
		MutableComponent pagina = null;
		for (int i = 0; i < liberados.size(); i++) {
			if (i % RECEITAS_POR_PAGINA == 0) {
				pagina = titulo(titulo);
				paginas.add(pagina);
			} else {
				pagina.append("\n\n");
			}
			Item item = liberados.get(i);
			String nome = item.builtInRegistryHolder().key().identifier().getPath(); // "esteira"
			pagina.append(Component.translatable(item.getDescriptionId()).withStyle(ChatFormatting.BOLD))
					.append("\n").append(texto("pacoca.caderno.receita." + nome));
			if (item == ModItems.PACOCA_DOURADA) {
				pagina.append("\n\n").append(texto("pacoca.caderno.rasgada").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
			}
		}
		if (liberados.size() < itens.size()) {
			paginas.add(grudada(titulo, player));
		}
	}

	/** As páginas que a saúde ainda não abriu. Diz o que ir juntando para as próximas. */
	private static Component grudada(String titulo, ServerPlayer player) {
		MutableComponent pagina = titulo(titulo)
				.append(texto("pacoca.caderno.grudada").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		if (titulo.equals("aparelhos") && SaudeDoJogador.liberou(player, TituloDeSaude.INICIANTE)) {
			pagina.append("\n\n").append(texto("pacoca.caderno.juntar." + SaudeDoJogador.titulo(player).id));
		}
		return pagina;
	}

	private static MutableComponent titulo(String nome) {
		// Component.empty() por fora: assim a cor do título não passa para o resto da página.
		return Component.empty()
				.append(texto("pacoca.caderno." + nome).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD))
				.append("\n\n");
	}

	private static MutableComponent texto(String chave) {
		return Component.translatable(chave);
	}
}
