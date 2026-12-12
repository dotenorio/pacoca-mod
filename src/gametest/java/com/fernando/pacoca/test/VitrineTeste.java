package com.fernando.pacoca.test;

import com.fernando.pacoca.ModVillagers;
import com.fernando.pacoca.PacocaMod;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;

/**
 * Testa o /pacoca vitrine: uma moldura para cada item do mod (mais o mapa), o Doceiro Mestre,
 * a Dona Benedita na Doceria e todas as conquistas marcadas. Tira um print de cima.
 */
public class VitrineTeste implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode creative @a");
			server.runCommand("execute as @p at @p rotated 180 0 run pacoca vitrine");
			context.waitTicks(10);
			context.setScreen(() -> null); // fecha o capítulo da lenda que as conquistas abrem
			context.waitTicks(5);

			int itensDoMod = server.computeOnServer(s -> (int) BuiltInRegistries.ITEM.stream()
					.filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(PacocaMod.MOD_ID)).count());
			verdade(server, "uma moldura por item, mais o mapa", s -> contar(s, ItemFrame.class) == itensDoMod + 1);
			verdade(server, "o Doceiro Mestre está lá", s -> jogador(s).level().getEntitiesOfClass(Villager.class, area(s),
					v -> v.getVillagerData().profession().is(ModVillagers.DOCEIRO_KEY) && v.getVillagerData().level() == 5).size() == 1);
			verdade(server, "a Dona Benedita está na Doceria", s -> contar(s, ZombieVillager.class) == 1);
			verdade(server, "todas as conquistas da lenda foram marcadas", VitrineTeste::todasAsConquistas);
			System.out.println("[VitrineTeste] academia: " + server.computeOnServer(VitrineTeste::ondeEstaoOsAparelhos));
			verdade(server, "a academia foi montada", s -> ondeEstaoOsAparelhos(s).split(";").length == 11);

			// Os acessórios explicam no tooltip onde usar e o que fazem.
			String dica = context.computeOnClient(mc -> new net.minecraft.world.item.ItemStack(com.fernando.pacoca.ModItems.GARRAFINHA)
					.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.NORMAL)
					.stream().map(net.minecraft.network.chat.Component::getString).toList().toString());
			System.out.println("[VitrineTeste] tooltip da garrafinha: " + dica);
			if (!dica.contains("metade da fome") && !dica.contains("half the hunger")) {
				throw new AssertionError("O tooltip da garrafinha devia explicar o uso: " + dica);
			}

			// Print: de cima, olhando o centro da vitrine.
			// Do alto, ao sul da academia, olhando para o norte: dá para ver os quatro lados da vitrine.
			server.runCommand("gamemode spectator @a"); // espectador fica parado no ar (no criativo ele cairia)
			server.runCommand("execute as @p at @p run tp @s ~2 ~16 ~22 180 38");
			context.waitTicks(60); // tempo para os chunks e as molduras aparecerem
			context.setScreen(() -> null);
			context.runOnClient(mc -> {
				mc.gui.hud.getChat().clearMessages(false);
				mc.gui.toastManager().clear();
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle(); // esconde a mão e a barra de itens (como apertar F1)
				}
			});
			context.waitTicks(5);
			context.takeScreenshot("23-vitrine");
			context.runOnClient(mc -> mc.gui.hud.toggle()); // devolve o HUD para os próximos testes
		}
	}

	private static ServerPlayer jogador(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static AABB area(MinecraftServer server) {
		return jogador(server).getBoundingBox().inflate(30);
	}

	private static int contar(MinecraftServer server, Class<? extends net.minecraft.world.entity.Entity> tipo) {
		return jogador(server).level().getEntitiesOfClass(tipo, area(server), e -> true).size();
	}

	/** Os blocos do mod na fileira da academia (7 blocos ao sul do jogador), separados por ";". */
	private static String ondeEstaoOsAparelhos(MinecraftServer server) {
		ServerPlayer player = jogador(server);
		StringBuilder texto = new StringBuilder();
		for (int dx = -20; dx <= 20; dx++) {
			var pos = player.blockPosition().offset(dx, 0, 7);
			var id = BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(pos).getBlock());
			if (id.getNamespace().equals(PacocaMod.MOD_ID)) {
				texto.append(id.getPath()).append(';');
			}
		}
		return texto.toString();
	}

	private static boolean todasAsConquistas(MinecraftServer server) {
		return server.getAdvancements().getAllAdvancements().stream()
				.filter(a -> a.id().getNamespace().equals(PacocaMod.MOD_ID) && a.id().getPath().startsWith("lenda/"))
				.allMatch(a -> jogador(server).getAdvancements().getOrStartProgress(a).isDone());
	}

	private static void verdade(TestServerContext server, String oQue, java.util.function.Predicate<MinecraftServer> teste) {
		if (!server.computeOnServer(teste::test)) {
			throw new AssertionError("Falhou: " + oQue);
		}
		System.out.println("[VitrineTeste] ok: " + oQue);
	}
}
