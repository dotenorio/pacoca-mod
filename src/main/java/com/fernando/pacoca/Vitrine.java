package com.fernando.pacoca;

import java.util.List;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * /pacoca vitrine: monta, em volta do jogador, um mapa com tudo o que o mod tem, e marca todas as conquistas.
 * Feito para um mundo plano no criativo.
 *
 *            NORTE: parede com uma moldura para cada item do mod (e o Mapa da Doceria)
 *   OESTE: Doceiro Mestre          (você)          LESTE: a Doceria, com a Dona Benedita na cela
 *            SUL: a academia inteira, em fila, virada para você
 *
 * Quase tudo é feito com os comandos do próprio jogo (fill, place, summon, advancement), os mesmos que
 * você digitaria no chat. É como montar a cena com um script de shell em vez de mexer nos dados na mão.
 */
public final class Vitrine {
	private Vitrine() {
	}

	public static int montar(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		CommandSourceStack fonte = ctx.getSource();
		ServerPlayer player = fonte.getPlayerOrException();
		ServerLevel level = player.level();
		BlockPos p = player.blockPosition(); // o centro da vitrine: onde o jogador está
		int x = p.getX(), y = p.getY(), z = p.getZ();

		// 1. Terreno: limpa a área e faz um chão de grama.
		rodar(fonte, "fill %d %d %d %d %d %d minecraft:air".formatted(x - 18, y, z - 12, x + 24, y + 8, z + 12));
		rodar(fonte, "fill %d %d %d %d %d %d minecraft:grass_block".formatted(x - 18, y - 1, z - 12, x + 24, y - 1, z + 12));
		rodar(fonte, "time set noon");
		rodar(fonte, "weather clear");

		// 2. Leste: a Doceria (a mesma peça da Vila Doceira, com o canavial, o baú e a Dona Benedita zumbi).
		// A peça tem uma camada de chão embaixo, por isso o y - 1.
		BlockPos doceria = new BlockPos(x + 12, y - 1, z - 11);
		rodar(fonte, "place template pacoca:vila_doceira/doceria %d %d %d".formatted(doceria.getX(), doceria.getY(), doceria.getZ()));
		// Na vila, os blocos de encaixe (jigsaw) viram outra coisa; com /place template eles ficam lá. Tiramos à mão.
		for (int[] saida : new int[][] {{2, 0}, {0, 4}, {2, 14}}) {
			rodar(fonte, "setblock %d %d %d air".formatted(doceria.getX() + saida[0], doceria.getY() + 1, doceria.getZ() + saida[1]));
			rodar(fonte, "setblock %d %d %d dirt_path".formatted(doceria.getX() + saida[0], doceria.getY(), doceria.getZ() + saida[1]));
		}
		rodar(fonte, "setblock %d %d %d grass_block".formatted(doceria.getX(), doceria.getY(), doceria.getZ() + 9));

		// 3. Oeste: o Doceiro Mestre (nível 5) trabalhando na Panela de Doces, num chão de Bloco de Paçoca.
		rodar(fonte, "fill %d %d %d %d %d %d pacoca:pacoca_block".formatted(x - 13, y - 1, z - 1, x - 11, y - 1, z + 1));
		rodar(fonte, "setblock %d %d %d pacoca:panela_de_doces".formatted(x - 13, y, z));
		rodar(fonte, ("summon minecraft:villager %d %d %d {VillagerData:{profession:\"pacoca:doceiro\",level:5,type:\"minecraft:plains\"},"
				+ "Xp:250,PersistenceRequired:1b,CustomName:\"Doceiro Mestre\"}").formatted(x - 11, y, z));

		// 4. Sul: a academia, virada para o jogador.
		ComandosDaMaldicao.montarFila(level, p.relative(Direction.SOUTH, 7), Direction.SOUTH);

		// 5. Norte: a parede de itens. Uma moldura por item do mod, em duas fileiras.
		List<Item> itens = BuiltInRegistries.ITEM.stream()
				.filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(PacocaMod.MOD_ID))
				.toList();
		int porFileira = (itens.size() + 2) / 2; // +1 do mapa, arredondando para cima
		int paredeZ = z - 8;
		rodar(fonte, "fill %d %d %d %d %d %d minecraft:white_terracotta".formatted(
				x - porFileira / 2 - 1, y, paredeZ, x + porFileira / 2 + 1, y + 3, paredeZ));
		for (int i = 0; i <= itens.size(); i++) {
			// O último é o Mapa da Doceria, apontando para a Doceria que acabamos de montar.
			ItemStack stack = i < itens.size()
					? new ItemStack(itens.get(i))
					: MapaDaDoceria.criarMapa(level, doceria.offset(7, 1, 4));
			BlockPos naParede = new BlockPos(x - porFileira / 2 + i % porFileira, y + 2 - i / porFileira, paredeZ + 1);
			ItemFrame moldura = new ItemFrame(level, naParede, Direction.SOUTH); // pendurada virada para o sul
			moldura.setItem(stack, false);
			level.addFreshEntity(moldura);
		}

		// 6. Todas as conquistas da lenda (abre o último capítulo da história: é só fechar com Esc).
		rodar(fonte, "advancement grant @s from pacoca:lenda/root");

		fonte.sendSuccess(() -> Component.translatable("pacoca.comando.vitrine"), false);
		return 1;
	}

	/**
	 * Roda um comando como se o jogador tivesse digitado, sem encher o chat com as respostas.
	 *
	 * Lemos o comando e rodamos na mão (e não com performPrefixedCommand) porque, quando um comando roda outro, o jogo
	 * põe o de dentro numa fila e só executa depois que o de fora termina. Seria como um setTimeout(fn, 0)
	 * no Node: o "fill" de ar rodaria depois da academia montada e apagaria tudo. O executeAll roda na hora.
	 */
	private static void rodar(CommandSourceStack fonte, String comando) {
		try {
			CommandSourceStack quieta = fonte.withSuppressedOutput();
			fonte.getServer().getCommands().parseBox().parse(comando, ParseContext.of(quieta)).unpack()
					.executeAll(quieta, (contexto, deuCerto, resultado) -> { });
		} catch (CommandSyntaxException e) {
			// Por exemplo "No blocks were filled" quando a área já estava limpa: não é problema.
			PacocaMod.LOGGER.info("Vitrine: o comando \"{}\" falhou: {}", comando, e.getMessage());
		}
	}
}
