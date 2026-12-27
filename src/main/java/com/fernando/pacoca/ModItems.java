package com.fernando.pacoca;

import java.util.Map;
import java.util.function.Function;

import com.fernando.pacoca.treino.AparelhoItem;
import com.fernando.pacoca.treino.Aparelhos;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/**
 * Todos os itens do mod ficam aqui.
 * "final class" + construtor privado = um módulo só com membros estáticos (como um arquivo TS que só exporta consts).
 */
public final class ModItems {
	private ModItems() {}

	// Quanto a paçoca alimenta: 4 = dois "pernis" da barra de fome.
	private static final FoodProperties PACOCA_FOOD = new FoodProperties.Builder()
			.nutrition(4)
			.saturationModifier(0.3f)
			.alwaysEdible() // dá para comer mesmo de barriga cheia (é doce, sempre cabe)
			.build();

	// O que acontece ao comer: Velocidade I por 10 segundos (200 ticks; o jogo roda a 20 ticks/s).
	private static final Consumable PACOCA_CONSUMABLE = Consumables.defaultFood()
			.consumeSeconds(1.0f) // come mais rápido que o normal (1,6 s)
			.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0), 1.0f))
			.build();

	public static final Item PACOCA = register(
			"pacoca",
			Item::new,
			new Item.Properties().food(PACOCA_FOOD, PACOCA_CONSUMABLE));

	// Ao comer: Queda Lenta por 5 s, para não tomar dano de queda depois do pulo.
	private static final Consumable PACOCA_PICANTE_CONSUMABLE = Consumables.defaultFood()
			.consumeSeconds(1.0f)
			.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0), 1.0f))
			.build();

	// Aqui a "fábrica" é PacocaPicanteItem::new, então o item criado é da NOSSA classe, não um Item comum.
	public static final PacocaPicanteItem PACOCA_PICANTE = register(
			"pacoca_picante",
			PacocaPicanteItem::new,
			new Item.Properties().food(PACOCA_FOOD, PACOCA_PICANTE_CONSUMABLE));

	// Paçoca Dourada: só o Doceiro mestre (nível 5) vende. Regeneração II, Absorção e Velocidade.
	private static final FoodProperties PACOCA_DOURADA_FOOD = new FoodProperties.Builder()
			.nutrition(8)
			.saturationModifier(1.2f)
			.alwaysEdible()
			.build();

	private static final Consumable PACOCA_DOURADA_CONSUMABLE = Consumables.defaultFood()
			.onConsume(new ApplyStatusEffectsConsumeEffect(java.util.List.of(
					new MobEffectInstance(MobEffects.REGENERATION, 200, 1),
					new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1),
					new MobEffectInstance(MobEffects.SPEED, 600, 0))))
			.build();

	public static final Item PACOCA_DOURADA = register(
			"pacoca_dourada",
			Item::new,
			new Item.Properties()
					.food(PACOCA_DOURADA_FOOD, PACOCA_DOURADA_CONSUMABLE)
					.rarity(Rarity.RARE) // nome em azul
					.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)); // brilho de encantado

	// Pé de Moleque: duro de morder, deixa você duro de derrubar. Resistência I por 10 s.
	private static final Consumable PE_DE_MOLEQUE_CONSUMABLE = Consumables.defaultFood()
			.consumeSeconds(2.0f) // crocante: demora mais para mastigar
			.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0), 1.0f))
			.build();

	public static final Item PE_DE_MOLEQUE = register(
			"pe_de_moleque",
			Item::new,
			new Item.Properties().food(PACOCA_FOOD, PE_DE_MOLEQUE_CONSUMABLE));

	// Brigadeiro: pequeno (alimenta pouco), mas o açúcar dá energia. Pressa I por 30 s (minera mais rápido).
	private static final FoodProperties BRIGADEIRO_FOOD = new FoodProperties.Builder()
			.nutrition(2)
			.saturationModifier(0.2f)
			.alwaysEdible()
			.build();

	private static final Consumable BRIGADEIRO_CONSUMABLE = Consumables.defaultFood()
			.consumeSeconds(0.8f) // uma bocada só
			.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HASTE, 600, 0), 1.0f))
			.build();

	public static final Item BRIGADEIRO = register(
			"brigadeiro",
			Item::new,
			new Item.Properties().food(BRIGADEIRO_FOOD, BRIGADEIRO_CONSUMABLE));

	// ---------- Comida fit (Maldição do Açúcar, passo 6) ----------
	// Matam a fome sem engordar e dão um pouco de saúde (isso fica no ComidaFit).
	// Com a maldição, só dá para comer algumas por dia.

	// Paçoca Fit: a paçoca sem açúcar. Alimenta como a paçoca, mas sacia mais e não dá o "pico" de Velocidade.
	public static final Item PACOCA_FIT = register(
			"pacoca_fit",
			Item::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).build()));

	// Salada de Frutas: vem numa tigela, que volta para o inventário quando você termina (usingConvertsTo).
	public static final Item SALADA_DE_FRUTAS = register(
			"salada_de_frutas",
			Item::new,
			new Item.Properties()
					.stacksTo(1)
					.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).build())
					.usingConvertsTo(Items.BOWL));

	// Tapioca: enche bem. Recheio de ovo.
	public static final Item TAPIOCA = register(
			"tapioca",
			Item::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8f).build()));

	/**
	 * Tênis de Corrida (Maldição do Açúcar, passo 5): uma bota que conta como armadura de couro
	 * (1 de proteção), deixa 10% mais rápido e faz a corrida queimar 50% a mais de peso
	 * (essa parte fica no PesoDoJogador, que olha se o jogador está com ele nos pés).
	 *
	 * ArmorMaterial é a "ficha técnica" de um tipo de armadura: durabilidade, proteção de cada peça,
	 * som ao vestir, com o que conserta e qual desenho usar no corpo do jogador (o "equipment asset").
	 */
	private static final ArmorMaterial TENIS_MATERIAL = new ArmorMaterial(
			13,                                              // durabilidade (multiplicada pelo tipo de peça)
			Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 2, ArmorType.CHESTPLATE, 3, ArmorType.HELMET, 1, ArmorType.BODY, 3),
			15,                                              // facilidade de encantar
			SoundEvents.ARMOR_EQUIP_LEATHER,
			0f, 0f,                                          // resistência extra e resistência a empurrão
			ItemTags.REPAIRS_LEATHER_ARMOR,                  // conserta com couro na bigorna
			ResourceKey.create(EquipmentAssets.ROOT_ID, PacocaMod.id("tenis_de_corrida"))); // assets/pacoca/equipment/tenis_de_corrida.json

	public static final Item TENIS_DE_CORRIDA = register(
			"tenis_de_corrida",
			Item::new,
			new Item.Properties()
					.humanoidArmor(TENIS_MATERIAL, ArmorType.BOOTS)
					// humanoidArmor já põe a proteção; somamos a velocidade por cima.
					.attributes(TENIS_MATERIAL.createAttributes(ArmorType.BOOTS).withModifierAdded(
							Attributes.MOVEMENT_SPEED,
							new AttributeModifier(PacocaMod.id("tenis_de_corrida"), 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
							EquipmentSlotGroup.FEET)));

	// ---------- Mais comida fit (liberada com o título Ativo) ----------
	public static final Item ACAI = register(
			"acai",
			Item::new,
			new Item.Properties().stacksTo(1)
					.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).build())
					.usingConvertsTo(Items.BOWL));

	public static final Item FRANGO_COM_BATATA_DOCE = register(
			"frango_com_batata_doce",
			Item::new,
			new Item.Properties().stacksTo(1)
					.food(new FoodProperties.Builder().nutrition(8).saturationModifier(1.0f).build())
					.usingConvertsTo(Items.BOWL));

	// A vitamina vem num copo (garrafa de vidro) e é bebida, não mordida: Consumables.defaultDrink().
	public static final Item VITAMINA = register(
			"vitamina",
			Item::new,
			new Item.Properties().stacksTo(16)
					.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6f).build(), Consumables.defaultDrink().build())
					.usingConvertsTo(Items.GLASS_BOTTLE));

	// ---------- Academia e Treino Funcional (passo 7) ----------
	// Os aparelhos de mão: botão direito = uma repetição (veja treino.AparelhoItem).
	public static final Item HALTERES = register(
			"halteres",
			props -> new AparelhoItem(props, Aparelhos.HALTERES),
			new Item.Properties().stacksTo(1));

	public static final Item KETTLEBELL = register(
			"kettlebell",
			props -> new AparelhoItem(props, Aparelhos.KETTLEBELL),
			new Item.Properties().stacksTo(1));

	// Os acessórios não fazem nada sozinhos: o Treino olha se o jogador está com eles.
	/** Na outra mão (Shift+F ou arrastando para o escudo): o treino gasta metade da fome. */
	public static final Item GARRAFINHA = register("garrafinha", Item::new, new Item.Properties().stacksTo(1));
	/** Em qualquer lugar do inventário: a academia rende 25% a mais. */
	public static final Item STRAP = register("strap", Item::new, new Item.Properties().stacksTo(1));
	/** Em qualquer lugar do inventário: mostra batimentos, peso e saúde no canto da tela. */
	public static final Item RELOGIO_ESPORTIVO = register("relogio_esportivo", Item::new, new Item.Properties().stacksTo(1));

	/** Cinto de Levantar: veste nas calças. O Treino Funcional rende 25% a mais. */
	private static final ArmorMaterial CINTO_MATERIAL = new ArmorMaterial(
			15,
			Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 2, ArmorType.CHESTPLATE, 3, ArmorType.HELMET, 1, ArmorType.BODY, 3),
			15,
			SoundEvents.ARMOR_EQUIP_LEATHER,
			0f, 0f,
			ItemTags.REPAIRS_LEATHER_ARMOR,
			ResourceKey.create(EquipmentAssets.ROOT_ID, PacocaMod.id("cinto_de_levantar")));

	public static final Item CINTO_DE_LEVANTAR = register(
			"cinto_de_levantar",
			Item::new,
			new Item.Properties().humanoidArmor(CINTO_MATERIAL, ArmorType.LEGGINGS));

	public static final ReceitaDaVovoItem RECEITA_DA_VOVO = register(
			"receita_da_vovo",
			ReceitaDaVovoItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
					// Sem isto, o jogo escreveria "por ... / Original" embaixo do nome, como num livro assinado.
					.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.WRITTEN_BOOK_CONTENT, true)));

	/**
	 * Registra um item no registro global do jogo.
	 * Function<Item.Properties, T> é o equivalente Java de (props: Item.Properties) => T.
	 * "Item::new" é uma referência ao construtor, tipo (props) => new Item(props).
	 */
	private static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, PacocaMod.id(name));
		T item = factory.apply(properties.setId(key));
		Registry.register(BuiltInRegistries.ITEM, key, item);
		return item;
	}

	/**
	 * Chamado no onInitialize(). Além de forçar o carregamento desta classe (o que registra os itens acima),
	 * coloca a paçoca na aba "Comidas e Bebidas" do modo criativo.
	 */
	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS)
				.register(output -> {
					output.accept(PACOCA);
					output.accept(PACOCA_PICANTE);
					output.accept(PACOCA_DOURADA);
					output.accept(PE_DE_MOLEQUE);
					output.accept(BRIGADEIRO);
					output.accept(PACOCA_FIT);
					output.accept(SALADA_DE_FRUTAS);
					output.accept(TAPIOCA);
					output.accept(ACAI);
					output.accept(FRANGO_COM_BATATA_DOCE);
					output.accept(VITAMINA);
				});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
				.register(output -> {
					output.accept(TENIS_DE_CORRIDA);
					output.accept(CINTO_DE_LEVANTAR);
				});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> {
					output.accept(HALTERES);
					output.accept(KETTLEBELL);
					output.accept(GARRAFINHA);
					output.accept(STRAP);
					output.accept(RELOGIO_ESPORTIVO);
				});
	}
}
