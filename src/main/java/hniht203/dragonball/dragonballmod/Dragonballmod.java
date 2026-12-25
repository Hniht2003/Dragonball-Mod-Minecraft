package hniht203.dragonball.dragonballmod;

import hniht203.dragonball.dragonballmod.entity.GokuEntity;
import hniht203.dragonball.dragonballmod.entity.KiBlastEntity;
import hniht203.dragonball.dragonballmod.entity.KamehamehaEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import hniht203.dragonball.dragonballmod.entity.GenkiDamaEntity;

@Mod(Dragonballmod.MODID)
@Mod.EventBusSubscriber(modid = Dragonballmod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Dragonballmod {
    public static final String MODID = "dragonballmod";

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);

    // Đăng ký Goku
    public static final RegistryObject<EntityType<GokuEntity>> GOKU = ENTITIES.register("goku",
            () -> EntityType.Builder.of(GokuEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 2.4F).build("goku"));

    // Đăng ký Ki Blast (Vàng)
    public static final RegistryObject<EntityType<KiBlastEntity>> KI_BLAST = ENTITIES.register("ki_blast",
            () -> EntityType.Builder.<KiBlastEntity>of(KiBlastEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).build("ki_blast"));

    // Đăng ký Kamehameha (Xanh)
    public static final RegistryObject<EntityType<KamehamehaEntity>> KAMEHAMEHA_ENTITY = ENTITIES.register("kamehameha_entity",
            () -> EntityType.Builder.<KamehamehaEntity>of(KamehamehaEntity::new, MobCategory.MISC)
                    .sized(1.5F, 1.5F).build("kamehameha_entity"));

    public static final RegistryObject<EntityType<GenkiDamaEntity>> GENKI_DAMA = ENTITIES.register("genki_dama",
            () -> EntityType.Builder.<GenkiDamaEntity>of(GenkiDamaEntity::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F) // Kích thước hitbox của quả cầu
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("genki_dama"));



    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final RegistryObject<Item> GOKU_SPAWN_EGG = ITEMS.register("goku_spawn_egg",
            () -> new ForgeSpawnEggItem(GOKU, 0xff5500, 0x000000, new Item.Properties()));

    // ĐĂNG KÝ ÂM THANH
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);

    public static final RegistryObject<SoundEvent> GOKU_AURA = SOUND_EVENTS.register("goku_aura",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "goku_aura")));

    public static final RegistryObject<SoundEvent> KAMEHAMEHA = SOUND_EVENTS.register("kamehameha",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "kamehameha")));

    public static final RegistryObject<SoundEvent> TELEPORT = SOUND_EVENTS.register("teleport",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "teleport")));

    public static final RegistryObject<SoundEvent> KAIOKEN = SOUND_EVENTS.register("kaioken",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "kaioken")));

    public static final RegistryObject<SoundEvent> GENKIDAMA = SOUND_EVENTS.register("genkidama",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "genkidama")));

    public static final RegistryObject<SoundEvent> GOKU_PUNCH = SOUND_EVENTS.register("goku_punch",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "goku_punch")));

    public static final RegistryObject<SoundEvent> GOKU_SCREAM_SSJ1 = SOUND_EVENTS.register("goku_scream_ssj1",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "goku_scream_ssj1")));

    public static final RegistryObject<SoundEvent> HEAVY_PUNCH = SOUND_EVENTS.register("heavy_punch",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "heavy_punch")));

    public static final RegistryObject<SoundEvent> SSJ1 = SOUND_EVENTS.register("sound_aura_ssj",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_aura_ssj")));

    public static final RegistryObject<SoundEvent> SSJ1_REPEAT = SOUND_EVENTS.register("sound_aura_ssj_repeat",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_aura_ssj_repeat")));

    public static final RegistryObject<SoundEvent> SSJ2 = SOUND_EVENTS.register("sound_aura_ssj2",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_aura_ssj2")));

    public static final RegistryObject<SoundEvent> SSJ2_REPEAT = SOUND_EVENTS.register("sound_aura_ssj2_repeat",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_aura_ssj2_repeat")));

    public static final RegistryObject<SoundEvent> SSJ3 = SOUND_EVENTS.register("ssj3",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "ssj3")));

    public static final RegistryObject<SoundEvent> SSJG_REPEAT = SOUND_EVENTS.register("sound_aura_ssjg_repeat",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_aura_ssjg_repeat")));

    public static final RegistryObject<SoundEvent> OPENING_UI = SOUND_EVENTS.register("opening_ui",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "opening_ui")));

    public static final RegistryObject<SoundEvent> OPENING_UI_2 = SOUND_EVENTS.register("opening_ui_2",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "opening_ui_2")));

    public static final RegistryObject<SoundEvent> AURA_UI = SOUND_EVENTS.register("sound_aura_ui",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_aura_ui")));

    public static final RegistryObject<SoundEvent> OPENING_MUI = SOUND_EVENTS.register("opening_mui",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "opening_mui")));

    public static final RegistryObject<SoundEvent> OPENING_MUI_2 = SOUND_EVENTS.register("opening_mui_2",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "opening_mui_2")));

    public static final RegistryObject<SoundEvent> sound_MUI_roar = SOUND_EVENTS.register("sound_mui_roar",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_mui_roar")));

    public static final RegistryObject<SoundEvent> AURA_MUI = SOUND_EVENTS.register("sound_aura_mui",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "sound_aura_mui")));

    public static final RegistryObject<SoundEvent> MUI_PUNCH = SOUND_EVENTS.register("mui_punch",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "mui_punch")));

    public static final RegistryObject<SoundEvent> GOKU_PUNCHES = SOUND_EVENTS.register("goku_punches",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, "goku_punches")));

    public Dragonballmod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, hniht203.dragonball.dragonballmod.config.DbConfig.SPEC);
        modEventBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(GOKU_SPAWN_EGG);
        }
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GOKU.get(), GokuEntity.createAttributes().build());
    }
}