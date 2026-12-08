package com.fernando.pacoca;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;

/**
 * O final (passo 9): ao chegar a 100% de saúde, a maldição quebra para aquele jogador.
 *
 *  - ele pode comer qualquer coisa de novo (Maldicao.estaAmaldicoado passa a ser falso para ele);
 *  - ganha a conquista "Vida Nova", que abre o último capítulo da lenda;
 *  - a Dona Benedita (e todo Doceiro perto dele) abre a Doceria Fit: passa a vender as receitas fit.
 */
public final class VidaNova {
	private VidaNova() {
	}

	/** Se o jogador já quebrou a maldição. Fica salvo para sempre. */
	public static final AttachmentType<Boolean> CURADO = AttachmentRegistry.create(PacocaMod.id("curado"),
			builder -> builder.persistent(Codec.BOOL).copyOnDeath());

	/** Os Doceiros que já abriram a Doceria Fit ganham esta marca, para não ganhar as trocas duas vezes. */
	private static final String TAG_DOCERIA_FIT = "pacoca.doceria_fit";
	/** A que distância do jogador curado os Doceiros "ficam sabendo" e abrem a Doceria Fit. */
	private static final double ALCANCE = 48;

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % 100 == 0 && curado(player)) {
					abrirDoceriasFitPerto(player);
				}
			}
		});
	}

	public static boolean curado(ServerPlayer player) {
		return player.getAttachedOrElse(CURADO, false);
	}

	/** Chamado pelo SaudeDoJogador quando o jogador chega a 100%. */
	public static void quebrarMaldicao(ServerPlayer player) {
		if (curado(player)) {
			return;
		}
		player.setAttached(CURADO, true);
		// A recompensa da conquista roda a função lenda/capitulo_6, que mostra o capítulo final.
		Conquistas.dar(player, "vida_nova");
		abrirDoceriasFitPerto(player);
	}

	private static void abrirDoceriasFitPerto(ServerPlayer player) {
		AABB area = player.getBoundingBox().inflate(ALCANCE);
		// getEntitiesOfClass(tipo, área, filtro): todos os aldeões na área que ainda não abriram a Doceria Fit.
		for (Villager aldeao : player.level().getEntitiesOfClass(Villager.class, area,
				v -> v.getVillagerData().profession().is(ModVillagers.DOCEIRO_KEY) && !v.entityTags().contains(TAG_DOCERIA_FIT))) {
			aldeao.addTag(TAG_DOCERIA_FIT);
			// O Villager não tem um método público para isso; o VillagerMixin acrescenta (veja a interface DoceriaFit).
			((DoceriaFit) aldeao).pacoca$abrirDoceriaFit(player.level());
			player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, aldeao.getX(), aldeao.getY() + 2, aldeao.getZ(), 10, 0.4, 0.3, 0.4, 0);
		}
	}
}
