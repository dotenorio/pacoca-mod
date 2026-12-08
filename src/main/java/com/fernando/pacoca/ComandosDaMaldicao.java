package com.fernando.pacoca;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comandos para testar a Maldição do Açúcar sem precisar treinar horas (só para quem pode usar cheats):
 *
 *   /pacoca peso 85     → muda o seu peso
 *   /pacoca saude 60    → muda a sua saúde (sem a Prova Híbrida, para em 99%)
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
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)) // o mesmo nível do /gamerule
						.then(Commands.literal("peso")
								.then(Commands.argument("valor", DoubleArgumentType.doubleArg(0, 100))
										.executes(ComandosDaMaldicao::mudarPeso)))
						.then(Commands.literal("saude")
								.then(Commands.argument("valor", DoubleArgumentType.doubleArg(0, 100))
										.executes(ComandosDaMaldicao::mudarSaude)))));
	}

	// "throws CommandSyntaxException": getPlayerOrException pode falhar (ex.: comando rodado pelo console).
	private static int mudarPeso(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		PesoDoJogador.set(player, DoubleArgumentType.getDouble(ctx, "valor"));
		ctx.getSource().sendSuccess(() -> Component.translatable("pacoca.comando.peso", Math.round(PesoDoJogador.get(player))), false);
		return 1; // comandos devolvem um número ("quantas coisas deram certo")
	}

	private static int mudarSaude(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		SaudeDoJogador.set(player, DoubleArgumentType.getDouble(ctx, "valor"));
		ctx.getSource().sendSuccess(() -> Component.translatable("pacoca.comando.saude", (int) SaudeDoJogador.get(player)), false);
		return 1;
	}
}
