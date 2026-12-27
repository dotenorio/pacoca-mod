package com.fernando.pacoca;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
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

/** O caderno de receitas encontrado no baú da Doceria. Botão direito: abre o livro (as páginas vêm do CadernoDaVovo). */
public class ReceitaDaVovoItem extends Item {
	public ReceitaDaVovoItem(Item.Properties properties) {
		super(properties);
	}

	/** Chamado quando o jogador usa o item (botão direito) segurando-o. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		// Só o servidor sabe em que passo da história o jogador está: ele escreve as páginas no item e
		// openItemGui manda o cliente abrir a tela de livro do próprio jogo.
		if (player instanceof ServerPlayer leitor) {
			ItemStack caderno = leitor.getItemInHand(hand);
			caderno.set(DataComponents.WRITTEN_BOOK_CONTENT, CadernoDaVovo.para(leitor));
			leitor.containerMenu.broadcastChanges(); // manda as páginas novas antes; senão o cliente abriria o livro antigo
			leitor.openItemGui(caderno, hand);
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
		}
		return InteractionResult.SUCCESS; // SUCCESS = "usei o item" (faz a animação de mão)
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
			Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.tooltip")
				.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		tooltip.accept(Component.translatable("item.pacoca.receita_da_vovo.usar").withStyle(ChatFormatting.YELLOW));
	}
}
