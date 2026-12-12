package com.fernando.pacoca.treino;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.SwingAnimation;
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
 * Como se usa cada um está no Aparelho.Modo; o que acontece a cada tick está em Treino.tickDosAparelhos.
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

	/**
	 * Botão direito com a mão vazia (ou com um item que não faz nada no bloco).
	 *  - bicicleta, remo e supino: senta (Shift levanta);
	 *  - corda naval e pneu: cada clique é uma repetição, com o movimento do corpo;
	 *  - os outros (rack, caixa, barra, trenó) contam sozinhos: o clique só explica como usar.
	 */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer) {
			switch (aparelho.modo()) {
				case PEDALAR, SENTADO_EMPURRAR -> {
					Assento.sentar(serverPlayer, pos, state, aparelho);
					serverPlayer.sendOverlayMessage(Component.translatable("pacoca.treino.como_usar." + aparelho.id()));
				}
				case CLIQUE -> {
					if (Treino.repeticao(serverPlayer, aparelho)) {
						movimento(serverPlayer);
					}
				}
				default -> serverPlayer.sendOverlayMessage(Component.translatable("pacoca.treino.como_usar." + aparelho.id()));
			}
		}
		return InteractionResult.SUCCESS; // SUCCESS também faz o braço balançar
	}

	/** O corpo acompanha a repetição: a corda alterna os braços e o pneu é virado com um impulso. */
	private void movimento(ServerPlayer player) {
		if (aparelho == Aparelhos.CORDA_NAVAL && Treino.repeticoes(player, aparelho) % 2 == 0) {
			player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, true);
		}
		if (aparelho == Aparelhos.PNEU) {
			Treino.mexerBracos(player, true);
			// Um pulinho: muda a velocidade e avisa o cliente (needsSync = "manda a velocidade nova para ele").
			player.setDeltaMovement(player.getDeltaMovement().add(0, 0.42, 0));
			player.needsSync = true;
		}
	}
}
