package com.fernando.pacoca;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** O caderno de receitas encontrado no baú da Doceria. Botão direito: relê o capítulo da lenda em que o jogador está. */
public class ReceitaDaVovoItem extends Item {
	private static final int LINHAS = 4;

	/** As receitas fit que aparecem com o título Iniciante (chaves item.pacoca.receita_da_vovo.fit.<nome>). */
	private static final String[] RECEITAS_FIT_INICIANTE = {"pacoca_fit", "salada_de_frutas", "tapioca"};
	/** E as que aparecem com o título Ativo. */
	private static final String[] RECEITAS_FIT_ATIVO = {"acai", "frango_com_batata_doce", "vitamina"};

	public ReceitaDaVovoItem(Item.Properties properties) {
		super(properties);
	}

	/** Chamado quando o jogador usa o item (botão direito) segurando-o. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		// Só o servidor abre diálogos: ele manda um pacote para o cliente mostrar a janela.
		if (player instanceof ServerPlayer leitor) {
			// O caderno abre no capítulo em que a história está, para o jogador rever o que falta fazer.
			Capitulos.abrir(leitor, capituloAtual(leitor));
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
		}
		return InteractionResult.SUCCESS; // SUCCESS = "usei o item" (faz a animação de mão)
	}

	private static int capituloAtual(ServerPlayer player) {
		if (Conquistas.tem(player, "vida_nova")) {
			return 6; // a maldição acabou
		}
		if (Conquistas.tem(player, "mestre_pacoqueiro")) {
			return 5; // comeu a Dourada: falta a saúde e a prova
		}
		if (Conquistas.tem(player, "doceiro_voltou")) {
			return 4; // negociar até a Mestre
		}
		return Conquistas.tem(player, "cura_doce") ? 3 : 2;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
			Consumer<Component> tooltip, TooltipFlag flag) {
		// Um laço for igualzinho ao de TS/JS: busca as linhas ...tooltip.1 até ...tooltip.4 no arquivo de idioma.
		for (int i = 1; i <= LINHAS; i++) {
			tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.tooltip." + i)
					.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		}

		// Maldição do Açúcar: as receitas fit vão aparecendo no caderno conforme a saúde sobe.
		// O tooltip é montado no cliente, que sabe a saúde porque o servidor manda (SaudeDoJogador).
		// Minecraft.getInstance() não pode ser usado aqui (esta classe também roda no servidor), então
		// pegamos o jogador pelo PacocaMod, que só o cliente preenche.
		Player leitor = PacocaMod.jogadorDoCliente();
		if (leitor != null) {
			if (SaudeDoJogador.liberou(leitor, TituloDeSaude.INICIANTE)) {
				tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.fit.titulo").withStyle(ChatFormatting.GREEN));
				for (String receita : RECEITAS_FIT_INICIANTE) {
					tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.fit." + receita).withStyle(ChatFormatting.DARK_GREEN));
				}
				if (SaudeDoJogador.liberou(leitor, TituloDeSaude.ATIVO)) {
					for (String receita : RECEITAS_FIT_ATIVO) {
						tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.fit." + receita).withStyle(ChatFormatting.DARK_GREEN));
					}
				}
			} else if (Maldicao.estaAmaldicoado(leitor)) {
				tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.fit.trancado").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
			}
		}
		tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.usar").withStyle(ChatFormatting.YELLOW));
	}
}
