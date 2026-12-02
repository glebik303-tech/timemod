package com.krator.timemod;

import com.krator.timemod.block.TimePortalBlock;
import com.krator.timemod.entity.*;
import com.krator.timemod.item.*;
import com.krator.timemod.world.ClockworkFortressFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    private ModRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, KratorMod.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, KratorMod.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, KratorMod.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, KratorMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KratorMod.MODID);

    // ------------------------------------------------------------ БЛОКИ
    public static final RegistryObject<Block> CHRONO_ORE = BLOCKS.register("chrono_ore", () ->
            new DropExperienceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .strength(3.0F, 3.0F).requiresCorrectToolForDrops().lightLevel(s -> 6), UniformInt.of(2, 5)));
    public static final RegistryObject<Block> CHRONO_STONE = BLOCKS.register("chrono_stone", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CLOCKWORK_BRICKS = BLOCKS.register("clockwork_bricks", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(3.0F, 9.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CHRONO_BLOCK = BLOCKS.register("chrono_block", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> 8)));
    public static final RegistryObject<Block> PORTAL_FRAME = BLOCKS.register("portal_frame", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(25.0F, 1200.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops().lightLevel(s -> 7)));
    public static final RegistryObject<Block> TIME_PORTAL = BLOCKS.register("time_portal", () ->
            new TimePortalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission()
                    .strength(-1.0F).lightLevel(s -> 11).noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK)));

    // ------------------------------------------------------------ СУЩНОСТИ
    public static final RegistryObject<EntityType<ChronoWraith>> CHRONO_WRAITH = ENTITIES.register("chrono_wraith", () ->
            EntityType.Builder.of(ChronoWraith::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8)
                    .build("chrono_wraith"));
    public static final RegistryObject<EntityType<ClockworkSentinel>> CLOCKWORK_SENTINEL = ENTITIES.register("clockwork_sentinel", () ->
            EntityType.Builder.of(ClockworkSentinel::new, MobCategory.MONSTER).sized(0.7F, 2.0F).clientTrackingRange(8)
                    .build("clockwork_sentinel"));
    public static final RegistryObject<EntityType<TimeSpider>> TIME_SPIDER = ENTITIES.register("time_spider", () ->
            EntityType.Builder.of(TimeSpider::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(8)
                    .build("time_spider"));
    public static final RegistryObject<EntityType<ChronoGuardian>> CHRONO_GUARDIAN = ENTITIES.register("chrono_guardian", () ->
            EntityType.Builder.of(ChronoGuardian::new, MobCategory.MONSTER).sized(1.2F, 3.6F).fireImmune().clientTrackingRange(12)
                    .build("chrono_guardian"));

    // ------------------------------------------------------------ ПРЕДМЕТЫ
    public static final RegistryObject<Item> KRATOR_WAND = ITEMS.register("krator_wand", () ->
            new KratorWandItem(new Item.Properties().durability(48).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> CHRONO_SHARD = ITEMS.register("chrono_shard", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CHRONO_CRYSTAL = ITEMS.register("chrono_crystal", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CHRONO_INGOT = ITEMS.register("chrono_ingot", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CLOCKWORK_GEAR = ITEMS.register("clockwork_gear", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CHRONO_SWORD = ITEMS.register("chrono_sword", () ->
            new ChronoSwordItem(ModTiers.CHRONO, 3, -2.4F, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CHRONO_PICKAXE = ITEMS.register("chrono_pickaxe", () ->
            new PickaxeItem(ModTiers.CHRONO, 1, -2.8F, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> TIME_HOURGLASS = ITEMS.register("time_hourglass", () ->
            new TimeHourglassItem(new Item.Properties().durability(24).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> CHRONO_APPLE = ITEMS.register("chrono_apple", () ->
            new Item(new Item.Properties().rarity(Rarity.RARE).food(new FoodProperties.Builder()
                    .nutrition(6).saturationMod(1.0F).alwaysEat()
                    .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 2), 1.0F)
                    .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 1200, 1), 1.0F)
                    .effect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1.0F).build())));

    public static final RegistryObject<Item> CHRONO_ORE_ITEM = blockItem("chrono_ore", CHRONO_ORE);
    public static final RegistryObject<Item> CHRONO_STONE_ITEM = blockItem("chrono_stone", CHRONO_STONE);
    public static final RegistryObject<Item> CLOCKWORK_BRICKS_ITEM = blockItem("clockwork_bricks", CLOCKWORK_BRICKS);
    public static final RegistryObject<Item> CHRONO_BLOCK_ITEM = blockItem("chrono_block", CHRONO_BLOCK);
    public static final RegistryObject<Item> PORTAL_FRAME_ITEM = blockItem("portal_frame", PORTAL_FRAME);

    public static final RegistryObject<Item> WRAITH_EGG = ITEMS.register("chrono_wraith_spawn_egg", () ->
            new ForgeSpawnEggItem(CHRONO_WRAITH, 0x2B1A5E, 0x6FE3FF, new Item.Properties()));
    public static final RegistryObject<Item> SENTINEL_EGG = ITEMS.register("clockwork_sentinel_spawn_egg", () ->
            new ForgeSpawnEggItem(CLOCKWORK_SENTINEL, 0x707480, 0xE8BE46, new Item.Properties()));
    public static final RegistryObject<Item> SPIDER_EGG = ITEMS.register("time_spider_spawn_egg", () ->
            new ForgeSpawnEggItem(TIME_SPIDER, 0x221838, 0x5AE6FF, new Item.Properties()));
    public static final RegistryObject<Item> GUARDIAN_EGG = ITEMS.register("chrono_guardian_spawn_egg", () ->
            new ForgeSpawnEggItem(CHRONO_GUARDIAN, 0x96702D, 0x78FFFF, new Item.Properties()));

    // ------------------------------------------------------------ ГЕНЕРАЦИЯ
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CLOCKWORK_FORTRESS = FEATURES.register("clockwork_fortress", () ->
            new ClockworkFortressFeature(NoneFeatureConfiguration.CODEC));

    // ------------------------------------------------------------ ВКЛАДКА
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("krator_tab", () ->
            CreativeModeTab.builder().title(Component.translatable("itemGroup.krator"))
                    .icon(() -> new ItemStack(KRATOR_WAND.get()))
                    .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get()))).build());

    private static RegistryObject<Item> blockItem(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }
}
