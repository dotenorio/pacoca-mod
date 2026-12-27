package com.fernando.pacoca;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.jspecify.annotations.Nullable;

/**
 * O ofício de Doceiro volta ao mundo: depois que alguém cura a Dona Benedita (conquista "Cura Doce"),
 * aldeões desempregados passam a aceitar a Panela de Doces como local de trabalho e viram Doceiros.
 * Antes disso, ela é "a última Doceira" e a panela é ignorada.
 *
 * Quem consulta esta classe é o VillagerProfessionMixin, que acrescenta a panela à lista de locais
 * de trabalho que um desempregado pode pegar (com a condição de podeAprender).
 */
public final class OficioDeDoceiro {
	private OficioDeDoceiro() {
	}

	/**
	 * Salvo no mundo (no overworld), não no jogador: vale para todo mundo no servidor, para sempre.
	 * É como uma flag num banco de dados do mundo; persistent(Codec.BOOL) grava no save.
	 */
	private static final AttachmentType<Boolean> LIBERADO = AttachmentRegistry.create(PacocaMod.id("oficio_de_doceiro"), builder -> builder
			.initializer(() -> false)
			.persistent(Codec.BOOL));

	/**
	 * O aldeão decide o emprego sem ter o servidor à mão, então guardamos uma referência a ele aqui.
	 * "volatile" porque é escrito numa thread e lido em outra (como evitar cache velho entre workers).
	 */
	private static volatile @Nullable MinecraftServer servidor;

	/** O aviso espera meio minuto: na hora da cura já saem o capítulo, o título novo e a explicação da saúde. */
	private static final int ESPERA_DO_AVISO = 30 * 20;
	/** Em que tick avisar que o ofício voltou (0 = nada a avisar). */
	private static int avisarNoTick = 0;

	public static void initialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> servidor = server);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			servidor = null;
			avisarNoTick = 0;
		});

		// A cada 2 s, se ainda não liberou, vê se algum jogador já tem a conquista "Cura Doce".
		// Olhar a conquista (e não o momento da cura) também funciona em mundos onde ela foi curada antes desta versão.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (avisarNoTick > 0 && server.getTickCount() >= avisarNoTick) {
				avisarNoTick = 0;
				server.getPlayerList().broadcastSystemMessage(
						Component.translatable("pacoca.oficio_de_doceiro.liberado").withStyle(ChatFormatting.LIGHT_PURPLE), false);
			}
			if (server.getTickCount() % 40 != 0 || liberado(server)) {
				return;
			}
			AdvancementHolder curaDoce = server.getAdvancements().get(PacocaMod.id("lenda/cura_doce"));
			if (curaDoce == null) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.getAdvancements().getOrStartProgress(curaDoce).isDone()) {
					server.overworld().setAttached(LIBERADO, true);
					avisarNoTick = server.getTickCount() + ESPERA_DO_AVISO;
					return;
				}
			}
		});
	}

	private static boolean liberado(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(LIBERADO, false);
	}

	/** Este local de trabalho é uma Panela de Doces que um desempregado já pode pegar? */
	public static boolean podeAprender(Holder<PoiType> poi) {
		MinecraftServer server = servidor;
		return server != null && poi.is(ModVillagers.PANELA_POI_KEY) && liberado(server);
	}
}
