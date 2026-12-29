package com.fernando.pacoca;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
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

	/** Até onde procurar, em blocos para cada lado. */
	private static final int RAIO_DE_BUSCA = 8000;
	/** Até este desnível (em blocos) o terreno em volta da Doceria conta como plano. */
	private static final int DESNIVEL_ACEITAVEL = 20;
	/** Quantos blocos a mais vale andar para chegar numa vila em terreno plano. */
	private static final int DESVIO_POR_TERRENO_PLANO = 1000;
	/** Altura em que olhamos o bioma: bem acima do chão, para não cair num bioma de caverna. */
	private static final int ALTURA_DO_BIOMA = 200;

	/** Zoom do mapa: 2 é o mesmo dos mapas do cartógrafo (cada pixel = 4 blocos). */
	private static final byte ZOOM = 2;


	// Até quantos blocos a vila conta como perto, média e longe. Acima disso, muito longe.
	private static final int PERTO = 500;
	private static final int MEDIA = 1500;
	private static final int LONGE = 3000;

	/**
	 * 2 segundos, e só com o mundo já carregado na tela do jogador. O texto do chat dura 10 segundos, e os recados
	 * do mapa gastavam esse tempo na tela de carregamento e atrás da carta do capítulo 1 (que pausa o jogo).
	 */
	private static final int ESPERA_DO_RECADO = 2 * 20;
	/** Os recados que cada jogador recém-chegado ainda vai receber. */
	private static final Map<UUID, List<Component>> RECADOS = new HashMap<>();

	private MapaDaDoceria() {
	}

	/**
	 * Registra o "ouvinte" de entrada no mundo. É como um socket.on("connection", ...) no Node:
	 * toda vez que um jogador entra, o Fabric chama esta função (já na thread do servidor).
	 */
	public static void initialize() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> darMapaSeForNovo(handler.player));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (RECADOS.isEmpty()) {
				return; // quase sempre
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount >= ESPERA_DO_RECADO && player.connection.hasClientLoaded() && RECADOS.containsKey(player.getUUID())) {
					RECADOS.remove(player.getUUID()).forEach(player::sendSystemMessage);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RECADOS.clear());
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
			RECADOS.put(player.getUUID(), List.of(
					Component.translatable("pacoca.mapa_da_doceria.nao_achou").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
			return;
		}

		double distancia = distancia(player.blockPosition(), doceria);
		player.getInventory().add(criarMapa(level, doceria));
		player.getInventory().add(new ItemStack(ModItems.PACOCA, pacocasParaAViagem(distancia)));
		RECADOS.put(player.getUUID(), List.of(
				Component.translatable("pacoca.mapa_da_doceria.ganhou").withStyle(ChatFormatting.LIGHT_PURPLE),
				frase(distancia).copy().withStyle(ChatFormatting.LIGHT_PURPLE)));
	}

	/** Quanto mais longe a vila, mais paçocas: a maldição não deixa comer o que se acha no caminho. */
	static int pacocasParaAViagem(double distancia) {
		return distancia <= MEDIA ? 4 : distancia <= LONGE ? 6 : 8;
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
	 * Procura a Vila Doceira mais próxima e devolve o centro da Doceria dela.
	 *
	 * Vilas nascem numa grade: uma vaga por quadrado, num chunk sorteado pela seed. Primeiro olhamos só o BIOMA
	 * de cada vaga, que é uma conta rápida, e guardamos as que caem num bosque de cerejeiras. Depois conferimos
	 * de verdade, da mais perto para a mais longe.
	 *
	 * Bosques de cerejeiras ficam em montanhas, e subir encosta pesado e lento é chato. Por isso, se a mais próxima
	 * estiver numa ladeira, aceitamos outra um pouco mais longe em terreno mais plano. Se não houver, fica a próxima.
	 */
	public static @Nullable BlockPos encontrarDoceria(ServerLevel level, BlockPos origem) {
		if (!level.getServer().getWorldGenSettings().options().generateStructures()) {
			return null; // mundo criado com "Gerar estruturas" desligado
		}
		Holder<Structure> vila = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(VilaDoceira.VILA).orElse(null);
		if (vila == null) {
			return null;
		}

		ChunkGeneratorStructureState gerador = level.getChunkSource().getGeneratorState();
		RandomSpreadStructurePlacement grade = null;
		for (StructurePlacement placement : gerador.getPlacementsForStructure(vila)) {
			if (placement instanceof RandomSpreadStructurePlacement spread) {
				grade = spread;
			}
		}
		if (grade == null) {
			return null; // este mundo não tem o bioma (ex.: superplano)
		}

		NoiseBiomeResolver biomas = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(gerador.randomState());
		int chunkX = SectionPos.blockToSectionCoord(origem.getX());
		int chunkZ = SectionPos.blockToSectionCoord(origem.getZ());
		int aneis = RAIO_DE_BUSCA / 16 / grade.spacing();
		List<ChunkPos> candidatos = new ArrayList<>();
		for (int dx = -aneis; dx <= aneis; dx++) {
			for (int dz = -aneis; dz <= aneis; dz++) {
				ChunkPos vaga = grade.getPotentialStructureChunk(gerador.getLevelSeed(), chunkX + grade.spacing() * dx, chunkZ + grade.spacing() * dz);
				// O jogo guarda um bioma a cada 4 blocos, por isso o ">> 2" (dividir por 4).
				if (vila.value().biomes().contains(biomas.getNoiseBiome(vaga.getMiddleBlockX() >> 2, ALTURA_DO_BIOMA >> 2, vaga.getMiddleBlockZ() >> 2))) {
					candidatos.add(vaga);
				}
			}
		}
		// Como candidatos.sort((a, b) => dist(a) - dist(b)) no TS.
		candidatos.sort(Comparator.comparingDouble(vaga -> distancia(origem, vaga.getMiddleBlockPosition(0))));
		BlockPos maisProxima = null;
		for (ChunkPos vaga : candidatos) {
			if (maisProxima != null
					&& distancia(origem, vaga.getMiddleBlockPosition(0)) > distancia(origem, maisProxima) + DESVIO_POR_TERRENO_PLANO) {
				break; // longe demais para valer o desvio
			}
			BlockPos doceria = doceriaNaVila(level, vila.value(), grade, vaga);
			if (doceria == null) {
				continue;
			}
			if (desnivel(level, gerador.randomState(), doceria) <= DESNIVEL_ACEITAVEL) {
				return doceria;
			}
			if (maisProxima == null) {
				maisProxima = doceria;
			}
		}
		return maisProxima;
	}

	/** Diferença entre o ponto mais alto e o mais baixo do terreno em volta, medida em 9 pontos (uma grade 3x3). */
	private static int desnivel(ServerLevel level, RandomState randomState, BlockPos centro) {
		int menor = Integer.MAX_VALUE;
		int maior = Integer.MIN_VALUE;
		for (int dx = -24; dx <= 24; dx += 24) {
			for (int dz = -24; dz <= 24; dz += 24) {
				// Calcula a altura pela seed, sem gerar o terreno.
				int altura = level.getChunkSource().getGenerator().getFirstFreeHeight(centro.getX() + dx, centro.getZ() + dz,
						Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
				menor = Math.min(menor, altura);
				maior = Math.max(maior, altura);
			}
		}
		return maior - menor;
	}

	/** Distância andando no plano, sem contar a altura. */
	static double distancia(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}

	/** Se existe uma Vila Doceira neste chunk, devolve o centro da Doceria. */
	private static @Nullable BlockPos doceriaNaVila(ServerLevel level, Structure vila, StructurePlacement grade, ChunkPos chunk) {
		StructureManager estruturas = level.structureManager();
		if (estruturas.checkStructurePresence(chunk, vila, grade, false) == StructureCheckResult.START_NOT_PRESENT) {
			return null;
		}
		// STRUCTURE_STARTS: só "planeja" a vila (quais casas e onde), sem gerar os blocos. Bem mais leve.
		ChunkAccess access = level.getChunk(chunk.x(), chunk.z(), ChunkStatus.STRUCTURE_STARTS);
		StructureStart inicio = estruturas.getStartForStructure(vila, access);
		if (inicio == null || inicio.getPieces().isEmpty()) {
			return null;
		}
		PoolElementStructurePiece doceria = VilaDoceira.acharDoceria(inicio);
		return doceria == null ? null : VilaDoceira.porDentro(doceria).getCenter();
	}

	/** Quão longe fica a vila, em blocos arredondados, com uma frase para cada faixa de distância. */
	static Component frase(double distancia) {
		String faixa = distancia <= PERTO ? "perto" : distancia <= MEDIA ? "media" : distancia <= LONGE ? "longe" : "muito_longe";
		int passo = distancia < 1000 ? 50 : 100;
		long arredondada = Math.max(1, Math.round(distancia / passo)) * passo;
		return Component.translatable("pacoca.mapa_da_doceria.distancia." + faixa, arredondada);
	}
}
