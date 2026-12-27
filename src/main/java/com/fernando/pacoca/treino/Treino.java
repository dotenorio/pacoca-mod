package com.fernando.pacoca.treino;

import java.util.HashMap;
import java.util.Map;

import com.fernando.pacoca.Conquistas;
import com.fernando.pacoca.Maldicao;
import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PacocaMod;
import com.fernando.pacoca.PesoDoJogador;
import com.fernando.pacoca.SaudeDoJogador;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Block;

/**
 * O coração do passo 7: o que acontece em CADA repetição, em qualquer aparelho.
 *
 *  - respeita o tempo mínimo entre repetições (não adianta clicar feito louco);
 *  - queima peso e dá saúde (só com a maldição);
 *  - gasta fome (é o que faz o jogador voltar a comer doce);
 *  - conta a repetição (para as conquistas e a Prova Híbrida);
 *  - toca um som, solta umas gotinhas de suor e mostra a contagem.
 *
 * Os acessórios ajudam: Strap (no inventário) +25% na academia, Cinto de Levantar (nas calças)
 * +25% no funcional, Garrafinha (na outra mão) metade da fome.
 */
public final class Treino {
	private Treino() {
	}

	private static final double BONUS_DO_STRAP = 1.25;
	private static final double BONUS_DO_CINTO = 1.25;
	private static final float FOME_COM_GARRAFINHA = 0.5f;
	/** Exaustão gasta para cada 1 de peso queimado treinando (4 de exaustão = 1 ponto de fome = meia coxinha). */
	public static final float FOME_POR_PESO = 4f;

	/**
	 * Quantas repetições o jogador já fez em cada aparelho, desde sempre: { "rack": 37, "supino": 12 }.
	 * Codec.unboundedMap salva um Map<String, Integer> como um objeto JSON. Fica salvo no jogador.
	 */
	private static final AttachmentType<Map<String, Integer>> REPETICOES = AttachmentRegistry.create(PacocaMod.id("repeticoes"),
			builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath());

	/** Em que tick foi a última repetição de cada aparelho (só na memória, para o tempo mínimo entre reps). */
	private static final AttachmentType<Map<String, Integer>> ULTIMA_REPETICAO = AttachmentRegistry.create(PacocaMod.id("ultima_repeticao"));

	/** O que o jogador estava fazendo no tick anterior, para perceber "levantou" (rack), "pousou" (caixa) e "apertou Espaço" (supino). */
	private record TickAnterior(boolean agachado, boolean noChao, boolean espaco) {
	}

	private static final AttachmentType<TickAnterior> TICK_ANTERIOR = AttachmentRegistry.create(PacocaMod.id("tick_anterior_do_treino"));

