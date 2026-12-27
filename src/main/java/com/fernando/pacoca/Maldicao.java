package com.fernando.pacoca;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/**
 * A Maldição do Açúcar (passo 4): um modo opcional, ligado pela regra de jogo
 * /gamerule pacoca:maldicao_do_acucar (ligada por padrão; dá para desligar em "Mais opções" ao criar o mundo).
 *
 * Com a maldição:
 *  - o jogador só consegue comer doces (itens da tag pacoca:doces);
 *  - o peso, a barra de peso e os efeitos das faixas passam a valer.
 * O Mapa da Doceria não depende dela: todo jogador novo ganha um (ver MapaDaDoceria).
 * Sem ela, o mod continua como antes: paçocas, Doceria e Dona Benedita.
 */
public final class Maldicao {
	private Maldicao() {
	}

	/**
	 * A regra de jogo. LIGADA por padrão (a Maldição é o modo principal do mod); quem quiser só as
	 * paçocas desliga em "Mais opções" ao criar o mundo. Fica na categoria "Jogador" da tela de regras.
	 * O nome aparece traduzido pela chave gamerule.pacoca.maldicao_do_acucar.
	 */
	public static final GameRule<Boolean> MALDICAO_DO_ACUCAR = GameRuleBuilder.forBoolean(true)
			.category(GameRuleCategory.PLAYER)
			.buildAndRegister(PacocaMod.id("maldicao_do_acucar"));

	/** Os doces que a maldição deixa comer: data/pacoca/tags/item/doces.json. */
	public static final TagKey<Item> DOCES = TagKey.create(Registries.ITEM, PacocaMod.id("doces"));

	/**
	 * Se ESTE jogador está amaldiçoado. O cliente não enxerga as regras de jogo do servidor, então
	 * o servidor copia o valor para cada jogador neste attachment, que vai junto para o cliente
	 * (a barra de peso e o bloqueio da comida precisam saber disso lá).
	 *
	 * Ser por jogador também deixa a porta aberta para a "Paçoca Amaldiçoada" do design,
	 * que amaldiçoaria só quem comer, mesmo com a regra desligada.
	 */
	private static final AttachmentType<Boolean> AMALDICOADO = AttachmentRegistry.create(PacocaMod.id("amaldicoado"), builder -> builder
			.initializer(() -> false)
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));

	/** Marca salva no mundo: já ligamos o "manter inventário" nele. */
	private static final AttachmentType<Boolean> LIGOU_MANTER_INVENTARIO = AttachmentRegistry.create(
			PacocaMod.id("ligou_manter_inventario"), builder -> builder.persistent(Codec.BOOL));

	/**
	 * Com a maldição, morrer não derruba os itens: juntar material pesado e lento já é difícil. Só na primeira vez
	 * que o mundo abre: quem preferir perder tudo usa /gamerule keep_inventory false, e a escolha fica.
	 */
	private static void ligarManterInventario(MinecraftServer server) {
		ServerLevel mundo = server.overworld();
		if (server.getGameRules().get(MALDICAO_DO_ACUCAR) && !mundo.getAttachedOrElse(LIGOU_MANTER_INVENTARIO, false)) {
			server.getGameRules().set(GameRules.KEEP_INVENTORY, true, server);
			mundo.setAttached(LIGOU_MANTER_INVENTARIO, true);
		}
	}

	public static void initialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(Maldicao::ligarManterInventario);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			boolean ligada = server.getGameRules().get(MALDICAO_DO_ACUCAR);
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				// Quem chegou a 100% de saúde quebrou a maldição para sempre (passo 9), mesmo com a regra ligada.
				boolean amaldicoado = ligada && !VidaNova.curado(player);
				if (estaAmaldicoado(player) != amaldicoado) {
					player.setAttached(AMALDICOADO, amaldicoado);
					ReceitasPorTitulo.sincronizar(player);
				}
			}
		});
	}

	/** Funciona dos dois lados: no cliente, lê a cópia que o servidor mandou. */
	public static boolean estaAmaldicoado(Player player) {
		return player.getAttachedOrElse(AMALDICOADO, false);
	}

	/**
	 * Pode comer isto? Sem maldição, tudo. Com maldição: doce sempre, comida fit só algumas por dia,
	 * e o resto não. O que não é comida (poção, leite...) continua liberado: a maldição é com a comida.
	 */
	public static boolean podeComer(Player player, ItemStack stack) {
		if (!estaAmaldicoado(player) || stack.is(DOCES) || !stack.has(DataComponents.FOOD)) {
			return true;
		}
		return ComidaFit.eComidaFit(stack) && ComidaFit.podeComerHoje(player);
	}

	/** Chamado pelo ConsumableMixin quando o jogador tenta comer algo que a maldição não deixa. */
	public static void recusouComida(Player player, ItemStack stack) {
		// Só o servidor avisa; o cliente também cancela a mordida, mas ficaria com a mensagem repetida.
		if (player instanceof ServerPlayer serverPlayer) {
			if (TempoDaCura.explicouAMaca(serverPlayer, stack)) {
				return;
			}
			String chave = ComidaFit.eComidaFit(stack) ? "pacoca.maldicao.chega_de_fit" : "pacoca.maldicao.so_doces";
			serverPlayer.sendOverlayMessage(Component.translatable(chave, ComidaFit.POR_DIA).withStyle(ChatFormatting.LIGHT_PURPLE));
		}
	}
}
