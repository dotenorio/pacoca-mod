package com.fernando.pacoca;

import java.util.List;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

/**
 * Na primeira vez que o jogador entra no mundo, ele ganha o Mapa da Doceria:
 * um mapa com um X vermelho na Doceria mais próxima (e umas paçocas para a viagem).
 * Vale com ou sem a Maldição do Açúcar: a lenda da Doceria existe nos dois modos.
 */
public final class MapaDaDoceria {
	/** Marca que fica salva no jogador para ele não ganhar outro mapa toda vez que entrar. */
	private static final String TAG_GANHOU_MAPA = "pacoca.ganhou_mapa_da_doceria";

	/** A peça da vila que é a nossa Doceria (o arquivo data/pacoca/structure/village/plains/doceria.nbt). */
	private static final Identifier PECA_DOCERIA = PacocaMod.id("village/plains/doceria");

	/**
	 * Quantos "anéis" de vilas procurar ao redor do jogador. As vilas ficam a ~34 chunks umas das
	 * outras, então 8 anéis é uns 4 mil blocos para cada lado. Mais que isso trava o jogo na entrada.
	 */
	private static final int ANEIS_DE_BUSCA = 8;

	/** Zoom do mapa: 2 é o mesmo dos mapas do cartógrafo (cada pixel = 4 blocos). */
	private static final byte ZOOM = 2;

	private static final int PACOCAS_PARA_A_VIAGEM = 4;

	private MapaDaDoceria() {
	}

	/**
	 * Registra o "ouvinte" de entrada no mundo. É como um socket.on("connection", ...) no Node:
	 * toda vez que um jogador entra, o Fabric chama esta função (já na thread do servidor).
	 */
	public static void initialize() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> darMapaSeForNovo(handler.player));
	}

	/** Dá o mapa, se o jogador ainda não ganhou um. Chamado toda vez que ele entra no mundo. */
	public static void darMapaSeForNovo(ServerPlayer player) {
		if (player.entityTags().contains(TAG_GANHOU_MAPA)) {
			return;
		}
		// A Doceria só existe no mundo normal. Se o jogador estiver no Nether, tenta de novo na próxima entrada.
		if (!(player.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
			return;
		}
		player.addTag(TAG_GANHOU_MAPA);

		BlockPos doceria = encontrarDoceria(level, player.blockPosition());
		if (doceria == null) {
			PacocaMod.LOGGER.info("Nenhuma Doceria perto de {}: {} fica sem mapa.", player.blockPosition(), player.getName().getString());
			player.sendSystemMessage(Component.translatable("pacoca.mapa_da_doceria.nao_achou").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
			return;
		}

		player.getInventory().add(criarMapa(level, doceria));
		player.getInventory().add(new ItemStack(ModItems.PACOCA, PACOCAS_PARA_A_VIAGEM));
		player.sendSystemMessage(Component.translatable("pacoca.mapa_da_doceria.ganhou").withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	/** Monta o item: um mapa centrado na Doceria, com o terreno já desenhado e um X vermelho. */
	public static ItemStack criarMapa(ServerLevel level, BlockPos doceria) {
		ItemStack mapa = MapItem.create(level, doceria.getX(), doceria.getZ(), ZOOM, true, true);
		MapItem.renderBiomePreviewMap(level, mapa);
		MapItemSavedData.addTargetDecoration(mapa, doceria, "+", MapDecorationTypes.RED_X);
		mapa.set(DataComponents.ITEM_NAME, Component.translatable("item.pacoca.mapa_da_doceria"));
		mapa.set(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable("item.pacoca.mapa_da_doceria.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC))));
		return mapa;
	}

	/**
	 * Procura a Doceria mais próxima. A Doceria não é uma estrutura sozinha: ela é uma das casas que
	 * podem aparecer numa vila de planície. Então andamos pelas vilas de planície mais próximas, em anéis
	 * cada vez maiores (igual ao /locate), e olhamos as peças de cada vila até achar uma Doceria.
	 */
	public static @Nullable BlockPos encontrarDoceria(ServerLevel level, BlockPos origem) {
		if (!level.getServer().getWorldGenSettings().options().generateStructures()) {
			return null; // mundo criado com "Gerar estruturas" desligado
		}

		Holder<Structure> vila = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(BuiltinStructures.VILLAGE_PLAINS).orElse(null);
		if (vila == null) {
			return null;
		}

		// O "posicionamento" diz em que grade as vilas nascem (uma a cada ~34 chunks, num ponto sorteado pela seed).
		RandomSpreadStructurePlacement grade = null;
		for (StructurePlacement placement : level.getChunkSource().getGeneratorState().getPlacementsForStructure(vila)) {
			if (placement instanceof RandomSpreadStructurePlacement spread) {
				grade = spread;
			}
		}
		if (grade == null) {
			return null;
		}

		long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
		StructureManager estruturas = level.structureManager();
		int chunkX = SectionPos.blockToSectionCoord(origem.getX());
		int chunkZ = SectionPos.blockToSectionCoord(origem.getZ());

		for (int anel = 0; anel <= ANEIS_DE_BUSCA; anel++) {
			BlockPos maisPerto = null;
			// Só as casas da borda do anel (as de dentro já foram vistas nos anéis anteriores).
			for (int dx = -anel; dx <= anel; dx++) {
				for (int dz = -anel; dz <= anel; dz++) {
					if (Math.abs(dx) != anel && Math.abs(dz) != anel) {
						continue;
					}
					ChunkPos alvo = grade.getPotentialStructureChunk(seed, chunkX + grade.spacing() * dx, chunkZ + grade.spacing() * dz);
					BlockPos doceria = doceriaNaVila(level, estruturas, vila.value(), grade, alvo);
					if (doceria != null && (maisPerto == null || origem.distSqr(doceria) < origem.distSqr(maisPerto))) {
						maisPerto = doceria;
					}
				}
			}
			if (maisPerto != null) {
				return maisPerto;
			}
		}
		return null;
	}

	/** Se existe uma vila de planície neste chunk e ela tem uma Doceria, devolve o centro da Doceria. */
	private static @Nullable BlockPos doceriaNaVila(ServerLevel level, StructureManager estruturas, Structure vila,
			StructurePlacement grade, ChunkPos chunk) {
		// Checagem rápida (bioma, sorteio): descarta a maioria dos chunks sem carregar nada.
		if (estruturas.checkStructurePresence(chunk, vila, grade, false) == StructureCheckResult.START_NOT_PRESENT) {
			return null;
		}
		// STRUCTURE_STARTS: só "planeja" a vila (quais casas e onde), sem gerar os blocos. Bem mais leve.
		ChunkAccess access = level.getChunk(chunk.x(), chunk.z(), ChunkStatus.STRUCTURE_STARTS);
		StructureStart inicio = estruturas.getStartForStructure(vila, access);
		if (inicio == null || !inicio.isValid()) {
			return null;
		}
		for (StructurePiece peca : inicio.getPieces()) {
			if (peca instanceof PoolElementStructurePiece pecaDaVila
					&& pecaDaVila.getElement() instanceof SinglePoolElement elemento
					&& elemento.getTemplateLocation().equals(PECA_DOCERIA)) {
				return peca.getBoundingBox().getCenter();
			}
		}
		return null;
	}
}