	public static void initialize() {
		Assento.initialize();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tickDosAparelhos(player);
			}
		});
	}

	/** Quantas repetições o jogador já fez neste aparelho. */
	public static int repeticoes(ServerPlayer player, Aparelho aparelho) {
		Map<String, Integer> todas = player.getAttached(REPETICOES);
		return todas == null ? 0 : todas.getOrDefault(aparelho.id(), 0);
	}

	/** Fome do treino, nos aparelhos e na esteira. A Garrafinha na outra mão corta pela metade. */
	public static void gastarFome(ServerPlayer player, float exaustao) {
		boolean garrafinha = player.getItemBySlot(EquipmentSlot.OFFHAND).is(ModItems.GARRAFINHA);
		player.causeFoodExhaustion(exaustao * (garrafinha ? FOME_COM_GARRAFINHA : 1f));
	}

	/**
	 * Faz uma repetição. Devolve false se ainda está cedo demais (tempo mínimo entre repetições).
	 * Quem chama: o AparelhoBlock (clique), o AparelhoItem (halteres/kettlebell) e o tick (rack e caixa).
	 */
	public static boolean repeticao(ServerPlayer player, Aparelho aparelho) {
		if (!player.isAlive()) {
			return false;
		}
		// getAttachedOrCreate(tipo, HashMap::new): pega o mapa, ou cria um vazio se ainda não existe (como "??=" no TS).
		Map<String, Integer> ultimas = player.getAttachedOrCreate(ULTIMA_REPETICAO, HashMap::new);
		Integer ultima = ultimas.get(aparelho.id());
		if (ultima != null && player.tickCount - ultima < aparelho.ticksEntreReps()) {
			return false;
		}
		ultimas.put(aparelho.id(), player.tickCount);

		// Conta. O mapa salvo é imutável (veio do disco), então copiamos, mudamos e guardamos a cópia.
		Map<String, Integer> todas = new HashMap<>(player.getAttachedOrElse(REPETICOES, Map.of()));
		int total = todas.merge(aparelho.id(), 1, Integer::sum); // merge = "soma 1 no que já tinha (ou começa em 1)"
		player.setAttached(REPETICOES, todas);

		// Peso e saúde: só com a maldição.
		if (Maldicao.estaAmaldicoado(player)) {
			double queima = aparelho.queima() * bonus(player, aparelho);
			PesoDoJogador.somar(player, -queima);
			SaudeDoJogador.treinou(player, queima);
		}
		gastarFome(player, aparelho.fome());
		RelogioEsportivo.esforco(player, aparelho.estilo() == Aparelho.Estilo.FUNCIONAL ? 6 : 4);

		// Som e suor. playSound(null, ...) = todo mundo por perto ouve.
		var som = aparelho.estilo() == Aparelho.Estilo.ACADEMIA ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.PLAYER_ATTACK_STRONG;
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), som, SoundSource.PLAYERS, 0.6f, 0.9f + player.getRandom().nextFloat() * 0.2f);
		player.level().sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 1.6, player.getZ(), 6, 0.25, 0.1, 0.25, 0.1);

		// A Prova Híbrida usa os aparelhos como estações; durante a prova, a mensagem é a dela.
		if (!ProvaHibrida.repeticao(player, aparelho) && !SaudeDoJogador.fracoDemais(player)) { // fraco: fica o aviso dele
			Component nome = Component.translatable(aparelho.chaveDoNome()).withStyle(ChatFormatting.GOLD);
			if (aparelho.contaDistancia()) {
				player.sendOverlayMessage(Component.translatable("pacoca.treino.distancia", nome, distancia(player, total * aparelho.metrosPorRep())));
			} else {
				player.sendOverlayMessage(Component.translatable(
						total == 1 ? "pacoca.treino.contagem.uma" : "pacoca.treino.contagem", nome, total));
			}
		}

		verificarConquistas(player, aparelho, total);
		return true;
	}

	/** "350 m" ou "1,24 km" (com vírgula para quem joga em português). */
	private static String distancia(ServerPlayer player, double metros) {
		if (metros < 1000) {
			return Math.round(metros) + " m";
		}
		String km = String.format(java.util.Locale.ROOT, "%.2f km", metros / 1000);
		return player.clientInformation().language().startsWith("pt") ? km.replace('.', ',') : km;
	}

	/** Mexe um braço (ou os dois), e todo mundo por perto vê. */
	static void mexerBracos(ServerPlayer player, boolean osDois) {
		player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		if (osDois) {
			player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, true);
		}
	}

	/** Os acessórios que fazem o treino render mais. */
	private static double bonus(ServerPlayer player, Aparelho aparelho) {
		if (aparelho.estilo() == Aparelho.Estilo.ACADEMIA && player.getInventory().contains(stack -> stack.is(ModItems.STRAP))) {
			return BONUS_DO_STRAP;
		}
		if (aparelho.estilo() == Aparelho.Estilo.FUNCIONAL && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.CINTO_DE_LEVANTAR)) {
			return BONUS_DO_CINTO;
		}
		return 1;
	}

	private static void verificarConquistas(ServerPlayer player, Aparelho aparelho, int total) {
		if (aparelho.estilo() == Aparelho.Estilo.ACADEMIA) {
			Conquistas.dar(player, "primeiro_treino");
		}
		// Uma meta por aparelho, no estilo do Dia de Perna.
		if (aparelho == Aparelhos.RACK && total >= 100) {
			Conquistas.dar(player, "dia_de_perna");
		}
		if (aparelho == Aparelhos.SUPINO && total >= 50) {
			Conquistas.dar(player, "segunda_dia_de_peito");
		}
		if (aparelho == Aparelhos.BARRA_FIXA && total >= 30) {
			Conquistas.dar(player, "costas_em_dia");
		}
		if (aparelho == Aparelhos.HALTERES && total >= 100) {
			Conquistas.dar(player, "biceps_de_respeito");
		}
		if (aparelho == Aparelhos.BICICLETA && total >= 200) { // 2 km
			Conquistas.dar(player, "volta_ao_mundo");
		}
		if (aparelho == Aparelhos.REMO && total >= 200) { // 1.000 m
			Conquistas.dar(player, "remador");
		}
		verificarRatoDeAcademia(player);
		// allMatch = "todos cumprem", como array.every() no JS.
		if (Aparelhos.TREINO_FUNCIONAL.stream().allMatch(a -> repeticoes(player, a) >= 10)) {
			Conquistas.dar(player, "funcional");
		}
	}

	/**
	 * Rato de Academia: pelo menos uma repetição em cada aparelho e um pouco de corrida na esteira.
	 * Também é chamado pelo PesoDoJogador, para o caso de a esteira ser o último que faltava.
	 */
	public static void verificarRatoDeAcademia(ServerPlayer player) {
		if (PesoDoJogador.correuNaEsteira(player) && Aparelhos.TODOS.stream().allMatch(a -> repeticoes(player, a) >= 1)) {
			Conquistas.dar(player, "rato_de_academia");
		}
	}

	/**
	 * Os aparelhos que não são de clique, olhados a cada tick:
	 *  - Rack: em pé DENTRO do rack, conta uma repetição cada vez que o jogador solta o Shift (levantou).
	 *  - Caixa de Salto: conta uma repetição no tick em que o jogador pousa em cima dela.
	 *  - Barra fixa: em pé entre as colunas, conta uma barra no tick em que ele sai do chão (pulou).
	 *  - Bicicleta e remo (sentado): enquanto segura W, conta distância.
	 *  - Supino (sentado): cada vez que aperta Espaço é uma repetição.
	 *  - Trenó: encostado atrás dele, olhando para ele e segurando W, empurra e conta distância.
	 * Nos que contam "enquanto segura", chamamos repeticao() todo tick: quem controla o ritmo é o tempo
	 * mínimo entre repetições (ticksEntreReps), como um throttle.
	 */
	private static void tickDosAparelhos(ServerPlayer player) {
		boolean agachado = player.isShiftKeyDown();
		boolean noChao = player.onGround();
		var comandos = player.getLastClientInput(); // as teclas que o jogador está segurando (W, Espaço...)
		boolean espaco = comandos.jump();
		TickAnterior antes = player.getAttached(TICK_ANTERIOR);
		player.setAttached(TICK_ANTERIOR, new TickAnterior(agachado, noChao, espaco));
		if (antes == null) {
			return;
		}

		Aparelho sentado = Assento.sentadoEm(player);
		if (sentado != null) {
			if (sentado.modo() == Aparelho.Modo.PEDALAR && comandos.forward() && repeticao(player, sentado) && sentado == Aparelhos.REMO) {
				mexerBracos(player, true); // cada remada puxa com os dois braços
			}
			if (sentado.modo() == Aparelho.Modo.SENTADO_EMPURRAR && espaco && !antes.espaco() && repeticao(player, sentado)) {
				mexerBracos(player, true);
			}
			return;
		}

		Aparelho dentro = aparelhoEm(player.level().getBlockState(player.blockPosition()).getBlock());
		if (antes.agachado() && !agachado && dentro == Aparelhos.RACK) {
			repeticao(player, Aparelhos.RACK);
		}
		if (antes.noChao() && !noChao && dentro == Aparelhos.BARRA_FIXA && repeticao(player, Aparelhos.BARRA_FIXA)) {
			mexerBracos(player, true);
		}
		if (!antes.noChao() && noChao && aparelhoEm(player.level().getBlockState(player.getOnPos()).getBlock()) == Aparelhos.CAIXA_DE_SALTO) {
			repeticao(player, Aparelhos.CAIXA_DE_SALTO);
		}
		if (comandos.forward() && noChao) {
			var naFrente = player.level().getBlockState(player.blockPosition().relative(player.getDirection()));
			if (aparelhoEm(naFrente.getBlock()) == Aparelhos.TRENO && repeticao(player, Aparelhos.TRENO)) {
				mexerBracos(player, true);
			}
		}
	}

	private static Aparelho aparelhoEm(Block block) {
		return block instanceof AparelhoBlock aparelhoBlock ? aparelhoBlock.aparelho() : null;
	}
}
