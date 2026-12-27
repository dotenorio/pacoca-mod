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
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Enquanto um Doceiro zumbi está sendo curado (leva de 3 a 5 minutos), mostra no topo da tela quanto falta,
 * numa barra igual à dos chefões, e na primeira vez sugere o que fazer durante a espera.
 * Também ajuda quem erra a hora ou a distância de dar a maçã dourada.
 */
public final class TempoDaCura {
	private TempoDaCura() {
	}

	private static final String TAG_DEU_TAREFA = "pacoca.deu_tarefa_da_cura";
	private static final int ALCANCE = 64;
	private static final int TICKS_POR_SEGUNDO = 20;
	/** Com a maçã na mão e o Doceiro zumbi até esta distância, a pessoa quer dar a maçã, não comer. */
	private static final int PERTO_DA_CELA = 6;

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
		// Clicou nela com a maçã, mas a poção não pegou (ou já passou): no jogo normal, nada acontece e nada avisa.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player instanceof ServerPlayer serverPlayer && entity instanceof ZombieVillager zumbi && eDoceiro(zumbi)
					&& player.getItemInHand(hand).is(Items.GOLDEN_APPLE) && !zumbi.hasEffect(MobEffects.WEAKNESS)) {
				avisar(serverPlayer, "pacoca.cura.falta_pocao");
			}
			return InteractionResult.PASS; // PASS = "não mexi em nada, siga normalmente"
		});
		// Ao sair do mundo as barras velhas não valem mais nada.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> BARRAS.clear());
	}

	private static boolean eDoceiro(ZombieVillager zumbi) {
		return zumbi.isAlive() && zumbi.getVillagerData().profession().is(ModVillagers.DOCEIRO_KEY);
	}

	private static List<ZombieVillager> doceirosZumbisPerto(ServerPlayer player, int alcance) {
		return player.level().getEntitiesOfClass(ZombieVillager.class, player.getBoundingBox().inflate(alcance), TempoDaCura::eDoceiro);
	}

	/** Tem um Doceiro sendo curado perto deste jogador? O caderno usa para dizer o próximo passo. */
	static boolean curandoPerto(ServerPlayer player) {
		return doceirosZumbisPerto(player, ALCANCE).stream().anyMatch(ZombieVillager::isConverting);
	}

	/**
	 * Quem clica com a maçã um passo longe demais tenta COMER a maçã, e a maldição respondia "só doces!", como se
	 * a cura fosse proibida. Perto da cela, dizemos o que falta. Devolve true se avisou.
	 */
	static boolean explicouAMaca(ServerPlayer player, ItemStack stack) {
		if (!stack.is(Items.GOLDEN_APPLE)) {
			return false;
		}
		List<ZombieVillager> perto = doceirosZumbisPerto(player, PERTO_DA_CELA);
		if (perto.isEmpty()) {
			return false;
		}
		boolean pronta = perto.stream().anyMatch(zumbi -> zumbi.hasEffect(MobEffects.WEAKNESS));
		boolean curando = perto.stream().anyMatch(ZombieVillager::isConverting);
		avisar(player, curando ? "pacoca.cura.ja_comeu" : pronta ? "pacoca.cura.chegue_perto" : "pacoca.cura.falta_pocao");
		return true;
	}

	private static void avisar(ServerPlayer player, String chave) {
		player.sendOverlayMessage(Component.translatable(chave).withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	private static void atualizar(MinecraftServer server) {
		Map<ZombieVillager, Set<ServerPlayer>> quemVe = new HashMap<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			for (ZombieVillager zumbi : doceirosZumbisPerto(player, ALCANCE)) {
				if (zumbi.isConverting()) {
					quemVe.computeIfAbsent(zumbi, z -> new HashSet<>()).add(player);
				}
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
