package com.fernando.pacoca.treino;

import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PacocaMod;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Os batimentos do Relógio Esportivo. O coração dispara com o treino e volta ao normal
 * (70 bpm) devagar quando você para. Só quem tem o relógio no inventário vê (o HUD fica no cliente,
 * na classe client.RelogioHud).
 */
public final class RelogioEsportivo {
	private RelogioEsportivo() {
	}

	public static final int REPOUSO = 70;
	private static final int MAXIMO = 190;

	/** Os batimentos que o cliente mostra. Sincronizado só com o dono, e só atualizado uma vez por segundo. */
	public static final AttachmentType<Integer> BATIMENTOS = AttachmentRegistry.create(PacocaMod.id("batimentos"), builder -> builder
			.initializer(() -> REPOUSO)
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	/** O "cansaço" acumulado, que vira batimentos. Só na memória do servidor. */
	private static final AttachmentType<Double> ESFORCO = AttachmentRegistry.create(PacocaMod.id("esforco"));

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.isSprinting() || player.isSwimming()) {
					esforco(player, 0.15);
				}
				if (player.tickCount % 20 == 0) {
					atualizar(player);
				}
			}
		});
	}

	/** Soma esforço (chamado a cada repetição e enquanto o jogador corre). */
	public static void esforco(ServerPlayer player, double quanto) {
		player.setAttached(ESFORCO, player.getAttachedOrElse(ESFORCO, 0.0) + quanto);
	}

	public static boolean temRelogio(Player player) {
		return player.getInventory().contains(stack -> stack.is(ModItems.RELOGIO_ESPORTIVO));
	}

	public static int batimentos(Player player) {
		return player.getAttachedOrElse(BATIMENTOS, REPOUSO);
	}

	private static void atualizar(ServerPlayer player) {
		double esforco = player.getAttachedOrElse(ESFORCO, 0.0) * 0.85; // a cada segundo, 15% do cansaço passa
		player.setAttached(ESFORCO, esforco);
		int bpm = (int) Math.min(MAXIMO, REPOUSO + Math.round(esforco * 1.2));
		// Só manda para o cliente quem tem o relógio, e só quando o número muda.
		if (temRelogio(player) && bpm != batimentos(player)) {
			player.setAttached(BATIMENTOS, bpm);
		}
	}
}
