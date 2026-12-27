package com.fernando.pacoca;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Os momentos em que a história e a Maldição se encontram:
 *  - um pouco depois da chegada ao mundo, explica a barra de peso;
 *  - no primeiro doce, lembra que doce engorda (na chegada há muito texto junto, e o aviso passa batido);
 *  - ao curar a Dona Benedita, ela ensina a treinar: o jogador vira Iniciante (20%), o que libera a Esteira
 *    e o Tênis, e a barra de saúde aparece com a explicação dela.
 */
public final class PassosDaHistoria {
	private PassosDaHistoria() {
	}

	// Marcas salvas no jogador, para cada passo acontecer uma vez só.
	private static final String TAG_EXPLICOU_PESO = "pacoca.explicou_peso";
	private static final String TAG_LEMBROU_DOCE = "pacoca.lembrou_doce";
	private static final String TAG_EXPLICOU_SAUDE = "pacoca.explicou_saude";
	private static final String TAG_BENEDITA_ENSINOU = "pacoca.benedita_ensinou";

	/** 12 segundos: tempo de ler o que já está no chat (some em 10) antes de aparecer mais texto. */
	private static final int TEMPO_DE_LEITURA = 12 * 20;
	/** Em que tick do servidor cada jogador ganhou a barra de saúde. Só enquanto a explicação dela não aparece. */
	private static final Map<UUID, Integer> GANHOU_SAUDE = new HashMap<>();

	public static void initialize() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> GANHOU_SAUDE.clear());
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
		if (player.tickCount >= TEMPO_DE_LEITURA) {
			explicarPeso(player);
		}
		if (Conquistas.tem(player, "cura_doce") && player.addTag(TAG_BENEDITA_ENSINOU)
				&& SaudeDoJogador.get(player) < TituloDeSaude.INICIANTE.aPartirDe) {
			SaudeDoJogador.set(player, TituloDeSaude.INICIANTE.aPartirDe);
		}
		if (SaudeDoJogador.get(player) > 0 && !player.entityTags().contains(TAG_EXPLICOU_SAUDE)) {
			// Junto com a barra saem o capítulo e o título novo. O texto por cima tapava a própria barra.
			int agora = player.level().getServer().getTickCount();
			if (agora - GANHOU_SAUDE.computeIfAbsent(player.getUUID(), id -> agora) >= TEMPO_DE_LEITURA) {
				GANHOU_SAUDE.remove(player.getUUID());
				player.addTag(TAG_EXPLICOU_SAUDE);
				avisar(player, "pacoca.barra.saude");
			}
		}
	}

	/** Chamado pelo PesoDoJogador toda vez que um doce engorda o jogador. Só avisa na primeira. */
	static void primeiroDoce(ServerPlayer player) {
		explicarPeso(player); // comeu antes de a explicação aparecer: ela vem primeiro
		if (player.addTag(TAG_LEMBROU_DOCE)) {
			avisar(player, "pacoca.barra.primeiro_doce");
		}
	}

	private static void explicarPeso(ServerPlayer player) {
		if (player.addTag(TAG_EXPLICOU_PESO)) {
			avisar(player, "pacoca.barra.peso");
		}
	}

	private static void avisar(ServerPlayer player, String chave) {
		player.sendSystemMessage(Component.translatable(chave).withStyle(ChatFormatting.YELLOW));
	}
}
