package com.fernando.pacoca;

import java.util.Map;

import com.fernando.pacoca.treino.Treino;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O peso do jogador (passo 2 da Maldição do Açúcar): um número de 0 a 100.
 * Doce faz subir; correr, nadar e pular fazem descer.
 *
 * Onde o número mora: num "attachment" do Fabric. É um jeito de pendurar um dado nosso em qualquer
 * entidade, como se a classe Player ganhasse um campo novo, sem precisar mexer nela com mixin.
 * Pense num WeakMap<Player, number> do TypeScript, só que o Fabric também salva no disco e manda
 * para o cliente por nós.
 */
public final class PesoDoJogador {
	private PesoDoJogador() {
	}

	public static final double MINIMO = 0;
	public static final double MAXIMO = 100;
	/** Todo jogador já começa sentindo a maldição: Acima do peso (61 a 80), um pouco lento. */
	public static final double INICIAL = 75;

	/**
	 * O peso em si. "double" e não "int" porque o exercício tira pedacinhos (0,025 por pulo, por exemplo).
	 * Na tela mostramos arredondado.
	 */
	public static final AttachmentType<Double> PESO = AttachmentRegistry.create(PacocaMod.id("peso"), builder -> builder
			.initializer(() -> INICIAL)
			.persistent(Codec.DOUBLE)                                       // salva no arquivo do jogador
			.copyOnDeath()                                                  // morrer não emagrece ninguém
			.syncWith(ByteBufCodecs.DOUBLE, AttachmentSyncPredicate.targetOnly())); // só o próprio jogador recebe

	/**
	 * Quanto cada doce engorda. Todo item daqui também deve estar na tag pacoca:doces, senão a maldição
	 * nem deixa comer. Map.of(...) é como um objeto literal { chave: valor } do TS, só que imutável.
	 * Item que não está aqui não muda o peso.
	 */
	private static final Map<Item, Double> PESO_DOS_DOCES = Map.of(
			ModItems.BRIGADEIRO, 2.0,
			ModItems.PACOCA, 3.0,
			ModItems.PACOCA_PICANTE, 3.0,
			ModItems.PE_DE_MOLEQUE, 4.0,
			ModItems.PACOCA_DOURADA, 6.0,
			Items.COOKIE, 2.0,
			Items.HONEY_BOTTLE, 3.0,
			Items.PUMPKIN_PIE, 4.0);

	// Quanto o exercício queima. As estatísticas do jogo contam distância em centímetros.
	// Na rua queima pouco de propósito: quem emagrece rápido é quem treina nos aparelhos.
	/** Correr: 1 de peso a cada 200 blocos. */
	private static final double QUEIMA_POR_CM_CORRIDO = 1.0 / (200 * 100);
	/** Nadar (estilo crawl, com Ctrl na água): 1 de peso a cada 125 blocos. */
	private static final double QUEIMA_POR_CM_NADADO = 1.0 / (125 * 100);
	/** Pular: 40 pulos = 1 de peso. */
	private static final double QUEIMA_POR_PULO = 1.0 / 40;
	/**
	 * Correr na esteira: 1 de peso a cada ~27 blocos (correndo se faz 0,28 bloco por tick).
	 * Dá 1 de peso a cada ~5 segundos, bem mais que correr na rua.
	 */
	private static final double QUEIMA_POR_TICK_NA_ESTEIRA = 0.28 * 1.5 / 40;
	/** Com o Tênis de Corrida, correr (na rua ou na esteira) queima 50% a mais. */
	private static final double BONUS_DO_TENIS = 1.5;

	/**
	 * Para não mandar um pacote para o cliente a cada tick de corrida, juntamos o que foi queimado
	 * e só aplicamos quando passar deste valor.
	 */
	private static final double QUEIMA_MINIMA_PARA_APLICAR = 0.1;

	/**
	 * O que o servidor lembra entre um tick e outro: os contadores da última vez que olhamos
	 * e o que já foi queimado mas ainda não aplicado (no total, e a parte que foi treino).
	 * "record" é uma classe só de dados, imutável, parecida com um type { readonly ... } do TS.
	 */
	private record Exercicio(int cmCorridos, int cmNadados, int pulos, double queimaAcumulada, double treinoAcumulado) {
	}

	/**
	 * Attachment sem persistent() e sem syncWith(): fica só na memória do servidor e some quando o
	 * jogador sai. Na próxima entrada começamos a contar de novo a partir dos números daquele momento.
	 */
	private static final AttachmentType<Exercicio> EXERCICIO = AttachmentRegistry.create(PacocaMod.id("exercicio"));

	/**
	 * Conquista "Maratonista" (42 km). A estatística de corrida não conta a esteira (lá o jogador não sai
	 * do lugar), então guardamos à parte quantos cm ele "correu" nela.
	 */
	private static final AttachmentType<Integer> CM_NA_ESTEIRA = AttachmentRegistry.create(PacocaMod.id("cm_na_esteira"),
			builder -> builder.persistent(Codec.INT).copyOnDeath());
	private static final int CM_DA_MARATONA = 42_000 * 100; // o "_" no número é só para ler melhor, como em JS
	/** Já correu na esteira alguma vez? (a conquista Rato de Academia pede.) */
	public static boolean correuNaEsteira(ServerPlayer player) {
		return player.getAttachedOrElse(CM_NA_ESTEIRA, 0) > 0;
	}

