package com.fernando.pacoca.test;

import static com.fernando.pacoca.test.Ajudante.jogador;
import static com.fernando.pacoca.test.Ajudante.limparTela;
import static com.fernando.pacoca.test.Ajudante.temConquista;
import static com.fernando.pacoca.test.Ajudante.usarBloco;
import static com.fernando.pacoca.test.Ajudante.usarItem;

import com.fernando.pacoca.ModItems;
import com.fernando.pacoca.PesoDoJogador;
import com.fernando.pacoca.SaudeDoJogador;
import com.fernando.pacoca.treino.Aparelhos;
import com.fernando.pacoca.treino.Assento;
import com.fernando.pacoca.treino.Treino;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Testa a Academia e o Treino Funcional (passo 7):
 *  - o supino senta, cada Espaço conta, queima peso e dá saúde, respeitando o tempo entre repetições;
 *  - a bicicleta e o remo sentam e contam distância segurando W; a barra fixa conta os pulos;
 *  - o Strap faz a academia render 25% a mais;
 *  - o rack conta agachamentos de verdade (o robô aperta e solta o Shift);
 *  - a caixa de salto conta quando o jogador pousa em cima;
 *  - os halteres contam segurando o botão direito.
 * Prints: a academia, o funcional e o Relógio Esportivo.
 */
public class AcademiaTeste implements FabricClientGameTest {
	private static final String NOME = "AcademiaTeste";

