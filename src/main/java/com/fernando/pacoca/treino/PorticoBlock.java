package com.fernando.pacoca.treino;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * O Pórtico da Prova: o arco de largada e chegada da Prova Híbrida. Botão direito larga a prova;
 * no fim, basta passar por baixo do arco (ou clicar de novo).
 */
public class PorticoBlock extends HorizontalDirectionalBlock {
	// Esta é a área que dá para clicar. O vão entre as colunas, embaixo, também conta: só com as colunas (2 px de
	// largura) era quase impossível acertar. Virado para o norte: as duas colunas ficam nas laterais (x) e o arco atravessa de lado a lado.
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 6, 16, 16, 10),
			Block.box(0, 0, 6, 2, 32, 10),
			Block.box(14, 0, 6, 16, 32, 10),
			Block.box(0, 26, 5, 16, 32, 11)));
	// A colisão é só das colunas: o arco fica acima da cabeça (o jogador tem 29 px de altura).
	private static final Map<Direction, VoxelShape> COLISOES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 6, 2, 24, 10),
			Block.box(14, 0, 6, 16, 24, 10)));

	public PorticoBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return FORMAS.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return COLISOES.get(state.getValue(FACING));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer) {
			ProvaHibrida.usarPortico(serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}
}
