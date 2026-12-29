package com.fernando.pacoca;

import java.util.function.Function;

import com.fernando.pacoca.treino.Aparelho;
import com.fernando.pacoca.treino.AparelhoBlock;
import com.fernando.pacoca.treino.Aparelhos;
import com.fernando.pacoca.treino.PorticoBlock;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Blocos do mod.
 *
 * No Minecraft, "bloco" e "item" são coisas diferentes:
 * - o Block é o que existe colocado no mundo;
 * - o BlockItem é o que você segura na mão / guarda no inventário e, ao usar, coloca o bloco.
 * Por isso cada bloco é registrado duas vezes: uma no registro de blocos e outra no de itens.
 */
public final class ModBlocks {
	private ModBlocks() {}

	public static final Block PACOCA_BLOCK = register(
			"pacoca_block",
			Block::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.SAND)  // cor no mapa
					.strength(0.5f)           // dureza parecida com a da areia
					.sound(BlockSoundSets.SAND));  // som de passos/quebra

	// Bancada de trabalho do Doceiro. Para o jogo ela é um bloco comum; quem a transforma em
	// "local de trabalho" é o registro de POI em ModVillagers.
	public static final Block PANELA_DE_DOCES = register(
			"panela_de_doces",
			PanelaDeDocesBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_ORANGE)
					.strength(2.0f)
					.sound(BlockSoundSets.COPPER)
					.noOcclusion()             // não é um cubo cheio: não esconder as faces dos vizinhos
					.lightLevel(state -> 6)); // brilho fraquinho do doce quente

	// Esteira da Maldição do Açúcar: correr em cima dela queima peso sem sair do lugar.
	public static final Block ESTEIRA = register(
			"esteira",
			EsteiraBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_GRAY)
					.strength(2.5f)
					.sound(BlockSoundSets.METAL)
					.noOcclusion());

	// ---------- Academia e Treino Funcional (passo 7) ----------
	// Todos são AparelhoBlock: o que muda é a ficha (Aparelhos.X) e o formato. Os formatos estão
	// desenhados com o aparelho virado para o norte; o lado de usar fica no norte (z = 0).
	// aparelho(...) é um atalho lá embaixo que junta tudo isso.

	public static final Block SUPINO = aparelho("supino", Aparelhos.SUPINO,
			Block.box(2, 0, 2, 14, 8, 16), null);

	/** Barra fixa: duas colunas e a barra lá no alto. A barra não tem colisão (ficaria na altura da cabeça). */
	public static final Block BARRA_FIXA = aparelho("barra_fixa", Aparelhos.BARRA_FIXA,
			Shapes.or(Block.box(0, 0, 6, 2, 24, 10), Block.box(14, 0, 6, 16, 24, 10)), null);

	public static final Block BICICLETA = aparelho("bicicleta", Aparelhos.BICICLETA,
			Block.box(4, 0, 2, 12, 14, 14), null);

	public static final Block REMO = aparelho("remo", Aparelhos.REMO,
			Block.box(4, 0, 0, 12, 8, 16), null);

	/** Rack de agachamento: dá para entrar nele. A colisão é só a base e as colunas, o meio fica livre. */
	public static final Block RACK = aparelho("rack", Aparelhos.RACK,
			Shapes.or(Block.box(0, 0, 0, 16, 1, 16), Block.box(0, 0, 5, 2, 24, 11), Block.box(14, 0, 5, 16, 24, 11)), null);

	public static final Block CAIXA_DE_SALTO = aparelho("caixa_de_salto", Aparelhos.CAIXA_DE_SALTO,
			Block.box(1, 0, 1, 15, 12, 15), null);

	public static final Block CORDA_NAVAL = aparelho("corda_naval", Aparelhos.CORDA_NAVAL,
			Shapes.or(Block.box(3, 0, 0, 13, 2, 13), Block.box(5, 0, 12, 11, 8, 16)), null);

	public static final Block PNEU = aparelho("pneu", Aparelhos.PNEU,
			Block.box(0, 0, 0, 16, 6, 16), null);

	public static final Block TRENO = aparelho("treno", Aparelhos.TRENO,
			Block.box(3, 0, 2, 13, 14, 14), null);

	/** Pórtico da Prova Híbrida (passo 8): largada e chegada. */
	public static final Block PORTICO_DA_PROVA = register(
			"portico_da_prova",
			PorticoBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.5f).sound(BlockSoundSets.METAL).noOcclusion());

	/**
	 * Registra um aparelho. "colisao" null = a colisão é igual ao formato.
	 * A lambda "props -> new AparelhoBlock(props, ...)" é a fábrica que o register espera.
	 */
	private static Block aparelho(String nome, Aparelho ficha, VoxelShape formato, VoxelShape colisao) {
		VoxelShape colisaoFinal = colisao == null ? formato : colisao;
		return register(nome,
				props -> new AparelhoBlock(props, ficha, formato, colisaoFinal),
				BlockBehaviour.Properties.of()
						.mapColor(MapColor.COLOR_GRAY)
						.strength(2.5f)
						.sound(ficha == Aparelhos.CAIXA_DE_SALTO ? BlockSoundSets.WOOD : BlockSoundSets.METAL)
						.noOcclusion());
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, PacocaMod.id(name));
		Block block = factory.apply(properties.setId(blockKey));
		Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

		// O item do bloco usa o mesmo nome. useBlockDescriptionPrefix() faz ele usar a tradução
		// "block.pacoca.pacoca_block" em vez de "item.pacoca.pacoca_block".
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, PacocaMod.id(name));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);

		return block;
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS)
				.register(output -> output.accept(PACOCA_BLOCK));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
				.register(output -> {
					output.accept(PANELA_DE_DOCES);
					output.accept(ESTEIRA);
					output.accept(SUPINO);
					output.accept(BARRA_FIXA);
					output.accept(BICICLETA);
					output.accept(REMO);
					output.accept(RACK);
					output.accept(CAIXA_DE_SALTO);
					output.accept(CORDA_NAVAL);
					output.accept(PNEU);
					output.accept(TRENO);
					output.accept(PORTICO_DA_PROVA);
				});
	}
}
