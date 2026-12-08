package com.fernando.pacoca.treino;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
 * Um bloco de aparelho (supino, rack, corda naval...). Uma classe só para todos: o que muda vem da
 * ficha (Aparelho) e do formato, passados no construtor. Igual à Esteira, fica virado para um lado.
 *
 * Nos aparelhos de clique, cada botão direito é uma repetição. O rack e a caixa de salto contam
 * sozinhos (veja Treino.tickDoRackEDaCaixa), e o clique neles só explica como usar.
 */
public class AparelhoBlock extends HorizontalDirectionalBlock {
	private final Aparelho aparelho;
	private final Map<Direction, VoxelShape> formas;
	private final Map<Direction, VoxelShape> colisoes;

	/**
	 * @param formaNorte   o contorno (e a colisão) com o aparelho virado para o norte
	 * @param colisaoNorte a colisão, quando é diferente do contorno (o rack: dá para entrar nele)
	 */
	public AparelhoBlock(Properties properties, Aparelho aparelho, VoxelShape formaNorte, VoxelShape colisaoNorte) {
		super(properties);
		this.aparelho = aparelho;
		this.formas = Shapes.rotateHorizontal(formaNorte);
		this.colisoes = Shapes.rotateHorizontal(colisaoNorte);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	public Aparelho aparelho() {
		return aparelho;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	/** Ao colocar, o aparelho fica de frente para o jogador (o lado de usar virado para ele). */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return formas.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return colisoes.get(state.getValue(FACING));
	}

	/** Botão direito com a mão vazia (ou com um item que não faz nada no bloco). */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer) {
			if (aparelho.modo() == Aparelho.Modo.CLIQUE) {
				Treino.repeticao(serverPlayer, aparelho);
			} else {
				// "pacoca.treino.como_usar.rack" ou "...caixa_de_salto"
				serverPlayer.sendOverlayMessage(Component.translatable("pacoca.treino.como_usar." + aparelho.id()));
			}
		}
		return InteractionResult.SUCCESS; // SUCCESS também faz o braço balançar: é a "animação" da repetição
	}
}
