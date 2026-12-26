package com.fernando.pacoca;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Os momentos em que a história e a Maldição se encontram:
 *  - na chegada ao mundo, explica a barra de peso;
 *  - ao curar a Dona Benedita, ela ensina a treinar: o jogador vira Iniciante (20%), o que libera a Esteira
 *    e o Tênis, e a barra de saúde aparece com a explicação dela.
 */
public final class PassosDaHistoria {
	private PassosDaHistoria() {
	}

	// Marcas salvas no jogador, para cada passo acontecer uma vez só.
	private static final String TAG_EXPLICOU_PESO = "pacoca.explicou_peso";
	private static final String TAG_EXPLICOU_SAUDE = "pacoca.explicou_saude";
	private static final String TAG_BENEDITA_ENSINOU = "pacoca.benedita_ensinou";

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % 20 == 10 && Maldicao.estaAmaldicoado(player)) {
					conferir(player);
				}
			}
		});
	}

	private static void conferir(ServerPlayer player) {
		// addTag devolve true só na primeira vez (como um Set: "ainda não tinha").
		if (player.addTag(TAG_EXPLICOU_PESO)) {
			avisar(player, "pacoca.barra.peso");
		}
		if (Conquistas.tem(player, "cura_doce") && player.addTag(TAG_BENEDITA_ENSINOU)
				&& SaudeDoJogador.get(player) < TituloDeSaude.INICIANTE.aPartirDe) {
			SaudeDoJogador.set(player, TituloDeSaude.INICIANTE.aPartirDe);
		}
		if (SaudeDoJogador.get(player) > 0 && player.addTag(TAG_EXPLICOU_SAUDE)) {
			avisar(player, "pacoca.barra.saude");
		}
	}

	private static void avisar(ServerPlayer player, String chave) {
		player.sendSystemMessage(Component.translatable(chave).withStyle(ChatFormatting.YELLOW));
	}
}
