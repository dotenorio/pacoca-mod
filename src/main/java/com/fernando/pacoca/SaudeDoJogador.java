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

	/**
	 * O que precisa de qual título para ser fabricado (com a maldição ligada).
	 * Quem não está aqui é livre. Os próximos passos (academia, prova) vão acrescentando itens.
	 */
	private static final Map<Item, TituloDeSaude> RECEITAS_BLOQUEADAS = Map.of(
			ModBlocks.ESTEIRA.asItem(), TituloDeSaude.INICIANTE,
			ModItems.TENIS_DE_CORRIDA, TituloDeSaude.INICIANTE,
			ModItems.PACOCA_FIT, TituloDeSaude.INICIANTE,
			ModItems.SALADA_DE_FRUTAS, TituloDeSaude.INICIANTE,
			ModItems.TAPIOCA, TituloDeSaude.INICIANTE);

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % TICKS_POR_MINUTO == 0 && player.isAlive() && Maldicao.estaAmaldicoado(player)
						&& FaixaDePeso.de(PesoDoJogador.get(player)) == FaixaDePeso.PESO_IDEAL) {
					somar(player, SAUDE_POR_MINUTO_NO_PESO_IDEAL);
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
		player.setAttached(SAUDE, Mth.clamp(saude, 0, MAXIMO));
		TituloDeSaude depois = titulo(player);
		if (depois.aPartirDe > antes.aPartirDe) {
			subiuDeTitulo(player, depois);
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
