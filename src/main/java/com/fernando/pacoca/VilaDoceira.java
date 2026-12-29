package com.fernando.pacoca;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.block.Mirror;
import org.jspecify.annotations.Nullable;

/**
 * A Vila Doceira: uma vila própria no bosque de cerejeiras (o bioma rosa), onde o Minecraft não cria vilas.
 *
 * Quase tudo é JSON, em data/pacoca/worldgen (gerado por tools/gerar-vila-doceira.js). A vila COMEÇA pela Doceria,
 * e as ruas crescem a partir dela, então toda Vila Doceira tem uma. As casas são as da vila de planície do jogo;
 * o TrocarMadeira, aqui embaixo, troca o carvalho por cerejeira na hora de construir.
 */
public final class VilaDoceira {
	private VilaDoceira() {
	}

	public static final ResourceKey<Structure> VILA = ResourceKey.create(Registries.STRUCTURE, PacocaMod.id("vila_doceira"));

	/** A peça da Doceria (o arquivo data/pacoca/structure/vila_doceira/doceria.nbt). */
	private static final Identifier PECA_DOCERIA = PacocaMod.id("vila_doceira/doceria");

	/** Quantas colunas o molde tem à frente da casa. Na planta, elas são x = -3 a -1 (ver tools/gerar-doceria.js). */
	private static final int ENTRADA = 3;

