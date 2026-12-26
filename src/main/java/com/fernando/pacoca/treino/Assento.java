package com.fernando.pacoca.treino;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O assento dos aparelhos em que se treina sentado (bicicleta, remo e supino).
 *
 * O Minecraft só deixa "sentar" montando numa entidade (como num barco ou num cavalo). Então, ao clicar no
 * aparelho, criamos uma entidade invisível no lugar do banco e montamos o jogador nela. É um "item display"
 * vazio: não aparece, não cai, não tem colisão. Shift desmonta (o próprio jogo faz isso), e aí o assento some.
 *
 * Guardamos em memória de qual aparelho é cada assento e quem sentou nele: Map<id do assento, Lugar>.
 */
public final class Assento {
	private Assento() {
	}

	/** Marca dos nossos assentos. Um assento que sobrou de antes (o servidor fechou) é apagado ao carregar. */
	private static final String MARCA = "pacoca_assento";

	private record Lugar(BlockPos aparelho, UUID jogador) {
	}

	private static final Map<UUID, Lugar> APARELHO_DO_ASSENTO = new HashMap<>();

	/** Quanto o olhar desce ao sentar, em graus. Reto para a frente (0), não dava para ver o aparelho. */
	private static final float OLHAR = 30;

	/**
	 * Onde fica o banco de cada aparelho, em pixels, com o aparelho virado para o norte (como nos modelos).
	 * A altura é a do assento: o jogo põe o jogador sentado um pouco acima da entidade.
	 */
	private static Vec3 bancoNoNorte(Aparelho aparelho) {
		if (aparelho == Aparelhos.BICICLETA) {
			return new Vec3(8, 5, 11);
		}
		if (aparelho == Aparelhos.REMO) {
			return new Vec3(8, -2, 10.5);
		}
		return new Vec3(8, 1, 8); // supino: no meio do banco
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// Apaga os assentos vazios (o jogador levantou) ou cujo aparelho foi quebrado.
			APARELHO_DO_ASSENTO.entrySet().removeIf(entrada -> {
				for (ServerLevel level : server.getAllLevels()) {
					Entity assento = level.getEntity(entrada.getKey());
					if (assento != null) {
						boolean aparelhoSumiu = !(level.getBlockState(entrada.getValue().aparelho()).getBlock() instanceof AparelhoBlock);
						if (assento.getPassengers().isEmpty() || aparelhoSumiu) {
							assento.ejectPassengers();
							assento.discard();
							levantar(level, entrada.getValue());
							return true;
						}
						return false;
					}
				}
				return true; // a entidade nem existe mais
			});
		});
		// Assento que sobrou de uma sessão anterior: some assim que é carregado.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(MARCA) && !APARELHO_DO_ASSENTO.containsKey(entity.getUUID())) {
				entity.ejectPassengers();
				entity.discard();
			}
		});
	}

	/**
	 * Põe em pé, ao lado do aparelho, quem acabou de levantar. O jogo deixaria o jogador na posição do assento, e
	 * a do remo fica um pouco abaixo do piso: ele afundava no bloco e sufocava.
	 */
	private static void levantar(ServerLevel level, Lugar lugar) {
		if (!(level.getPlayerByUUID(lugar.jogador()) instanceof ServerPlayer player) || !player.isAlive() || player.isPassenger()) {
			return;
		}
		Vec3 centro = Vec3.atBottomCenterOf(lugar.aparelho());
		if (player.position().distanceTo(centro) > 2) {
			return; // já foi para outro lugar (um teleporte, por exemplo)
		}
		Direction atras = player.getDirection().getOpposite();
		for (Direction lado : new Direction[] {atras, atras.getClockWise(), atras.getCounterClockWise(), atras.getOpposite()}) {
			Vec3 destino = centro.relative(lado, 1);
			AABB corpo = player.getDimensions(Pose.STANDING).makeBoundingBox(destino);
			boolean temChao = !level.noCollision(player, corpo.move(0, -0.5, 0));
			if (temChao && level.noCollision(player, corpo)) {
				player.teleportTo(destino.x, destino.y, destino.z);
				return;
			}
		}
		player.teleportTo(centro.x, centro.y + 1, centro.z); // tudo fechado em volta: em cima do aparelho
	}

	/** Senta o jogador no aparelho em "pos". Se ele já está sentado em algo, não faz nada. */
	public static void sentar(ServerPlayer player, BlockPos pos, BlockState state, Aparelho aparelho) {
		if (player.isPassenger()) {
			return;
		}
		Direction frente = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		Vec3 banco = girar(bancoNoNorte(aparelho), frente);
		ServerLevel level = player.level();

		Display.ItemDisplay assento = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
		assento.setPos(pos.getX() + banco.x / 16, pos.getY() + banco.y / 16, pos.getZ() + banco.z / 16);
		assento.setYRot(frente.toYRot());
		assento.addTag(MARCA);
		// Registra ANTES de pôr no mundo: o ENTITY_LOAD (lá em cima) dispara já no addFreshEntity e apagaria
		// um assento que ele não conhece.
		APARELHO_DO_ASSENTO.put(assento.getUUID(), new Lugar(pos.immutable(), player.getUUID()));
		level.addFreshEntity(assento);

		// Vira o jogador para a frente do aparelho (para o guidão, o volante ou a barra) e senta.
		player.connection.teleport(assento.getX(), assento.getY(), assento.getZ(), frente.toYRot(), OLHAR);
		player.startRiding(assento, true, true);
	}

	/** Em qual aparelho o jogador está sentado agora (ou null). */
	public static Aparelho sentadoEm(ServerPlayer player) {
		Entity veiculo = player.getVehicle();
		if (veiculo == null) {
			return null;
		}
		Lugar lugar = APARELHO_DO_ASSENTO.get(veiculo.getUUID());
		if (lugar != null && player.level().getBlockState(lugar.aparelho()).getBlock() instanceof AparelhoBlock bloco) {
			return bloco.aparelho();
		}
		return null;
	}

	/**
	 * Gira um ponto (em pixels, dentro do bloco) do modelo virado para o norte para o lado "frente".
	 * Os blockstates giram o modelo no sentido horário, visto de cima: norte → leste → sul → oeste.
	 */
	private static Vec3 girar(Vec3 p, Direction frente) {
		double x = p.x - 8, z = p.z - 8;
		double[] g = switch (frente) {
			case EAST -> new double[] { -z, x };
			case SOUTH -> new double[] { -x, -z };
			case WEST -> new double[] { z, -x };
			default -> new double[] { x, z };
		};
		return new Vec3(g[0] + 8, p.y, g[1] + 8);
	}
}
