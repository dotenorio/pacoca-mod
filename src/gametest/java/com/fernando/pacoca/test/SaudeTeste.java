package com.fernando.pacoca.test;

import com.fernando.pacoca.ModBlocks;
import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PesoDoJogador;
import com.fernando.pacoca.SaudeDoJogador;
import com.fernando.pacoca.TituloDeSaude;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Testa o Nível de Saúde:
 *  - a Esteira só sai da bancada com o título Iniciante (20%);
 *  - comida fit dá saúde, e só dá para comer 3 por dia;
 *  - ao passar de 20% o jogador vira Iniciante.
 *  - o peso ideal só dá saúde no dia em que o jogador treinou.
 * Tira o print do HUD com as duas barras e o da comida fit.
 */
public class SaudeTeste implements FabricClientGameTest {

	/** Nesta versão os tapetes ficam numa coleção, um por cor: CARPET.black() é o tapete preto. */
	private static final Item TAPETE_PRETO = Items.CARPET.black();

	/** A receita da Esteira na bancada 3x3 (null = casinha vazia). */
	private static final Item[] RECEITA_DA_ESTEIRA = {
			Items.IRON_INGOT, null, Items.IRON_INGOT,
			TAPETE_PRETO, TAPETE_PRETO, TAPETE_PRETO,
			Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT};

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");
			server.runCommand("tp @a 0.5 -60 0.5 0 -10");
			server.runOnServer(s -> jogador(s).getFoodData().setFoodLevel(6)); // com fome, para poder comer
			context.waitTicks(5);

			verdade(server, "começa como Formiguinha", s -> SaudeDoJogador.titulo(jogador(s)) == TituloDeSaude.FORMIGUINHA);
			verdade(server, "Formiguinha não fabrica a Esteira", s -> fabricar(s, RECEITA_DA_ESTEIRA).isEmpty());

			// Um minuto no peso ideal sem treinar: nada. Depois de um treino, o minuto seguinte dá +0,5%.
			server.runOnServer(s -> PesoDoJogador.set(jogador(s), 50));
			context.waitTicks(1220);
			verdade(server, "peso ideal sem treino não dá saúde", s -> SaudeDoJogador.get(jogador(s)) == 0);
			server.runOnServer(s -> SaudeDoJogador.treinou(jogador(s), 0.02));
			context.waitTicks(1220);
			verdade(server, "no dia do treino o peso ideal dá saúde", s -> SaudeDoJogador.get(jogador(s)) >= 0.5);
			server.runOnServer(s -> jogador(s).getFoodData().setFoodLevel(6));

			// 19% + uma Paçoca Fit (+1) = 20%: vira Iniciante.
			server.runOnServer(s -> SaudeDoJogador.set(jogador(s), 19));
			comer(server, ModItems.PACOCA_FIT);
			verdade(server, "a Paçoca Fit leva a 20%", s -> Math.abs(SaudeDoJogador.get(jogador(s)) - 20) < 0.001);
			verdade(server, "com 20% vira Iniciante", s -> SaudeDoJogador.titulo(jogador(s)) == TituloDeSaude.INICIANTE);
			verdade(server, "Iniciante fabrica a Esteira", s -> fabricar(s, RECEITA_DA_ESTEIRA).is(ModBlocks.ESTEIRA.asItem()));

			// Print 15: o HUD com a barra de saúde (20%) em cima da de peso, e o aviso do título novo.
			context.waitTicks(5);
			limparChat(context);
			context.takeScreenshot("15-saude-iniciante");

