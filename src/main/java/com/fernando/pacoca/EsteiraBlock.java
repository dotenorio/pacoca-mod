package com.fernando.pacoca;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Esteira (passo 5): uma lona que anda sempre para trás. Quem fica parado em cima é levado para fora;
 * quem corre para a frente fica no lugar, como numa esteira de verdade. Agachado (Shift), o jogador
 * "segura no corrimão" e não é levado.
 *
 * Ela começa desligada. Botão direito liga e desliga (como apertar o botão verde do painel): só ligada a
 * lona anda, o painel acende e o treino conta.
 *
 * Correr em cima dela queima peso (quem conta isso é o PesoDoJogador). Como o jogador não sai do lugar,
 * a estatística de distância corrida quase não anda: por isso a esteira tem a sua própria conta.
 *
 * "HorizontalDirectionalBlock" é um bloco que guarda para qual lado (norte, sul, leste, oeste) está virado,
 * na propriedade FACING. Ela fica salva no "estado" do bloco, como o lado de uma escada ou de um forno.
 */
public class EsteiraBlock extends HorizontalDirectionalBlock {
	/** Ligada ou desligada. Fica salva no estado do bloco, junto com o FACING (como "aceso" numa lâmpada de redstone). */
	public static final BooleanProperty LIGADA = BooleanProperty.create("ligada");

	/**
	 * Quanto a lona empurra por tick. O atrito do chão "come" parte da velocidade a cada tick, então o
	 * empurrão se acumula até uns 0,28 bloco/tick, que é a velocidade de quem está correndo (5,6 blocos/s).
	 * Resultado: correndo, você fica no lugar; andando, vai para trás devagar.
	 * Isso vale para a velocidade normal; quem é mais lento ou mais rápido muda a lona junto (velocidadeDe).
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
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIGADA, false));
	}

	/** Diz ao jogo que este bloco tem as propriedades FACING e LIGADA (senão setValue dá erro). */
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIGADA);
	}

	/** Botão direito liga ou desliga. "cycle" troca o valor da propriedade (false vira true e vice-versa). */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		ligarOuDesligar(level, pos, player);
		return InteractionResult.SUCCESS;
	}

	/** Com comida na mão e a esteira ligada: PASS = "não é comigo", e o jogo segue para comer o item. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		return PainelDaEsteira.querComer(stack, state) ? InteractionResult.PASS
				: super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	/** Troca ligada/desligada. Só no servidor: ele avisa o cliente sozinho. */
	static void ligarOuDesligar(Level level, BlockPos pos, Player player) {
		if (!level.isClientSide()) {
			BlockState novo = level.getBlockState(pos).cycle(LIGADA);
			level.setBlockAndUpdate(pos, novo);
			boolean ligada = novo.getValue(LIGADA);
			level.playSound(null, pos, ligada ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF,
					SoundSource.BLOCKS, 1.0f, ligada ? 0.8f : 0.6f);
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.sendOverlayMessage(Component.translatable(ligada ? "pacoca.esteira.ligada" : "pacoca.esteira.desligada"));
			}
		}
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
		if (state.getValue(LIGADA) && !entity.isShiftKeyDown()) {
			Direction frente = state.getValue(FACING);
			double velocidade = VELOCIDADE_DA_LONA * velocidadeDe(entity);
			// getStepX/Z: -1, 0 ou 1 conforme o lado. O sinal de menos inverte: a lona anda para trás.
			Vec3 empurrao = new Vec3(-frente.getStepX(), 0, -frente.getStepZ()).scale(velocidade);
			entity.setDeltaMovement(entity.getDeltaMovement().add(empurrao));
		}
		super.stepOn(level, pos, state, entity);
	}

	/**
	 * A velocidade do jogador comparada com a normal: 1 = normal, 0,7 = 30% mais lento (muito acima do peso),
	 * 1,1 = 10% mais rápido (peso ideal). Conta tudo que mexe nela: peso, tênis, poções. Assim, correndo, qualquer
	 * um fica no lugar: a lona não joga o pesado para fora nem deixa o rápido bater no painel (bater para a corrida).
	 */
	private static double velocidadeDe(Entity entity) {
		if (!(entity instanceof Player player)) {
			return 1;
		}
		double velocidade = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
		// Correr já soma 30% nessa conta. Tiramos, senão a lona aceleraria junto com a corrida e ninguém a venceria.
		return player.isSprinting() ? velocidade / 1.3 : velocidade;
	}

	/** O jogador está em pé numa esteira ligada? Usado pelo PesoDoJogador para contar o treino. */
	public static boolean estaNaEsteira(Entity entity) {
		BlockState embaixo = entity.level().getBlockState(entity.getOnPos());
		return entity.onGround() && embaixo.getBlock() instanceof EsteiraBlock && embaixo.getValue(LIGADA);
	}
}
