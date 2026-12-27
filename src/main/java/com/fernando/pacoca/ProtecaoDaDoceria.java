package com.fernando.pacoca;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.phys.AABB;

/**
 * Duas proteções para a história não travar:
 *  - monstros e golens não machucam a Dona Benedita. Só ela vende a Paçoca Dourada, que é obrigatória;
 *  - quem renasce na Doceria encontra a porta fechada e nenhum monstro lá dentro. Sem isso, um zumbi que entrou
 *    pela porta aberta matava o jogador de novo a cada renascimento.
 */
public final class ProtecaoDaDoceria {
	private ProtecaoDaDoceria() {
	}

	private static final String BENEDITA = "Dona Benedita";

	public static void initialize() {
		// Devolver false cancela o dano, como um event.preventDefault().
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, fonte, quanto) -> !(eBenedita(entity) && veioDeCriatura(fonte)));
		// Depois do EntradaNaDoceria (ver a ordem no PacocaMod), que é quem leva o jogador para dentro da casa.
		ServerPlayerEvents.AFTER_RESPAWN.register((antigo, player, voltouDoEnd) -> {
			if (!voltouDoEnd) {
				arrumarACasa(player);
			}
		});
	}

	/** Zumbi ou já curada: o nome continua o mesmo depois da cura. */
	private static boolean eBenedita(LivingEntity entity) {
		boolean doceira = entity instanceof Villager aldeao && aldeao.getVillagerData().profession().is(ModVillagers.DOCEIRO_KEY)
				|| entity instanceof ZombieVillager zumbi && zumbi.getVillagerData().profession().is(ModVillagers.DOCEIRO_KEY);
		return doceira && entity.getCustomName() != null && entity.getCustomName().getString().equals(BENEDITA);
	}

	/** getEntity() é o culpado: numa flechada, o esqueleto, e não a flecha. Jogadores continuam podendo. */
	private static boolean veioDeCriatura(DamageSource fonte) {
		Entity culpado = fonte.getEntity();
		return culpado != null && !(culpado instanceof Player);
	}

	private static void arrumarACasa(ServerPlayer player) {
		ServerLevel level = player.level();
		PoolElementStructurePiece doceria = VilaDoceira.doceriaEm(level, player.blockPosition());
		if (doceria == null) {
			return; // renasceu em outro lugar
		}
		BlockPos porta = VilaDoceira.naPlanta(doceria, 1, 1, 4);
		BlockState estado = level.getBlockState(porta);
		if (estado.getBlock() instanceof DoorBlock bloco && bloco.isOpen(estado)) {
			bloco.setOpen(null, level, estado, porta, false);
		}
		// Um bloco a mais para cada lado: pega também quem está parado no vão da porta.
		AABB casa = AABB.of(VilaDoceira.porDentro(doceria)).inflate(1);
		for (Mob monstro : level.getEntitiesOfClass(Mob.class, casa, mob -> mob instanceof Enemy && !mob.isPersistenceRequired())) {
			monstro.discard();
		}
	}
}
