package com.fernando.pacoca;

import net.minecraft.commands.arguments.DoubleArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.List;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Comandos para testar a Maldição do Açúcar sem precisar treinar horas (só para quem pode usar cheats):
 *
 *   /pacoca peso 85     → muda o seu peso
 *   /pacoca saude 60    → muda a sua saúde (sem a Prova Híbrida, para em 99%)
 *   /pacoca academia    → monta todos os aparelhos em fila na sua frente e te dá os acessórios
 *   /pacoca vitrine     → monta um mapa com tudo do mod e marca todas as conquistas (ver Vitrine)
 *
 * Os comandos do Minecraft são montados como uma árvore (biblioteca Brigadier): literal("pacoca") é a
 * palavra fixa, argument("valor", ...) é o número que o jogador digita, e executes(...) é o que roda.
 */
public final class ComandosDaMaldicao {
	private ComandosDaMaldicao() {
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, contexto, ambiente) -> dispatcher.register(
				Commands.literal("pacoca")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)) // o mesmo nível do /gamerule
						.then(Commands.literal("peso")
								.then(Commands.argument("valor", DoubleArgument.doubleArg(0, 100))
										.executes(ComandosDaMaldicao::mudarPeso)))
						.then(Commands.literal("saude")
								.then(Commands.argument("valor", DoubleArgument.doubleArg(0, 100))
										.executes(ComandosDaMaldicao::mudarSaude)))
						.then(Commands.literal("academia")
								.executes(ComandosDaMaldicao::montarAcademia))
						.then(Commands.literal("vitrine")
								.executes(Vitrine::montar))));
	}

	// "throws CommandSyntaxException": getPlayerOrException pode falhar (ex.: comando rodado pelo console).
	private static int mudarPeso(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		PesoDoJogador.set(player, DoubleArgument.getDouble(ctx, "valor"));
		ctx.getSource().sendSuccess(() -> Component.translatable("pacoca.comando.peso", Math.round(PesoDoJogador.get(player))), false);
		return 1; // comandos devolvem um número ("quantas coisas deram certo")
	}

	private static int mudarSaude(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		SaudeDoJogador.set(player, DoubleArgument.getDouble(ctx, "valor"));
		ctx.getSource().sendSuccess(() -> Component.translatable("pacoca.comando.saude", (int) SaudeDoJogador.get(player)), false);
		return 1;
	}

	/** Os aparelhos, na ordem da fila (da esquerda para a direita de quem olha). */
	private static final List<Block> APARELHOS = List.of(
			ModBlocks.ESTEIRA, ModBlocks.SUPINO, ModBlocks.BARRA_FIXA, ModBlocks.BICICLETA, ModBlocks.REMO,
			ModBlocks.RACK, ModBlocks.CAIXA_DE_SALTO, ModBlocks.CORDA_NAVAL, ModBlocks.PNEU, ModBlocks.TRENO,
			ModBlocks.PORTICO_DA_PROVA);

	/** Os acessórios e pesos de mão, que vão para o inventário. */
	private static final List<Item> ACESSORIOS = List.of(
			ModItems.HALTERES, ModItems.KETTLEBELL, ModItems.GARRAFINHA, ModItems.STRAP,
			ModItems.RELOGIO_ESPORTIVO, ModItems.TENIS_DE_CORRIDA, ModItems.CINTO_DE_LEVANTAR);

	private static final int ESPACO = 3; // blocos entre um aparelho e outro
	private static final int DISTANCIA = 4; // quantos blocos à frente do jogador fica a fila

	private static int montarAcademia(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		Direction frente = player.getDirection(); // para onde o jogador está olhando
		montarFila(player.level(), player.blockPosition().relative(frente, DISTANCIA), frente);
		for (Item item : ACESSORIOS) {
			player.getInventory().add(new ItemStack(item));
		}

		// Lista os nomes na ordem da fila, separados por vírgula (como array.join(", ") no TS).
		Component nomes = ComponentUtils.formatList(APARELHOS, Block::getName);
		ctx.getSource().sendSuccess(() -> Component.translatable("pacoca.comando.academia", nomes), false);
		if (!Maldicao.estaAmaldicoado(player)) {
			ctx.getSource().sendSuccess(() -> Component.translatable("pacoca.comando.academia.sem_maldicao"), false);
		}
		return APARELHOS.size();
	}

	/**
	 * Põe os aparelhos em fila, centrada em "centro". "frente" é para onde quem olha a fila está virado:
	 * a fila corre da esquerda para a direita dessa pessoa, e os aparelhos ficam virados para ela.
	 * Também usado pela Vitrine.
	 */
	static void montarFila(ServerLevel level, BlockPos centro, Direction frente) {
		Direction direita = frente.getClockWise();
		for (int i = 0; i < APARELHOS.size(); i++) {
			int deslocamento = (i - APARELHOS.size() / 2) * ESPACO;
			BlockPos pos = centro.relative(direita, deslocamento);
			// Limpa o espaço (3 de altura) para o aparelho não nascer dentro de um bloco.
			for (int y = 0; y < 3; y++) {
				level.setBlockAndUpdate(pos.above(y), Blocks.AIR.defaultBlockState());
			}
			BlockState estado = APARELHOS.get(i).defaultBlockState();
			if (estado.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
				estado = estado.setValue(BlockStateProperties.HORIZONTAL_FACING, frente.getOpposite());
			}
			level.setBlockAndUpdate(pos, estado);
		}
	}
}
