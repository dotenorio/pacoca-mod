package com.fernando.pacoca;

import java.util.Optional;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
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
		// Optional é o "T | undefined" do Java: ifPresent só roda se achou.
		achar(player, capitulo).ifPresent(player::openDialog);
	}

	/** Em que capítulo a história deste jogador está. */
	public static int atual(ServerPlayer player) {
		if (Conquistas.tem(player, "vida_nova")) {
			return 6; // a maldição acabou
		}
		if (Conquistas.tem(player, "mestre_pacoqueiro")) {
			return 5; // comeu a Dourada: falta a saúde e a prova
		}
		if (Conquistas.tem(player, "doceiro_voltou")) {
			return 4; // negociar até a Mestre
		}
		return Conquistas.tem(player, "cura_doce") ? 3 : 2;
	}

	/** A janela deste capítulo. Diálogos ficam num "registro", como itens e blocos. */
	static Optional<Holder.Reference<Dialog>> achar(ServerPlayer player, int capitulo) {
		// O capítulo 5 tem duas versões: com a maldição ligada, a Paçoca Dourada ainda não é o fim.
		String versao = capitulo == 5 && Maldicao.estaAmaldicoado(player) ? "_amaldicoado" : "";
		ResourceKey<Dialog> chave = ResourceKey.create(Registries.DIALOG, PacocaMod.id("lenda/capitulo_" + capitulo + versao));
		return player.level().registryAccess().lookupOrThrow(Registries.DIALOG).get(chave);
	}
}
