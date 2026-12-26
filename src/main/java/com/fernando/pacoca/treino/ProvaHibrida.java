package com.fernando.pacoca.treino;

import java.util.List;

import com.fernando.pacoca.Conquistas;
import com.fernando.pacoca.Maldicao;
import com.fernando.pacoca.PacocaMod;
import com.fernando.pacoca.SaudeDoJogador;
import com.fernando.pacoca.TituloDeSaude;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;

/**
 * A Prova Híbrida (passo 8): a grande prova do mod. Começa e termina no Pórtico da Prova.
 *
 *   corrida 100 blocos → Trenó 10 → corrida → Remo 15 → corrida → Corda Naval 20 → corrida → Kettlebell 10 → volta ao pórtico
 *
 * Tudo em até 8 minutos. As estações são os aparelhos normais (dá para montar o percurso como quiser),
 * e a corrida é contada pelas estatísticas de corrida do jogo, como no PesoDoJogador.
 * Completar a prova é um dos requisitos para chegar a 100% de saúde.
 */
public final class ProvaHibrida {
	private ProvaHibrida() {
	}

	/** Uma etapa: correr N blocos (aparelho == null) ou fazer N repetições num aparelho. */
	private record Etapa(Aparelho aparelho, int meta) {
		boolean eCorrida() {
			return aparelho == null;
		}
	}

	public static final int BLOCOS_POR_CORRIDA = 100;
	private static final List<Etapa> ETAPAS = List.of(
			new Etapa(null, BLOCOS_POR_CORRIDA), new Etapa(Aparelhos.TRENO, 10),
			new Etapa(null, BLOCOS_POR_CORRIDA), new Etapa(Aparelhos.REMO, 15),
			new Etapa(null, BLOCOS_POR_CORRIDA), new Etapa(Aparelhos.CORDA_NAVAL, 20),
			new Etapa(null, BLOCOS_POR_CORRIDA), new Etapa(Aparelhos.KETTLEBELL, 10));

	/** 8 minutos, em ticks. */
	public static final int TEMPO_LIMITE = 8 * 60 * 20;
	/** Quanto de saúde completar a prova dá. */
	private static final double SAUDE_DA_PROVA = 10;

	/**
	 * A prova em andamento: em que etapa o jogador está (ETAPAS.size() = "volte ao pórtico"), quanto já fez
	 * dela, quando começou, e quantos cm ele tinha corrido quando a etapa começou.
	 * Fica só na memória: sair do jogo ou morrer cancela a prova.
	 */
	private record Andamento(int etapa, int progresso, int tickInicio, int cmNoInicioDaEtapa) {
	}

	private static final AttachmentType<Andamento> ANDAMENTO = AttachmentRegistry.create(PacocaMod.id("prova_em_andamento"));

