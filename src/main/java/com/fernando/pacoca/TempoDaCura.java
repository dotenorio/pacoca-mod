package com.fernando.pacoca;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.fernando.pacoca.mixin.ZombieVillagerAccessor;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;

/**
 * Enquanto um Doceiro zumbi está sendo curado (leva de 3 a 5 minutos), mostra no topo da tela quanto falta,
 * numa barra igual à dos chefões, e na primeira vez sugere o que fazer durante a espera.
 */
public final class TempoDaCura {
	private TempoDaCura() {
	}

	private static final String TAG_DEU_TAREFA = "pacoca.deu_tarefa_da_cura";
	private static final int ALCANCE = 64;
	private static final int TICKS_POR_SEGUNDO = 20;

	/** A barra e o tempo que faltava quando ela apareceu (para saber quanto dela encher). */
	private record Barra(ServerBossEvent evento, int total) {
	}

	/** Uma barra por zumbi, pelo UUID dele. */
	private static final Map<UUID, Barra> BARRAS = new HashMap<>();

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % TICKS_POR_SEGUNDO == 0) {
				atualizar(server);
			}
		});
		// Ao sair do mundo as barras velhas não valem mais nada.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> BARRAS.clear());
	}

	private static void atualizar(MinecraftServer server) {
		Map<ZombieVillager, Set<ServerPlayer>> quemVe = new HashMap<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			List<ZombieVillager> curando = player.level().getEntitiesOfClass(ZombieVillager.class, player.getBoundingBox().inflate(ALCANCE),
					zumbi -> zumbi.isAlive() && zumbi.isConverting() && zumbi.getVillagerData().profession().is(ModVillagers.DOCEIRO_KEY));
			for (ZombieVillager zumbi : curando) {
				quemVe.computeIfAbsent(zumbi, z -> new HashSet<>()).add(player);
			}
		}

		Set<UUID> vivas = new HashSet<>();
		quemVe.forEach((zumbi, jogadores) -> {
			vivas.add(zumbi.getUUID());
			mostrar(zumbi, jogadores);
		});
		// Curou, morreu ou todo mundo se afastou: a barra some.
		BARRAS.entrySet().removeIf(par -> {
			if (vivas.contains(par.getKey())) {
				return false;
			}
			par.getValue().evento().removeAllPlayers();
			return true;
		});
	}

	private static void mostrar(ZombieVillager zumbi, Set<ServerPlayer> jogadores) {
		int falta = Math.max(0, ((ZombieVillagerAccessor) zumbi).pacoca$ticksParaCurar());
		Barra barra = BARRAS.computeIfAbsent(zumbi.getUUID(), id -> new Barra(
				new ServerBossEvent(id, Component.empty(), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS), Math.max(1, falta)));

		int segundos = falta / TICKS_POR_SEGUNDO;
		barra.evento().setName(Component.translatable("pacoca.cura.barra", zumbi.getDisplayName(), "%d:%02d".formatted(segundos / 60, segundos % 60)));
		barra.evento().setProgress(Math.clamp(1 - (float) falta / barra.total(), 0f, 1f));

		for (ServerPlayer player : List.copyOf(barra.evento().getPlayers())) {
			if (!jogadores.contains(player)) {
				barra.evento().removePlayer(player);
			}
		}
		for (ServerPlayer player : jogadores) {
			barra.evento().addPlayer(player); // quem já está na barra não entra duas vezes
			if (player.addTag(TAG_DEU_TAREFA)) {
				player.sendSystemMessage(Component.translatable("pacoca.cura.tarefa").withStyle(ChatFormatting.YELLOW));
			}
		}
	}
}
