package com.fernando.pacoca;

import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.fernando.pacoca.treino.ProvaHibrida;

/**
 * O Nível de Saúde (passo 6 da Maldição do Açúcar): de 0% a 100%. É a "barra de progresso" do modo:
 * cada título (Formiguinha, Iniciante, Ativo...) libera receitas e equipamentos novos.
 *
 * A saúde só sobe, e sobe de três jeitos:
 *  - ficando no peso ideal (0,5% por minuto);
 *  - treinando (por enquanto, a esteira: 0,5% para cada 1 de peso queimado nela);
 *  - comendo comida fit (quanto cada uma dá fica no ComidaFit).
 */
public final class SaudeDoJogador {
	private SaudeDoJogador() {
	}

	public static final double MAXIMO = 100;

	/** Mesmo esquema do peso: salva no jogador, sobrevive à morte e vai para o cliente dele (para o HUD). */
	public static final AttachmentType<Double> SAUDE = AttachmentRegistry.create(PacocaMod.id("saude"), builder -> builder
			.initializer(() -> 0.0)
			.persistent(Codec.DOUBLE)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.DOUBLE, AttachmentSyncPredicate.targetOnly()));

	/** Peso ideal: a cada minuto (1.200 ticks) nele, +0,5%. Um dia inteiro do jogo (20 min) dá +10%. */
	private static final int TICKS_POR_MINUTO = 1200;
	private static final double SAUDE_POR_MINUTO_NO_PESO_IDEAL = 0.5;

	/** Treino: quanto de saúde vale cada 1 de peso queimado treinando. */
	public static final double SAUDE_POR_PESO_TREINADO = 0.5;

	/** Sem completar a Prova Híbrida, a saúde para em 99%: a prova é um dos requisitos para os 100%. */
	private static final double MAXIMO_SEM_A_PROVA = 99;

	/**
	 * O que precisa de qual título para ser fabricado (com a maldição ligada). Quem não está aqui é livre.
	 * Map.of só aceita até 10 pares; com mais que isso usamos Map.ofEntries(Map.entry(chave, valor), ...).
	 */
	private static final Map<Item, TituloDeSaude> RECEITAS_BLOQUEADAS = Map.ofEntries(
			// Iniciante (20%): esteira, tênis e as primeiras receitas fit
			Map.entry(ModBlocks.ESTEIRA.asItem(), TituloDeSaude.INICIANTE),
			Map.entry(ModItems.TENIS_DE_CORRIDA, TituloDeSaude.INICIANTE),
			Map.entry(ModItems.PACOCA_FIT, TituloDeSaude.INICIANTE),
			Map.entry(ModItems.SALADA_DE_FRUTAS, TituloDeSaude.INICIANTE),
			Map.entry(ModItems.TAPIOCA, TituloDeSaude.INICIANTE),
			// Ativo (40%): a academia completa, a garrafinha e mais receitas fit
			Map.entry(ModBlocks.SUPINO.asItem(), TituloDeSaude.ATIVO),
			Map.entry(ModBlocks.BARRA_FIXA.asItem(), TituloDeSaude.ATIVO),
			Map.entry(ModBlocks.BICICLETA.asItem(), TituloDeSaude.ATIVO),
			Map.entry(ModBlocks.REMO.asItem(), TituloDeSaude.ATIVO),
			Map.entry(ModBlocks.RACK.asItem(), TituloDeSaude.ATIVO),
			Map.entry(ModItems.HALTERES, TituloDeSaude.ATIVO),
			Map.entry(ModItems.GARRAFINHA, TituloDeSaude.ATIVO),
			Map.entry(ModItems.ACAI, TituloDeSaude.ATIVO),
			Map.entry(ModItems.FRANGO_COM_BATATA_DOCE, TituloDeSaude.ATIVO),
			Map.entry(ModItems.VITAMINA, TituloDeSaude.ATIVO),
			// Funcional (60%): o treino funcional, as luvas e o cinto
			Map.entry(ModBlocks.CAIXA_DE_SALTO.asItem(), TituloDeSaude.FUNCIONAL),
			Map.entry(ModBlocks.CORDA_NAVAL.asItem(), TituloDeSaude.FUNCIONAL),
			Map.entry(ModBlocks.PNEU.asItem(), TituloDeSaude.FUNCIONAL),
			Map.entry(ModBlocks.TRENO.asItem(), TituloDeSaude.FUNCIONAL),
			Map.entry(ModItems.KETTLEBELL, TituloDeSaude.FUNCIONAL),
			Map.entry(ModItems.LUVAS_DE_TREINO, TituloDeSaude.FUNCIONAL),
			Map.entry(ModItems.CINTO_DE_LEVANTAR, TituloDeSaude.FUNCIONAL),
			// Atleta (80%): a Prova Híbrida e o relógio
			Map.entry(ModBlocks.PORTICO_DA_PROVA.asItem(), TituloDeSaude.ATLETA),
			Map.entry(ModItems.RELOGIO_ESPORTIVO, TituloDeSaude.ATLETA));

	/** Conquista "No Ponto": quantos ticks seguidos no peso ideal (um dia do jogo = 24.000). */
	private static final AttachmentType<Integer> TICKS_NO_PONTO = AttachmentRegistry.create(PacocaMod.id("ticks_no_ponto"),
			builder -> builder.persistent(Codec.INT).copyOnDeath());
	private static final int UM_DIA = 24000;

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (!player.isAlive() || !Maldicao.estaAmaldicoado(player)) {
					continue; // "continue" pula para o próximo jogador do for
				}
				boolean noPesoIdeal = FaixaDePeso.de(PesoDoJogador.get(player)) == FaixaDePeso.PESO_IDEAL;
				if (player.tickCount % TICKS_POR_MINUTO == 0 && noPesoIdeal) {
					somar(player, SAUDE_POR_MINUTO_NO_PESO_IDEAL);
				}
				if (player.tickCount % 20 == 0) {
					int ticks = noPesoIdeal ? player.getAttachedOrElse(TICKS_NO_PONTO, 0) + 20 : 0;
					player.setAttached(TICKS_NO_PONTO, ticks);
					if (ticks >= UM_DIA) {
						Conquistas.dar(player, "no_ponto");
					}
				}
			}
		});
	}

	/** Lê a saúde (0 a 100). Funciona no cliente também. */
	public static double get(Player player) {
		return player.getAttachedOrElse(SAUDE, 0.0);
	}

	public static TituloDeSaude titulo(Player player) {
		return TituloDeSaude.de(get(player));
	}

	/** Muda a saúde direto (comandos e testes). Também avisa se o título mudou. */
	public static void set(ServerPlayer player, double saude) {
		TituloDeSaude antes = titulo(player);
		double maximo = ProvaHibrida.completou(player) ? MAXIMO : MAXIMO_SEM_A_PROVA;
		player.setAttached(SAUDE, Mth.clamp(saude, 0, maximo));
		TituloDeSaude depois = titulo(player);
		if (depois.aPartirDe > antes.aPartirDe) {
			subiuDeTitulo(player, depois);
		}
		if (depois == TituloDeSaude.SAUDAVEL) {
			VidaNova.quebrarMaldicao(player);
		}
	}

	/** Soma saúde, só com a maldição ligada (sem ela não há o que curar). */
	public static void somar(ServerPlayer player, double quanto) {
		if (Maldicao.estaAmaldicoado(player) && quanto > 0) {
			set(player, get(player) + quanto);
		}
	}

	/** Chamado pelo PesoDoJogador com o peso que o jogador queimou treinando. */
	public static void treinou(ServerPlayer player, double pesoQueimado) {
		somar(player, pesoQueimado * SAUDE_POR_PESO_TREINADO);
	}

	/** Título novo: som de nível, o nome no meio da tela e, no chat, o que foi liberado. */
	private static void subiuDeTitulo(ServerPlayer player, TituloDeSaude titulo) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
		Component nome = Component.translatable(titulo.chaveDoNome()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
		player.sendOverlayMessage(Component.translatable("pacoca.saude.novo_titulo", nome));
		player.sendSystemMessage(Component.translatable("pacoca.saude.novo_titulo", nome)
				.append(" ")
				.append(Component.translatable(titulo.chaveDoQueLibera()).withStyle(ChatFormatting.GRAY)));
	}

	/**
	 * Que título é preciso para fabricar este item, ou null se não precisa de nenhum.
	 * Sem a maldição, nada é bloqueado.
	 */
	public static TituloDeSaude tituloParaFabricar(Player player, ItemStack resultado) {
		TituloDeSaude precisa = RECEITAS_BLOQUEADAS.get(resultado.getItem());
		if (precisa == null || !Maldicao.estaAmaldicoado(player) || titulo(player).aPartirDe >= precisa.aPartirDe) {
			return null;
		}
		return precisa;
	}

	/** O jogador já tem o título para ver/fazer as receitas deste título? Sem maldição, sempre. */
	public static boolean liberou(Player player, TituloDeSaude titulo) {
		return !Maldicao.estaAmaldicoado(player) || titulo(player).aPartirDe >= titulo.aPartirDe;
	}
}