	/** Se o jogador já completou a prova alguma vez (fica salvo). */
	private static final AttachmentType<Boolean> COMPLETOU = AttachmentRegistry.create(PacocaMod.id("completou_a_prova"),
			builder -> builder.persistent(Codec.BOOL).copyOnDeath());

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tick(player);
			}
		});
	}

	public static boolean completou(ServerPlayer player) {
		return player.getAttachedOrElse(COMPLETOU, false);
	}

	public static boolean emAndamento(ServerPlayer player) {
		return player.getAttached(ANDAMENTO) != null;
	}

	/** Botão direito no pórtico: larga a prova, ou termina se o jogador já fez todas as etapas. */
	public static void usarPortico(ServerPlayer player) {
		Andamento andamento = player.getAttached(ANDAMENTO);
		if (andamento == null) {
			largar(player);
		} else if (andamento.etapa() >= ETAPAS.size()) {
			completar(player, andamento);
		} else {
			mostrar(player, andamento);
		}
	}

	private static void largar(ServerPlayer player) {
		if (Maldicao.estaAmaldicoado(player) && !SaudeDoJogador.liberou(player, TituloDeSaude.ATLETA)) {
			player.sendOverlayMessage(Component.translatable("pacoca.prova.precisa_de_atleta").withStyle(ChatFormatting.LIGHT_PURPLE));
			return;
		}
		Andamento andamento = new Andamento(0, 0, player.tickCount, cmCorridos(player));
		player.setAttached(ANDAMENTO, andamento);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 1.5f);
		player.sendSystemMessage(Component.translatable("pacoca.prova.largada", TEMPO_LIMITE / 20 / 60).withStyle(ChatFormatting.GOLD));
		mostrar(player, andamento);
	}

	/**
	 * Chamado pelo Treino a cada repetição. Devolve true se há prova em andamento (aí a mensagem
	 * da tela é a da prova, não a contagem normal do aparelho).
	 */
	static boolean repeticao(ServerPlayer player, Aparelho aparelho) {
		Andamento andamento = player.getAttached(ANDAMENTO);
		if (andamento == null) {
			return false;
		}
		if (andamento.etapa() < ETAPAS.size() && ETAPAS.get(andamento.etapa()).aparelho() == aparelho) {
			andamento = avancar(player, new Andamento(andamento.etapa(), andamento.progresso() + 1, andamento.tickInicio(), andamento.cmNoInicioDaEtapa()));
		}
		mostrar(player, andamento);
		return true;
	}

	private static void tick(ServerPlayer player) {
		Andamento andamento = player.getAttached(ANDAMENTO);
		if (andamento == null) {
			return;
		}
		if (player.tickCount - andamento.tickInicio() > TEMPO_LIMITE) {
			player.removeAttached(ANDAMENTO);
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1f, 0.5f);
			player.sendSystemMessage(Component.translatable("pacoca.prova.tempo_esgotado").withStyle(ChatFormatting.RED));
			return;
		}
		if (andamento.etapa() < ETAPAS.size() && ETAPAS.get(andamento.etapa()).eCorrida()) {
			int blocos = (cmCorridos(player) - andamento.cmNoInicioDaEtapa()) / 100;
			if (blocos != andamento.progresso()) {
				andamento = avancar(player, new Andamento(andamento.etapa(), blocos, andamento.tickInicio(), andamento.cmNoInicioDaEtapa()));
			}
		}
		// Chegada: com tudo feito, passar por baixo do arco já termina.
		if (andamento.etapa() >= ETAPAS.size() && player.level().getBlockState(player.blockPosition()).getBlock() instanceof PorticoBlock) {
			completar(player, andamento);
			return;
		}
		if (player.tickCount % 10 == 0) {
			mostrar(player, andamento);
		}
	}

	/** Guarda o andamento; se a etapa atual acabou, passa para a próxima. */
	private static Andamento avancar(ServerPlayer player, Andamento andamento) {
		if (andamento.etapa() < ETAPAS.size() && andamento.progresso() >= ETAPAS.get(andamento.etapa()).meta()) {
			andamento = new Andamento(andamento.etapa() + 1, 0, andamento.tickInicio(), cmCorridos(player));
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1f, 1.2f);
		}
		player.setAttached(ANDAMENTO, andamento);
		return andamento;
	}

	private static void completar(ServerPlayer player, Andamento andamento) {
		player.removeAttached(ANDAMENTO);
		player.setAttached(COMPLETOU, true);
		int segundos = (player.tickCount - andamento.tickInicio()) / 20;
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
		player.sendSystemMessage(Component.translatable("pacoca.prova.completou", relogio(segundos)).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
		Conquistas.dar(player, "prova_hibrida");
		SaudeDoJogador.somar(player, SAUDE_DA_PROVA);
	}

	/** A linha de cima da barra de itens: "Prova Híbrida 4/9 · Remo 7/15 · 06:12". */
	private static void mostrar(ServerPlayer player, Andamento andamento) {
		int restante = Math.max(0, (TEMPO_LIMITE - (player.tickCount - andamento.tickInicio())) / 20);
		Component etapa;
		if (andamento.etapa() >= ETAPAS.size()) {
			etapa = Component.translatable("pacoca.prova.volte_ao_portico");
		} else {
			Etapa atual = ETAPAS.get(andamento.etapa());
			Component nome = atual.eCorrida() ? Component.translatable("pacoca.prova.corrida") : Component.translatable(atual.aparelho().chaveDoNome());
			etapa = Component.translatable("pacoca.prova.etapa", nome, andamento.progresso(), atual.meta());
		}
		player.sendOverlayMessage(Component.translatable("pacoca.prova.status",
				andamento.etapa() + 1, ETAPAS.size() + 1, etapa, relogio(restante)).withStyle(ChatFormatting.GOLD));
	}

	private static String relogio(int segundos) {
		return String.format("%02d:%02d", segundos / 60, segundos % 60); // como `${mm}:${ss}` com padStart
	}

	private static int cmCorridos(ServerPlayer player) {
		return player.getStats().getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM));
	}
}
