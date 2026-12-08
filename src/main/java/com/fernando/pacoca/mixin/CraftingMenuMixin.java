package com.fernando.pacoca.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.fernando.pacoca.SaudeDoJogador;
import com.fernando.pacoca.TituloDeSaude;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Receitas que pedem saúde (passo 6). Toda vez que alguém mexe na grade de fabricação (a bancada ou
 * o 2x2 do inventário), o servidor chama slotChangedCraftingGrid(), que acha a receita e põe o
 * resultado na casinha da direita. Logo DEPOIS disso (TAIL = no fim do método), se o resultado
 * pede um título que o jogador ainda não tem, tiramos o resultado de lá e avisamos o motivo.
 */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {

	@Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
	private static void pacoca$precisaDeSaude(AbstractContainerMenu menu, ServerLevel level, Player player, CraftingContainer grade,
			ResultContainer resultado, RecipeHolder<CraftingRecipe> receitaAnterior, CallbackInfo ci) {
		ItemStack item = resultado.getItem(0);
		if (item.isEmpty() || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		TituloDeSaude precisa = SaudeDoJogador.tituloParaFabricar(player, item);
		if (precisa == null) {
			return;
		}
		// Mesmas três linhas que o jogo usa para pôr o resultado, só que com "nada" (ItemStack.EMPTY).
		resultado.setItem(0, ItemStack.EMPTY);
		menu.setRemoteSlot(0, ItemStack.EMPTY);
		serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, ItemStack.EMPTY));

		serverPlayer.sendOverlayMessage(Component.translatable("pacoca.saude.receita_bloqueada",
				item.getHoverName(),
				Component.translatable(precisa.chaveDoNome()).withStyle(ChatFormatting.GREEN),
				precisa.aPartirDe).withStyle(ChatFormatting.LIGHT_PURPLE));
	}
}