			// Mais duas comidas fit (3 no dia) e a quarta é recusada.
			comer(server, ModItems.SALADA_DE_FRUTAS);
			comer(server, ModItems.TAPIOCA);
			verdade(server, "salada e tapioca dão +3", s -> Math.abs(SaudeDoJogador.get(jogador(s)) - 23) < 0.001);
			// Com fome de novo: de barriga cheia o próprio jogo já recusaria a tapioca, e o teste não provaria nada.
			server.runOnServer(s -> jogador(s).getFoodData().setFoodLevel(6));
			verdade(server, "a 4ª comida fit do dia é recusada", s -> !tentaComer(jogador(s), ModItems.TAPIOCA));
			server.runCommand("time add 24000"); // o dia seguinte
			context.waitTicks(2);
			verdade(server, "no dia seguinte pode de novo", s -> tentaComer(jogador(s), ModItems.TAPIOCA));

			// Print 16: a comida fit numa parede de Bloco de Paçoca.
			server.runCommand("fill -2 -60 4 2 -58 4 pacoca:pacoca_block");
			String[] itens = {"pacoca:pacoca_fit", "pacoca:salada_de_frutas", "pacoca:tapioca"};
			for (int i = 0; i < itens.length; i++) {
				server.runCommand("summon item_frame " + (-1 + i) + " -59 3 {Facing:2b,Fixed:1b,Item:{id:\"" + itens[i] + "\",count:1}}");
			}
			server.runCommand("tp @a 0 -60 0.5");
			context.waitTicks(10);
			context.getInput().lookAt(new BlockPos(0, -59, 3));
			context.runOnClient(mc -> mc.gui.hud.toggle()); // esconde o HUD
			context.waitTicks(20);
			limparChat(context);
			context.takeScreenshot("16-comida-fit");
			context.runOnClient(mc -> mc.gui.hud.toggle()); // e devolve
		}
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/**
	 * Monta uma bancada "invisível" (um CraftingMenu só no servidor), põe os itens na grade e devolve
	 * o que apareceu na casinha de resultado. Pôr um item na grade faz o jogo recalcular o resultado,
	 * passando pelo CraftingMenuMixin, igualzinho a quando o jogador arrasta itens na bancada.
	 */
	private static ItemStack fabricar(MinecraftServer server, Item... grade) {
		ServerPlayer player = jogador(server);
		CraftingMenu bancada = new CraftingMenu(77, player.getInventory(), ContainerLevelAccess.create(player.level(), player.blockPosition()));
		for (int i = 0; i < grade.length; i++) {
			if (grade[i] != null) {
				bancada.getSlot(1 + i).set(new ItemStack(grade[i])); // casinha 0 é o resultado; 1 a 9 são a grade
			}
		}
		return bancada.getSlot(0).getItem().copy();
	}

	/** Põe o item na mão e aperta "usar". Devolve se o jogador começou a comer (e para de comer). */
	private static boolean tentaComer(ServerPlayer player, Item comida) {
		ItemStack stack = new ItemStack(comida);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		InteractionResult resultado = stack.use(player.level(), player, InteractionHand.MAIN_HAND);
		boolean comecou = resultado != InteractionResult.FAIL && player.isUsingItem();
		player.stopUsingItem();
		return comecou;
	}

	/** Começa a comer (passando pela maldição) e já termina a mordida. */
	private static void comer(TestServerContext server, Item comida) {
		server.runOnServer(s -> {
			ServerPlayer player = jogador(s);
			if (!tentaComer(player, comida)) {
				throw new AssertionError("A maldição não deixou comer " + comida);
			}
			new ItemStack(comida).finishUsingItem(player.level(), player);
		});
	}

	private static void verdade(TestServerContext server, String oQue, java.util.function.Predicate<MinecraftServer> teste) {
		if (!server.computeOnServer(teste::test)) {
			throw new AssertionError("Falhou: " + oQue);
		}
		System.out.println("[SaudeTeste] ok: " + oQue);
	}

	private static void limparChat(ClientGameTestContext context) {
		context.setScreen(() -> null);
		context.runOnClient(mc -> {
			mc.gui.hud.getChat().clearMessages(false);
			mc.gui.toastManager().clear();
		});
		context.waitTicks(3);
	}
}