	@Override
	public void runTest(ClientGameTestContext context) {
		Janela.ajustar(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule pacoca:maldicao_do_acucar true");
			server.runCommand("difficulty peaceful"); // sem monstros e sem perder vida de fome no meio do teste

			// A academia, em fila no z = 0, virada para o sul (para quem está olhando do z positivo).
			String[] academia = {"supino", "barra_fixa", "bicicleta", "remo", "rack"};
			for (int i = 0; i < academia.length; i++) {
				server.runCommand("setblock " + (i * 3) + " -60 0 pacoca:" + academia[i] + "[facing=south]");
			}
			// O funcional, em outra fila no z = 10.
			String[] funcional = {"caixa_de_salto", "corda_naval", "pneu", "treno", "portico_da_prova"};
			for (int i = 0; i < funcional.length; i++) {
				server.runCommand("setblock " + (i * 3) + " -60 10 pacoca:" + funcional[i] + "[facing=south]");
			}
			// O comando /pacoca precisa de um jogador: "execute as @a run" roda como se o jogador tivesse digitado.
			server.runCommand("execute as @a run pacoca peso 80");
			server.runCommand("execute as @a run pacoca saude 40");
			Ajudante.verdade(server, NOME, "o comando /pacoca mudou peso e saúde",
					s -> PesoDoJogador.get(jogador(s)) == 80 && SaudeDoJogador.get(jogador(s)) == 40);
			server.runCommand("tp @a 0.5 -60 2.5 180 20");
			context.waitTicks(5);

			// --- Supino: botão direito senta; cada Espaço é uma repetição, e um 2º Espaço logo em seguida não conta ---
			BlockPos supino = new BlockPos(0, -60, 0);
			server.runOnServer(s -> usarBloco(s, supino));
			context.waitTicks(5);
			Ajudante.verdade(server, NOME, "o supino sentou o jogador", s -> Assento.sentadoEm(jogador(s)) == Aparelhos.SUPINO);
			context.getInput().holdKeyFor(o -> o.keyJump, 3); // segura 3 ticks, como um toque rápido de verdade
			context.waitTicks(3);
			context.getInput().holdKeyFor(o -> o.keyJump, 3);
			context.waitTicks(3);
			Ajudante.verdade(server, NOME, "o supino contou 1 repetição (o 2º Espaço foi cedo demais)",
					s -> Treino.repeticoes(jogador(s), Aparelhos.SUPINO) == 1);
			Ajudante.verdade(server, NOME, "o supino queimou 0,15 de peso",
					s -> Math.abs(PesoDoJogador.get(jogador(s)) - 79.85) < 0.001);
			Ajudante.verdade(server, NOME, "o treino deu saúde", s -> SaudeDoJogador.get(jogador(s)) > 40);
			Ajudante.verdade(server, NOME, "ganhou a conquista Primeiro Treino", s -> temConquista(s, "primeiro_treino"));
			context.setScreen(() -> null); // a conquista pode abrir o capítulo da lenda

			// --- Com o Strap no inventário: 0,15 × 1,25 ---
			server.runOnServer(s -> jogador(s).getInventory().add(new ItemStack(ModItems.STRAP)));
			context.waitTicks(25);
			context.getInput().holdKeyFor(o -> o.keyJump, 3);
			context.waitTicks(3);
			Ajudante.verdade(server, NOME, "com o strap queimou 0,1875",
					s -> Math.abs(PesoDoJogador.get(jogador(s)) - (79.85 - 0.1875)) < 0.001);
			print(context, "24-supino-sentado");
			context.getInput().holdKeyFor(o -> o.keyShift, 3); // Shift levanta
			context.waitTicks(5);
			Ajudante.verdade(server, NOME, "Shift levantou do supino", s -> !jogador(s).isPassenger());
			emPeDepoisDe(context, server, "supino");

			// --- Bicicleta: senta e pedala (W) por 2,5 s: 2 trechos de 10 m ---
			server.runCommand("tp @a 6.5 -60 2.5 180 20");
			context.waitTicks(3);
			server.runOnServer(s -> usarBloco(s, new BlockPos(6, -60, 0)));
			context.waitTicks(3);
			Ajudante.verdade(server, NOME, "a bicicleta sentou o jogador", s -> Assento.sentadoEm(jogador(s)) == Aparelhos.BICICLETA);
			context.getInput().holdKeyFor(o -> o.keyUp, 50);
			Ajudante.verdade(server, NOME, "pedalou 20 a 30 m", s -> {
				int trechos = Treino.repeticoes(jogador(s), Aparelhos.BICICLETA);
				return trechos >= 2 && trechos <= 3;
			});
			print(context, "25-bicicleta");
			context.getInput().holdKeyFor(o -> o.keyShift, 3);
			context.waitTicks(5);
			emPeDepoisDe(context, server, "bicicleta");

			// --- Remo: senta e rema (W) ---
			server.runCommand("tp @a 9.5 -60 2.5 180 20");
			context.waitTicks(3);
			server.runOnServer(s -> usarBloco(s, new BlockPos(9, -60, 0)));
			context.waitTicks(3);
			context.getInput().holdKeyFor(o -> o.keyUp, 25);
			Ajudante.verdade(server, NOME, "remou", s -> Treino.repeticoes(jogador(s), Aparelhos.REMO) >= 1);
			print(context, "26-remo");
			context.getInput().holdKeyFor(o -> o.keyShift, 3);
			context.waitTicks(5);
			Ajudante.verdade(server, NOME, "o assento sumiu depois de levantar", s -> jogador(s).level()
					.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, jogador(s).getBoundingBox().inflate(20), e -> true).isEmpty());

			emPeDepoisDe(context, server, "remo");

			// --- Barra fixa: entre as colunas, 2 pulos = 2 barras ---
			server.runCommand("tp @a 3.5 -60 0.5 180 0");
			context.waitTicks(5);
			for (int i = 0; i < 2; i++) {
				context.getInput().holdKeyFor(o -> o.keyJump, 3);
				context.waitTicks(25);
			}
			Ajudante.verdade(server, NOME, "a barra fixa contou 2 barras", s -> Treino.repeticoes(jogador(s), Aparelhos.BARRA_FIXA) == 2);

			// --- Rack: o robô agacha e levanta 3 vezes, em pé dentro do rack ---
			server.runCommand("tp @a 12.5 -59.9 0.5 180 0");
			context.waitTicks(10);
			for (int i = 0; i < 3; i++) {
				context.getInput().holdKeyFor(o -> o.keyShift, 5);
				context.waitTicks(10);
			}
			Ajudante.verdade(server, NOME, "o rack contou 3 agachamentos", s -> Treino.repeticoes(jogador(s), Aparelhos.RACK) == 3);

			// --- Caixa de salto: cair em cima dela duas vezes ---
			for (int i = 0; i < 2; i++) {
				server.runCommand("tp @a 0.5 -58 10.5");
				context.waitTicks(25);
			}
			Ajudante.verdade(server, NOME, "a caixa contou 2 saltos", s -> Treino.repeticoes(jogador(s), Aparelhos.CAIXA_DE_SALTO) == 2);

			// --- Halteres: botão direito no ar ---
			server.runCommand("tp @a 6.5 -60 4.5 180 20");
			server.runOnServer(s -> jogador(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HALTERES)));
			context.getInput().holdKeyFor(o -> o.keyUse, 20); // segura o botão direito: o braço sobe e conta
			Ajudante.verdade(server, NOME, "os halteres contaram 1 repetição", s -> Treino.repeticoes(jogador(s), Aparelhos.HALTERES) == 1);

