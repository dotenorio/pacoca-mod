package com.fernando.pacoca;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;

/**
 * Abre os capítulos da história (data/pacoca/dialog/lenda/capitulo_N.json).
 *
 * A recompensa da conquista não abre a janela na hora: ela só deixa um bilhete no jogador (a tag
 * "pacoca.capitulo_N"), e aqui esperamos ele fechar o baú ou a troca. Antes, o capítulo abria por cima da
 * troca com a paçoca ainda presa no mouse, e o clique no botão do capítulo jogava a paçoca no chão.
 */
public final class Capitulos {
	private Capitulos() {
	}

	private static final String TAG = "pacoca.capitulo_";
	private static final int QUANTOS = 6;

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				// Sem baú, bancada ou troca aberta, o "menu" do jogador é o do próprio inventário.
				if (player.containerMenu == player.inventoryMenu) {
					abrirPendente(player);
				}
			}
		});
	}

	private static void abrirPendente(ServerPlayer player) {
		int capitulo = 0;
		for (int n = 1; n <= QUANTOS; n++) {
			if (player.removeTag(TAG + n)) { // removeTag devolve true se a tag estava lá
				capitulo = n; // com mais de um na fila, fica o mais novo
			}
		}
		if (capitulo > 0) {
			abrir(player, capitulo);
		}
	}

	public static void abrir(ServerPlayer player, int capitulo) {
		// Diálogos ficam num "registro", como itens e blocos.
		// O capítulo 5 tem duas versões: com a maldição ligada, a Paçoca Dourada ainda não é o fim.
		String versao = capitulo == 5 && Maldicao.estaAmaldicoado(player) ? "_amaldicoado" : "";
		ResourceKey<Dialog> chave = ResourceKey.create(Registries.DIALOG, PacocaMod.id("lenda/capitulo_" + capitulo + versao));
		// Optional é o "T | undefined" do Java: ifPresent só roda se achou.
		player.level().registryAccess().lookupOrThrow(Registries.DIALOG).get(chave).ifPresent(player::openDialog);
	}
}
