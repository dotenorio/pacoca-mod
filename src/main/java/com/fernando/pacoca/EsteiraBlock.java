package com.fernando.pacoca;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Esteira (passo 5): uma lona que anda sempre para trás. Quem fica parado em cima é levado para fora;
 * quem corre para a frente fica no lugar, como numa esteira de verdade. Agachado (Shift), o jogador
 * "segura no corrimão" e não é levado.
 *
 * Correr em cima dela queima peso (quem conta isso é o PesoDoJogador). Como o jogador não sai do lugar,
 * a estatística de distância corrida quase não anda: por isso a esteira tem a sua própria conta.
 *
 * "HorizontalDirectionalBlock" é um bloco que guarda para qual lado (norte, sul, leste, oeste) está virado,
 * na propriedade FACING. Ela fica salva no "estado" do bloco, como o lado de uma escada ou de um forno.
 */
public class EsteiraBlock extends HorizontalDirectionalBlock {
	/**
	 * Quanto a lona empurra por tick. O atrito do chão "come" parte da velocidade a cada tick, então o
	 * empurrão se acumula até uns 0,28 bloco/tick, que é a velocidade de quem está correndo (5,6 blocos/s).
	 * Resultado: correndo, você fica no lugar; andando, vai para trás devagar.
	 */
	private static final double VELOCIDADE_DA_LONA = 0.125;

	/**
	 * Formato quando a esteira está virada para o norte: a base (4 px de altura) e, na frente (norte),
	 * o painel com o corrimão, que vai até 1,5 bloco de altura. Para os outros lados, giramos esta forma.
	 */
	private static final VoxelShape FORMA_NORTE = Shapes.or(
			Block.box(0, 0, 0, 16, 4, 16),   // base com a lona
			Block.box(0, 4, 0, 16, 24, 3));  // painel da frente
	/** Map<Direction, VoxelShape>: uma forma para cada lado. rotateHorizontal gira a forma do norte por nós. */
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(FORMA_NORTE);

	public EsteiraBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	/** Diz ao jogo que este bloco tem a propriedade FACING (senão setValue(FACING, ...) dá erro). */
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	/** Ao colocar: o painel fica do lado para onde o jogador está olhando, então ele sobe e já corre para o painel. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return FORMAS.get(state.getValue(FACING));
	}

	/**
	 * Chamado a cada tick para cada entidade em pé em cima do bloco (jogador, mob, item caído...).
	 * Roda no cliente também: é o cliente que move o próprio jogador, então o empurrão precisa acontecer lá.
	 */
	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		if (!entity.isShiftKeyDown()) {
			Direction frente = state.getValue(FACING);
			// getStepX/Z: -1, 0 ou 1 conforme o lado. O sinal de menos inverte: a lona anda para trás.
			Vec3 empurrao = new Vec3(-frente.getStepX(), 0, -frente.getStepZ()).scale(VELOCIDADE_DA_LONA);
			entity.setDeltaMovement(entity.getDeltaMovement().add(empurrao));
		}
		super.stepOn(level, pos, state, entity);
	}

	/** O jogador está em pé numa esteira? Usado pelo PesoDoJogador para contar o treino. */
	public static boolean estaNaEsteira(Entity entity) {
		return entity.onGround() && entity.level().getBlockState(entity.getOnPos()).getBlock() instanceof EsteiraBlock;
	}
}
