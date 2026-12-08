package com.fernando.pacoca.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Testa o Mapa da Doceria: cria um mundo plano COM estruturas (vilas), entra nele e confere
 * se o jogador ganhou o mapa. Também tira um print do jogador segurando o mapa.
 */
public class MapaDaDoceriaTeste implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);

		// O mundo de teste padrão vem sem estruturas: ligamos para as vilas (e a Doceria) nascerem.
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(s -> s.setGenerateStructures(true)).create()) {
			TestServerContext server = world.getServer();
			// O mapa é o presente da maldição: ligamos a regra e ele chega no tick seguinte.
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");

			// Espera até 10 s pelo mapa.
			server.waitFor(s -> temMapa(s.getPlayerList().getPlayers().getFirst()), 200);

			String resumo = server.computeOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				ItemStack mapa = acharMapa(player);
				return "nome=" + mapa.get(DataComponents.ITEM_NAME) + " paçocas=" + player.getInventory().countItem(com.fernando.pacoca.ModItems.PACOCA);
			});
			System.out.println("[MapaDaDoceriaTeste] " + resumo);

			// O mapa é dado uma vez só (a marca no jogador impede um segundo): conferimos que só existe um.
			int mapas = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().countItem(Items.FILLED_MAP));
			if (mapas != 1) {
				throw new AssertionError("Esperava 1 mapa, achei " + mapas);
			}

			server.runCommand("time set noon");
			server.runCommand("tp @a ~ ~ ~ 0 45"); // olha para baixo, para o mapa ficar em destaque
			context.waitTicks(60); // tempo para o cliente receber o desenho do mapa
			// Ganhar as paçocas completa a conquista "Consiga uma paçoca", que abre o capítulo 1 da lenda.
			// Fechamos essa tela para o mapa aparecer no print.
			context.setScreen(() -> null);
			context.runOnClient(mc -> {
				// Os testes rodam um depois do outro no MESMO jogo aberto. Se um teste anterior escondeu o
				// HUD (F1), ele continua escondido aqui, e sem HUD o jogo também não desenha a mão nem o mapa.
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				// Seleciona na barra o slot onde o mapa caiu (é o item que aparece na mão).
				var inventario = mc.player.getInventory();
				for (int slot = 0; slot < 9; slot++) {
					if (inventario.getItem(slot).is(Items.FILLED_MAP)) {
						inventario.setSelectedSlot(slot);
					}
				}
			});
			// Trocar o item da mão tem uma animação (a mão desce e sobe). Esperamos ela terminar.
			context.waitTicks(40);
			context.runOnClient(mc -> {
				mc.gui.hud.getChat().clearMessages(false); // o chat cobriria o mapa
				mc.gui.toastManager().clear();             // e o aviso "Há novas receitas!" também
			});
			context.waitTicks(2);
			context.takeScreenshot("07-mapa-da-doceria");
		}
	}

	private static boolean temMapa(ServerPlayer player) {
		return !acharMapa(player).isEmpty();
	}

	private static ItemStack acharMapa(ServerPlayer player) {
		for (ItemStack stack : player.getInventory()) {
			if (stack.is(Items.FILLED_MAP)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}
}