	public static void initialize() {
		Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, PacocaMod.id("rua_desvia_de_casa"), RuaDesviaDeCasa.CODEC);
		Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, PacocaMod.id("degraus_da_doceria"), DegrausDaDoceria.CODEC);
		Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, PacocaMod.id("trocar_madeira"), TrocarMadeira.CODEC);
	}

	/** A Doceria desta vila, ou null se a vila não tiver (não devia acontecer). */
	public static @Nullable PoolElementStructurePiece acharDoceria(StructureStart vila) {
		for (StructurePiece peca : vila.getPieces()) {
			// "instanceof Tipo nome" testa o tipo e já cria a variável, como o narrowing do TS.
			if (peca instanceof PoolElementStructurePiece daVila
					&& daVila.getElement() instanceof SinglePoolElement elemento
					&& elemento.getTemplateLocation().equals(PECA_DOCERIA)) {
				return daVila;
			}
		}
		return null;
	}

	/** Onde ficou, no mundo, um bloco da planta da Doceria. A vila pode ter girado a casa. */
	public static BlockPos naPlanta(PoolElementStructurePiece doceria, int x, int y, int z) {
		return StructureTemplate.transform(new BlockPos(x + ENTRADA, y, z), Mirror.NONE, doceria.getRotation(), BlockPos.ZERO)
				.offset(doceria.getPosition());
	}

	/** O lado de dentro da casa, sem as paredes e sem o canavial. */
	public static BoundingBox porDentro(PoolElementStructurePiece doceria) {
		return BoundingBox.fromCorners(naPlanta(doceria, 2, 1, 1), naPlanta(doceria, 7, 3, 7));
	}

	/** A Doceria em volta deste ponto, ou null se ele não estiver dentro da casa. É barato: o chunk já guarda isso. */
	public static @Nullable PoolElementStructurePiece doceriaEm(ServerLevel level, BlockPos onde) {
		@Nullable StructureStart vila = level.structureManager().getStructureWithPieceAt(onde, estrutura -> estrutura.is(VILA));
		if (vila == null) {
			return null;
		}
		PoolElementStructurePiece doceria = acharDoceria(vila);
		return doceria != null && porDentro(doceria).isInside(onde) ? doceria : null;
	}

	/**
	 * Um "processador" vê cada bloco de uma casa antes de ele ser colocado, e pode trocar por outro.
	 * É um .map() sobre os blocos. O jogo usa o mesmo truque para fazer portais de pedra-negra.
	 */
	public static final class TrocarMadeira implements StructureProcessor {
		private static final TrocarMadeira INSTANCIA = new TrocarMadeira();
		/** No JSON é só {"processor_type": "pacoca:trocar_madeira"}: não tem opções, então o codec é fixo. */
		public static final MapCodec<TrocarMadeira> CODEC = MapCodec.unit(INSTANCIA);

		private static final Map<Block, Block> TROCAS = new HashMap<>();

		static {
			for (String peca : new String[] {"planks", "log", "wood", "stairs", "slab", "fence", "fence_gate",
					"door", "trapdoor", "pressure_plate", "button", "leaves"}) {
				trocar("oak_" + peca, "cherry_" + peca);
			}
			trocar("stripped_oak_log", "stripped_cherry_log");
			trocar("stripped_oak_wood", "stripped_cherry_wood");
			// O amarelo da vila de planície vira rosa.
			for (String peca : new String[] {"wool", "carpet", "bed", "stained_glass_pane"}) {
				trocar("yellow_" + peca, "pink_" + peca);
			}
		}

		private static void trocar(String de, String para) {
			TROCAS.put(bloco(de), bloco(para));
		}

		private static Block bloco(String nome) {
			return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(nome));
		}

		@Override
		public StructureTemplate.@Nullable StructureBlockInfo processBlock(LevelReader level, BlockPos origem, BlockPos pivo, BlockPos posNaPlanta,
				StructureTemplate.StructureBlockInfo info, StructurePlaceSettings opcoes) {
			Block novo = TROCAS.get(info.state().getBlock());
			// withPropertiesOf copia as propriedades: a escada continua virada para o mesmo lado.
			return novo == null ? info : new StructureTemplate.StructureBlockInfo(info.pos(), novo.withPropertiesOf(info.state()), info.nbt());
		}

		@Override
		public MapCodec<TrocarMadeira> codec() {
			return CODEC;
		}
	}

	/**
	 * A casa é plana, mas as ruas acompanham o terreno: num morro, a rua ficava blocos abaixo da porta e não dava
	 * para subir. Este processador olha a altura do chão logo depois de cada saída e faz a escada que faltar.
	 * O finalizeProcessing roda uma vez, com a lista inteira de blocos (como um último .then() depois do .map()).
	 */
	public static final class DegrausDaDoceria implements StructureProcessor {
		private static final DegrausDaDoceria INSTANCIA = new DegrausDaDoceria();
		public static final MapCodec<DegrausDaDoceria> CODEC = MapCodec.unit(INSTANCIA);

		/** Uma saída: a célula mais perto da casa (no meio da largura) e para que lado ela vai, na planta. */
		private record Saida(int x, int z, Direction paraFora) {
		}

		private static final List<Saida> SAIDAS = List.of(
				new Saida(-1, 4, Direction.WEST), new Saida(-1, 2, Direction.NORTH), new Saida(-1, 12, Direction.SOUTH));
		private static final int COMPRIMENTO = 3;
		/** Até onde limpar para cima, e quanta terra pôr embaixo para o degrau não ficar no ar. */
		private static final int ALTURA_LIVRE = 6, ATERRO = 4;

		@Override
		public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos origem, BlockPos pivo,
				List<StructureTemplate.StructureBlockInfo> originais, List<StructureTemplate.StructureBlockInfo> prontos, StructurePlaceSettings opcoes) {
			Map<BlockPos, BlockState> novos = new HashMap<>();
			for (Saida saida : SAIDAS) {
				fazerSaida(level, origem, opcoes, saida, novos);
			}
			List<StructureTemplate.StructureBlockInfo> todos = new ArrayList<>(prontos);
			todos.removeIf(info -> novos.containsKey(info.pos()));
			novos.forEach((pos, estado) -> todos.add(new StructureTemplate.StructureBlockInfo(pos, estado, null)));
			return todos;
		}

		private static void fazerSaida(ServerLevelAccessor level, BlockPos origem, StructurePlaceSettings opcoes, Saida saida, Map<BlockPos, BlockState> novos) {
			BlockPos rua = noMundo(origem, opcoes, saida, COMPRIMENTO, 0, 0);
			// O mundo é gerado aos pedaços (chunks), e só dá para olhar os vizinhos do pedaço de agora.
			// Se nenhuma parte da saída cai nele, outro pedaço cuida dela.
			BoundingBox pedaco = opcoes.getBoundingBox();
			if (pedaco != null && !pedaco.intersects(BoundingBox.fromCorners(
					noMundo(origem, opcoes, saida, 0, -1, 0), noMundo(origem, opcoes, saida, COMPRIMENTO - 1, 1, 0)).inflatedBy(0, 64, 0))) {
				return;
			}
			// A mesma conta que o jogo faz para assentar a rua no terreno.
			Heightmap.Types tipo = level instanceof ServerLevel ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
			int desnivel = level.getHeight(tipo, rua.getX(), rua.getZ()) - 1 - rua.getY();
			if (Math.abs(desnivel) > COMPRIMENTO + 1) { // (+1: o último bloco dá para pular)
				desnivel = 0; // paredão ou precipício: a escada não chegaria a lugar nenhum
			}
			int degraus = Math.min(COMPRIMENTO, Math.abs(desnivel));

			for (int passo = 0; passo < COMPRIMENTO; passo++) {
				int altura; // do bloco em que se pisa, contando a partir do chão da casa
				BlockState piso;
				if (desnivel < 0) { // desce: os degraus vêm logo depois da casa
					boolean degrau = passo < degraus;
					altura = degrau ? -passo : -degraus;
					piso = degrau ? escada(saida.paraFora().getOpposite()) : Blocks.DIRT_PATH.defaultBlockState();
				} else { // sobe (ou é plano): os degraus ficam na ponta, perto da rua
					altura = Math.max(0, passo + 1 - (COMPRIMENTO - degraus));
					piso = altura > 0 ? escada(saida.paraFora()) : Blocks.DIRT_PATH.defaultBlockState();
				}
				for (int lado = -1; lado <= 1; lado++) {
					for (int y = altura - ATERRO; y <= ALTURA_LIVRE; y++) {
						BlockState estado = y < altura ? Blocks.DIRT.defaultBlockState() : y == altura ? piso : Blocks.AIR.defaultBlockState();
						novos.put(noMundo(origem, opcoes, saida, passo, lado, y), estado);
					}
				}
			}
		}

		/** Virada para onde ela sobe. O jogo gira a escada junto com a casa depois. */
		private static BlockState escada(Direction sobePara) {
			return Blocks.CHERRY_STAIRS.defaultBlockState().setValue(StairBlock.FACING, sobePara);
		}

		private static BlockPos noMundo(BlockPos origem, StructurePlaceSettings opcoes, Saida saida, int passo, int lado, int y) {
			BlockPos naPlanta = new BlockPos(saida.x() + ENTRADA, y, saida.z())
					.relative(saida.paraFora(), passo).relative(saida.paraFora().getClockWise(), lado);
			return StructureTemplate.calculateRelativePosition(opcoes, naPlanta).offset(origem);
		}

		@Override
		public MapCodec<DegrausDaDoceria> codec() {
			return CODEC;
		}
	}

	/**
	 * As ruas se assentam no terreno, bloco por bloco. Numa encosta, um pedaço de rua podia cair dentro de uma
	 * casa e trocar o piso dela por terra. Aqui a rua pula as colunas onde já existe construção.
	 */
	public static final class RuaDesviaDeCasa implements StructureProcessor {
		private static final RuaDesviaDeCasa INSTANCIA = new RuaDesviaDeCasa();
		public static final MapCodec<RuaDesviaDeCasa> CODEC = MapCodec.unit(INSTANCIA);
		/** Quanto olhar para baixo e para cima do terreno, à procura de construção. */
		private static final int PARA_BAIXO = 6, PARA_CIMA = 6;

		@Override
		public StructureTemplate.@Nullable StructureBlockInfo processBlock(LevelReader level, BlockPos origem, BlockPos pivo, BlockPos posNaPlanta,
				StructureTemplate.StructureBlockInfo info, StructurePlaceSettings opcoes) {
			BlockPos pos = info.pos();
			BoundingBox pedaco = opcoes.getBoundingBox();
			if (pedaco != null && (pos.getX() < pedaco.minX() || pos.getX() > pedaco.maxX() || pos.getZ() < pedaco.minZ() || pos.getZ() > pedaco.maxZ())) {
				return info; // fora do pedaço do mundo que está sendo gerado: não vai ser colocado agora
			}
			Heightmap.Types tipo = level instanceof ServerLevel ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
			int chao = level.getHeight(tipo, pos.getX(), pos.getZ()) - 1;
			for (int y = chao - PARA_BAIXO; y <= chao + PARA_CIMA; y++) {
				if (ehConstrucao(level.getBlockState(new BlockPos(pos.getX(), y, pos.getZ())))) {
					return null; // null = não coloca este bloco
				}
			}
			return info;
		}

		private static boolean ehConstrucao(BlockState estado) {
			return estado.is(BlockTags.PLANKS) || estado.is(BlockTags.STAIRS) || estado.is(BlockTags.FENCES)
					|| estado.is(Blocks.STONE_BRICKS) || estado.is(Blocks.COBBLESTONE) || estado.is(BlockTags.TERRACOTTA)
					|| estado.is(Blocks.SUGAR_CANE) || estado.is(Blocks.FARMLAND);
		}

		@Override
		public MapCodec<RuaDesviaDeCasa> codec() {
			return CODEC;
		}
	}
}
