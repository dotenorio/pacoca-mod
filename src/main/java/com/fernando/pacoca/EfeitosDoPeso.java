package com.fernando.pacoca;

import java.util.List;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;

/**
 * O que cada faixa de peso faz com o jogador (passo 3 da Maldição do Açúcar).
 *
 * | Faixa          | Efeito                                                       |
 * |----------------|--------------------------------------------------------------|
 * | Abaixo do peso | 3 corações a menos e bate mais fraco                         |
 * | Leve           | nada                                                         |
 * | Peso ideal     | um pouco mais rápido e mais forte, e regenera sozinho        |
 * | Acima do peso  | mais lento e pula mais baixo                                 |
 * | Muito acima    | bem mais lento, cansa rápido e quebra vidro e gelo ao cair   |
 *
 * Em vez de poções (Lentidão, Fraqueza...), usamos "modificadores de atributo": é o mesmo mecanismo
 * que as armaduras e as poções usam por baixo, só que sem ícone, sem partículas e sem o leite apagar.
 * O jogador fica sabendo da mudança pela barra (que muda de cor) e por uma mensagem acima da barra de itens.
 */
public final class EfeitosDoPeso {
	private EfeitosDoPeso() {
	}

	/**
	 * Um modificador: em qual atributo, quanto e de que jeito.
	 * ADD_VALUE soma (+2 de vida); ADD_MULTIPLIED_TOTAL multiplica no fim (-0,15 = 15% mais lento).
	 */
	private record Modificador(Holder<Attribute> atributo, double valor, Operation operacao) {
	}

	/** Um só ID para todos os nossos modificadores: cada atributo guarda no máximo um com este nome. */
	private static final Identifier ID_MODIFICADOR = PacocaMod.id("peso");

	/** Todos os atributos que alguma faixa mexe. Ao trocar de faixa, limpamos todos e aplicamos os da faixa nova. */
	private static final List<Holder<Attribute>> ATRIBUTOS = List.of(
			Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH);

	/** "switch" com setas devolve um valor, como um objeto de lookup { [faixa]: [...] } no TS. */
	private static List<Modificador> modificadoresDa(FaixaDePeso faixa) {
		return switch (faixa) {
			case ABAIXO_DO_PESO -> List.of(
					new Modificador(Attributes.MAX_HEALTH, -6, Operation.ADD_VALUE),      // 3 corações a menos
					new Modificador(Attributes.ATTACK_DAMAGE, -2, Operation.ADD_VALUE));  // Fraqueza
			case LEVE -> List.of();
			case PESO_IDEAL -> List.of(
					new Modificador(Attributes.MOVEMENT_SPEED, 0.10, Operation.ADD_MULTIPLIED_TOTAL), // 10% mais rápido
					new Modificador(Attributes.ATTACK_DAMAGE, 1, Operation.ADD_VALUE));               // meio coração a mais por golpe
			case ACIMA_DO_PESO -> List.of(
					new Modificador(Attributes.MOVEMENT_SPEED, -0.15, Operation.ADD_MULTIPLIED_TOTAL), // igual a Lentidão I
					new Modificador(Attributes.JUMP_STRENGTH, -0.05, Operation.ADD_MULTIPLIED_TOTAL));
			case MUITO_ACIMA -> List.of(
					new Modificador(Attributes.MOVEMENT_SPEED, -0.30, Operation.ADD_MULTIPLIED_TOTAL), // igual a Lentidão II
					// -8% ainda deixa subir um bloco pulando (por pouco). Mais que isso e o jogador ficaria preso.
					new Modificador(Attributes.JUMP_STRENGTH, -0.08, Operation.ADD_MULTIPLIED_TOTAL));
		};
	}

	/** Peso ideal: cura meio coração a cada 4 segundos, se não estiver com fome. */
	private static final int TICKS_ENTRE_CURAS = 80;
	private static final int FOME_MINIMA_PARA_CURAR = 7;

	/** Muito acima: correr e nadar gastam fome extra (o correr normal já gasta ~0,03 por tick). */
	private static final float CANSACO_EXTRA_POR_TICK = 0.03f;

	/** Muito acima: cair desta altura (ou mais) em cima de um bloco frágil quebra o bloco. Pulo normal não conta. */
	public static final double QUEDA_QUE_QUEBRA = 2.0;

