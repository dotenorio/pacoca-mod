package com.fernando.pacoca;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.LevelData;

/**
 * A primeira vez que o jogador entra na Doceria: ganha a conquista "Cheirinho de Amendoim" e passa a
 * renascer ali. Só na primeira vez: se depois ele dormir em outra cama, vale a escolha dele.
 */
public final class EntradaNaDoceria {
	private EntradaNaDoceria() {
	}

	private static final String CONQUISTA = "cheirinho_de_amendoim";

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % 20 == 0 && player.isAlive() && !player.isSpectator() && !Conquistas.tem(player, CONQUISTA)) {
					conferir(player);
				}
			}
		});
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
		Conquistas.dar(player, CONQUISTA);

		// Renasce no meio da casa, longe da cela. "true" = vale mesmo sem uma cama naquele lugar.
		BlockPos lugar = VilaDoceira.naPlanta(doceria, 3, 1, 4);
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(
				LevelData.RespawnData.of(level.dimension(), lugar, player.getYRot(), 0), true), false);
		player.sendSystemMessage(Component.translatable("pacoca.doceria.renasce_aqui").withStyle(ChatFormatting.LIGHT_PURPLE));
	}
}
