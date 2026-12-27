package com.fernando.pacoca;

import java.util.Set;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/**
 * A primeira vez que o jogador entra na Doceria: ganha a conquista "Cheirinho de Amendoim" e passa a
 * renascer ali. Só na primeira vez: se depois ele dormir em outra cama, vale a escolha dele.
 *
 * A Doceria também vira o início do mundo ("world spawn"). É para lá que o jogo manda quem morre e não tem mais
 * cama (quebrada ou bloqueada). Antes, essa pessoa voltava para onde o mundo começou, longe da vila.
 */
public final class EntradaNaDoceria {
	private EntradaNaDoceria() {
	}

	private static final String CONQUISTA = "cheirinho_de_amendoim";
	/** Marca salva no jogador: a Doceria dele já virou o início do mundo. */
	private static final String TAG_INICIO_DO_MUNDO = "pacoca.inicio_do_mundo_na_doceria";

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % 20 == 0 && player.isAlive() && !player.isSpectator() && !player.entityTags().contains(TAG_INICIO_DO_MUNDO)) {
					conferir(player);
				}
			}
		});
		// "voltouDoEnd": sair do End pelo portal também passa por aqui, mas aí ninguém morreu.
		ServerPlayerEvents.AFTER_RESPAWN.register((antigo, player, voltouDoEnd) -> {
			if (!voltouDoEnd && player.entityTags().contains(TAG_INICIO_DO_MUNDO) && player.getRespawnConfig() == null) {
				renascerDentroDeCasa(player);
			}
		});
	}

	/**
	 * Quem renasce sem cama cai num ponto sorteado perto do início do mundo, às vezes em cima do telhado.
	 * Levamos o jogador para dentro da casa e marcamos de novo o ponto de renascimento.
	 */
	private static void renascerDentroDeCasa(ServerPlayer player) {
		LevelData.RespawnData inicio = player.level().getServer().getRespawnData();
		ServerLevel level = player.level().getServer().getLevel(inicio.dimension());
		if (level == null) {
			return;
		}
		Vec3 lugar = Vec3.atBottomCenterOf(inicio.pos());
		if (!level.noCollision(player.getDimensions(Pose.STANDING).makeBoundingBox(lugar))) {
			return; // alguém construiu ali: fica onde o jogo pôs
		}
		player.teleportTo(level, lugar.x, lugar.y, lugar.z, Set.of(), inicio.yaw(), 0, true);
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(inicio, true), false);
	}

	private static void conferir(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}
		BlockPos onde = player.blockPosition();
		// Em que Vila Doceira o jogador está pisando, se estiver em alguma. É barato: o chunk já guarda isso.
		StructureStart vila = level.structureManager().getStructureWithPieceAt(onde, estrutura -> estrutura.is(VilaDoceira.VILA));
		if (!vila.isValid()) {
			return;
		}
		PoolElementStructurePiece doceria = VilaDoceira.acharDoceria(vila);
		if (doceria == null || !VilaDoceira.porDentro(doceria).isInside(onde)) {
			return;
		}
		boolean primeiraVez = !Conquistas.tem(player, CONQUISTA);
		Conquistas.dar(player, CONQUISTA);
		player.addTag(TAG_INICIO_DO_MUNDO);

		// Renasce no meio da casa, longe da cela. "true" = vale mesmo sem uma cama naquele lugar.
		BlockPos lugar = VilaDoceira.naPlanta(doceria, 3, 1, 4);
		LevelData.RespawnData aqui = LevelData.RespawnData.of(level.dimension(), lugar, player.getYRot(), 0);
		level.getServer().setRespawnData(aqui); // o mesmo que /setworldspawn
		if (!primeiraVez && player.getRespawnConfig() != null) {
			return; // mundo de antes desta mudança: não mexe na cama que o jogador escolheu
		}
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(aqui, true), false);
		player.sendSystemMessage(Component.translatable("pacoca.doceria.renasce_aqui").withStyle(ChatFormatting.LIGHT_PURPLE));
	}
}