	/** Os blocos frágeis ficam numa tag (data/pacoca/tags/block/quebra_com_peso.json), fácil de mudar sem mexer no código. */
	public static final TagKey<Block> QUEBRA_COM_PESO = TagKey.create(Registries.BLOCK, PacocaMod.id("quebra_com_peso"));

	/**
	 * A última faixa aplicada em cada jogador. Fica só na memória: quando o jogador entra no mundo
	 * ou renasce, a entidade é nova, o valor começa null e os modificadores são aplicados de novo.
	 */
	private static final AttachmentType<FaixaDePeso> FAIXA_APLICADA = AttachmentRegistry.create(PacocaMod.id("faixa_aplicada"));

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tick(player);
			}
		});
	}

	private static void tick(ServerPlayer player) {
		boolean amaldicoado = Maldicao.estaAmaldicoado(player);
		// Sem a maldição, contamos como "Leve", a faixa que não muda nada.
		FaixaDePeso faixa = amaldicoado ? FaixaDePeso.de(PesoDoJogador.get(player)) : FaixaDePeso.LEVE;
		FaixaDePeso antes = player.getAttached(FAIXA_APLICADA);

		if (faixa != antes) {
			aplicarModificadores(player, faixa);
			player.setAttached(FAIXA_APLICADA, faixa);
			// Avisa só quando muda de verdade (não na hora de entrar no mundo) e só com a maldição.
			if (antes != null && amaldicoado) {
				avisar(player, faixa);
			}
		}

		if (!amaldicoado || !player.isAlive()) {
			return;
		}
		if (faixa == FaixaDePeso.PESO_IDEAL && player.tickCount % TICKS_ENTRE_CURAS == 0
				&& player.getHealth() < player.getMaxHealth()
				&& player.getFoodData().getFoodLevel() >= FOME_MINIMA_PARA_CURAR) {
			player.heal(1);
		}
		if (faixa == FaixaDePeso.MUITO_ACIMA && (player.isSprinting() || player.isSwimming())) {
			player.causeFoodExhaustion(CANSACO_EXTRA_POR_TICK);
		}
	}

	private static void aplicarModificadores(ServerPlayer player, FaixaDePeso faixa) {
		for (Holder<Attribute> atributo : ATRIBUTOS) {
			AttributeInstance instancia = player.getAttribute(atributo);
			if (instancia != null) {
				instancia.removeModifier(ID_MODIFICADOR);
			}
		}
		for (Modificador mod : modificadoresDa(faixa)) {
			AttributeInstance instancia = player.getAttribute(mod.atributo());
			if (instancia != null) {
				// "Transient" = não vai para o save. Não precisa: recalculamos sempre que o jogador entra.
				instancia.addOrUpdateTransientModifier(new AttributeModifier(ID_MODIFICADOR, mod.valor(), mod.operacao()));
			}
		}
		// Se a vida máxima caiu para 14, quem tinha 20 de vida fica com 14.
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	/** Mensagem acima da barra de itens, ex.: "Acima do peso: mais lento e pula mais baixo". */
	private static void avisar(ServerPlayer player, FaixaDePeso faixa) {
		player.sendOverlayMessage(Component.translatable("pacoca.peso.mudou",
				Component.translatable(faixa.chaveDoNome()).withStyle(faixa.corDoTexto),
				Component.translatable(faixa.chaveDoEfeito())));
	}

	/**
	 * Chamado pelo LivingEntityMixin quando um jogador cai no chão. Se ele está muito acima do peso
	 * e caiu de pelo menos 2 blocos em cima de vidro, gelo e afins, o bloco quebra.
	 */
	public static void caiu(ServerPlayer player, double alturaDaQueda) {
		if (alturaDaQueda < QUEDA_QUE_QUEBRA || !Maldicao.estaAmaldicoado(player) || FaixaDePeso.de(PesoDoJogador.get(player)) != FaixaDePeso.MUITO_ACIMA) {
			return;
		}
		ServerLevel level = player.level();
		BlockPos embaixo = player.getOnPos(); // o bloco em que os pés estão apoiados
		if (level.getBlockState(embaixo).is(QUEBRA_COM_PESO)) {
			level.destroyBlock(embaixo, true, player); // true = solta o item, como se tivesse quebrado na mão
		}
	}
}