			// Print 17: a academia. Print 18: o funcional. HUD escondido para os aparelhos aparecerem inteiros.
			context.runOnClient(mc -> mc.gui.hud.toggle());
			// Câmera ao sul de cada fila, olhando para o norte (rotação 180), de onde se vê a frente dos aparelhos.
			server.runCommand("tp @a 6.5 -57.5 7.5 180 18");
			context.waitTicks(30);
			limparTela(context);
			context.takeScreenshot("17-academia");
			server.runCommand("tp @a 6.5 -57.5 17.5 180 18");
			context.waitTicks(30);
			limparTela(context);
			context.takeScreenshot("18-funcional");
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// Print 19: o Relógio Esportivo, depois de um pouco de corda naval (o coração acelera).
			server.runOnServer(s -> {
				jogador(s).getInventory().add(new ItemStack(ModItems.RELOGIO_ESPORTIVO));
				jogador(s).setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.CINTO_DE_LEVANTAR));
				jogador(s).setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.GARRAFINHA));
			});
			server.runCommand("tp @a 3.5 -60 12.5 180 30");
			BlockPos corda = new BlockPos(3, -60, 10);
			for (int i = 0; i < 12; i++) {
				server.runOnServer(s -> usarBloco(s, corda));
				context.waitTicks(7);
			}
			Ajudante.verdade(server, NOME, "a corda naval contou 12 repetições", s -> Treino.repeticoes(jogador(s), Aparelhos.CORDA_NAVAL) == 12);
			context.waitTicks(20);
			limparTela(context);
			context.takeScreenshot("19-relogio-e-corda-naval");
		}
	}

	/** Quem levanta fica em pé no piso, fora de qualquer bloco (antes, quem saía do remo afundava no chão). */
	private static void emPeDepoisDe(ClientGameTestContext context, TestServerContext server, String aparelho) {
		context.waitTicks(15);
		Ajudante.verdade(server, NOME, "levantar do aparelho deixa em pé no piso: " + aparelho, s -> Math.abs(jogador(s).getY() + 60) < 0.01
				&& jogador(s).onGround() && jogador(s).level().noCollision(jogador(s)));
	}

	/** Print do jogador no aparelho, com a câmera na frente dele (como apertar F5 duas vezes), sem HUD. */
	private static void print(ClientGameTestContext context, String nome) {
		context.runOnClient(mc -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
			mc.player.setXRot(0); // quem senta olha para baixo, e a câmera de frente segue o olhar
			mc.gui.hud.toggle();
		});
		context.waitTicks(5);
		limparTela(context);
		context.takeScreenshot(nome);
		context.runOnClient(mc -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			mc.gui.hud.toggle();
		});
	}
}
