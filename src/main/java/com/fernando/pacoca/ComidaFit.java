package com.fernando.pacoca;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A comida fit (passo 6): mata a fome, não engorda e dá um pouco de saúde.
 * Com a maldição, só dá para comer {@value #POR_DIA} por dia: "a maldição ainda puxa para o doce".
 * (Quando chegar a 100% a maldição quebra e o limite some; isso é o passo 9.)
 */
public final class ComidaFit {
	private ComidaFit() {
	}

	/** data/pacoca/tags/item/comida_fit.json */
	public static final TagKey<Item> COMIDA_FIT = TagKey.create(Registries.ITEM, PacocaMod.id("comida_fit"));

	public static final int POR_DIA = 3;

	/** Quanto de saúde cada comida fit dá. */
	private static final Map<Item, Double> SAUDE_DAS_COMIDAS = Map.of(
			ModItems.PACOCA_FIT, 1.0,
			ModItems.SALADA_DE_FRUTAS, 1.5,
			ModItems.TAPIOCA, 1.5,
			ModItems.ACAI, 2.0,
			ModItems.VITAMINA, 2.0,
			ModItems.FRANGO_COM_BATATA_DOCE, 2.5);

	/** Um dia do Minecraft dura 24.000 ticks (20 minutos). */
	private static final long TICKS_POR_DIA = 24000;

	/**
	 * Quantas comidas fit o jogador comeu, e em que dia. Se o dia mudou, a conta zera.
	 *
	 * Este dado precisa de dois "tradutores":
	 *  - CODEC, para salvar no disco (vira um objeto {dia: 3, quantas: 2} no arquivo do jogador);
	 *  - STREAM_CODEC, para mandar pela rede ao cliente, que também precisa saber (para nem começar a mordida).
	 * RecordCodecBuilder e StreamCodec.composite montam os dois a partir dos campos do record.
	 */
	public record DoDia(long dia, int quantas) {
		public static final Codec<DoDia> CODEC = RecordCodecBuilder.create(instancia -> instancia.group(
				Codec.LONG.fieldOf("dia").forGetter(DoDia::dia),
				Codec.INT.fieldOf("quantas").forGetter(DoDia::quantas)).apply(instancia, DoDia::new));

		public static final StreamCodec<RegistryFriendlyByteBuf, DoDia> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_LONG, DoDia::dia,
				ByteBufCodecs.VAR_INT, DoDia::quantas,
				DoDia::new);
	}

	private static final AttachmentType<DoDia> DO_DIA = AttachmentRegistry.create(PacocaMod.id("comida_fit_do_dia"), builder -> builder
			.persistent(DoDia.CODEC)
			.copyOnDeath()
			.syncWith(DoDia.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	public static boolean eComidaFit(ItemStack stack) {
		return stack.is(COMIDA_FIT);
	}

	/** Que dia do jogo é hoje (0, 1, 2...). */
	static long hoje(Player player) {
		return player.level().getOverworldClockTime() / TICKS_POR_DIA;
	}

	/** Quantas comidas fit o jogador já comeu hoje. */
	public static int comidasHoje(Player player) {
		DoDia doDia = player.getAttached(DO_DIA);
		return doDia == null || doDia.dia() != hoje(player) ? 0 : doDia.quantas();
	}

	public static boolean podeComerHoje(Player player) {
		return comidasHoje(player) < POR_DIA;
	}

	/** Chamado quando o jogador termina de comer (pelo ConsumableMixin). */
	public static void comeu(ServerPlayer player, ItemStack comida) {
		if (!eComidaFit(comida) || !Maldicao.estaAmaldicoado(player)) {
			return;
		}
		player.setAttached(DO_DIA, new DoDia(hoje(player), comidasHoje(player) + 1));
		SaudeDoJogador.somar(player, SAUDE_DAS_COMIDAS.getOrDefault(comida.getItem(), 1.0));
	}
}