	/** Quantos cm um tick de corrida na esteira vale (0,28 bloco). */
	private static final int CM_POR_TICK_NA_ESTEIRA = 28;

	public static void initialize() {
		// Roda no fim de cada tick do servidor (20 vezes por segundo).
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				contarExercicio(player);
			}
		});
	}

	/** Lê o peso. Funciona dos dois lados: no cliente é a cópia que o servidor mandou. */
	public static double get(Player player) {
		return player.getAttachedOrElse(PESO, INICIAL);
	}

	/** Muda o peso (só no servidor), sempre preso entre 0 e 100. O Fabric avisa o cliente sozinho. */
	public static void set(ServerPlayer player, double peso) {
		player.setAttached(PESO, Mth.clamp(peso, MINIMO, MAXIMO));
	}

	public static void somar(ServerPlayer player, double quanto) {
		set(player, get(player) + quanto);
	}

	/** Este item faz o jogador engordar? */
	public static boolean engorda(ItemStack comida) {
		return PESO_DOS_DOCES.containsKey(comida.getItem());
	}

	/** Chamado pelo ConsumableMixin quando o jogador termina de comer ou beber algo. */
	public static void comeu(ServerPlayer player, ItemStack comida) {
		if (!Maldicao.estaAmaldicoado(player)) {
			return; // sem a maldição, doce não engorda
		}
		Double ganho = PESO_DOS_DOCES.get(comida.getItem()); // Double (com D maiúsculo) pode ser null, como number | undefined
		if (ganho != null) {
			somar(player, ganho);
			Conquistas.dar(player, "amaldicoado"); // o primeiro doce com a maldição
			PassosDaHistoria.primeiroDoce(player);
		}
	}

	/**
	 * Em vez de ficar adivinhando se o jogador está correndo, usamos as estatísticas que o próprio jogo
	 * já conta (as da tela Estatísticas). A cada tick vemos quanto cada contador andou desde o tick anterior.
	 */
	private static void contarExercicio(ServerPlayer player) {
		ServerStatsCounter stats = player.getStats();
		int corridos = stats.getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM));
		int nadados = stats.getValue(Stats.CUSTOM.get(Stats.SWIM_ONE_CM));
		int pulos = stats.getValue(Stats.CUSTOM.get(Stats.JUMP));

		Exercicio antes = player.getAttached(EXERCICIO);
		if (antes == null) {
			// Primeira vez desde que entrou: só anota os números de agora.
			player.setAttached(EXERCICIO, new Exercicio(corridos, nadados, pulos, 0, 0));
			return;
		}

		double corrida = (corridos - antes.cmCorridos()) * QUEIMA_POR_CM_CORRIDO;
		// "Treino" é o exercício feito numa máquina. Além de queimar peso, ele dá saúde.
		double treino = player.isSprinting() && EsteiraBlock.estaNaEsteira(player) ? QUEIMA_POR_TICK_NA_ESTEIRA : 0;
		// getItemBySlot(FEET) = o que está nos pés. "is" compara com um item, como um ===.
		if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.TENIS_DE_CORRIDA)) {
			corrida *= BONUS_DO_TENIS;
			treino *= BONUS_DO_TENIS;
		}
		if (treino > 0) {
			// O jogo cobra fome por distância, e na esteira ninguém sai do lugar: cobramos nós.
			// Sem o bônus do tênis: com ele se queima mais pelo mesmo cansaço.
			Treino.gastarFome(player, (float) (QUEIMA_POR_TICK_NA_ESTEIRA * Treino.FOME_POR_PESO));
		}

		double queima = antes.queimaAcumulada()
				+ corrida
				+ treino
				+ (nadados - antes.cmNadados()) * QUEIMA_POR_CM_NADADO
				+ (pulos - antes.pulos()) * QUEIMA_POR_PULO;
		double treinoAcumulado = antes.treinoAcumulado() + treino;
		if (treino > 0) {
			player.setAttached(CM_NA_ESTEIRA, player.getAttachedOrElse(CM_NA_ESTEIRA, 0) + CM_POR_TICK_NA_ESTEIRA);
		}
		if (player.tickCount % 100 == 0 && corridos + player.getAttachedOrElse(CM_NA_ESTEIRA, 0) >= CM_DA_MARATONA) {
			Conquistas.dar(player, "maratonista");
		}
		if (treino > 0 && player.tickCount % 100 == 0) {
			Treino.verificarRatoDeAcademia(player); // a esteira pode ter sido o último aparelho que faltava
		}

		// Sem a maldição seguimos anotando os contadores (para não descontar tudo de uma vez quando ela
		// for ligada), mas jogamos fora o que foi queimado.
		if (!Maldicao.estaAmaldicoado(player)) {
			queima = 0;
			treinoAcumulado = 0;
		}
		if (queima >= QUEIMA_MINIMA_PARA_APLICAR) {
			somar(player, -queima);
			SaudeDoJogador.treinou(player, treinoAcumulado);
			queima = 0;
			treinoAcumulado = 0;
		}
		player.setAttached(EXERCICIO, new Exercicio(corridos, nadados, pulos, queima, treinoAcumulado));
	}
}
