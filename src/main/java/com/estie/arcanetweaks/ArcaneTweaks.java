package com.estie.arcanetweaks;

import com.Polarice3.Goety.api.ritual.RitualType;
import com.estie.arcanecontent.init.ArcaneBiomeSources;
import com.estie.arcanecontent.init.ArcaneBiomes;
import com.estie.arcanecontent.world.district.ClimateReplacementManager;
import com.estie.arcanetweaks.bossbehavior.BossBehaviorRegistry;
import com.estie.arcanetweaks.client.renderer.dimensioneffects.EndSkyboxEffects;
import com.estie.arcanetweaks.command.ArcaneClientCommands;
import com.estie.arcanetweaks.compat.alexscaves.BiomeConfigLoader;
import com.estie.arcanetweaks.compat.darkerdepths.BiomeFogConfigLoader;
import com.estie.arcanetweaks.compat.goety.ritualtype.AdeptNetherCustomRitualType;
import com.estie.arcanetweaks.compat.goety.ritualtype.DivineCommunionRitualType;
import com.estie.arcanetweaks.compat.goety.ritualtype.EndCustomRitualType;
import com.estie.arcanetweaks.compat.goety.ritualtype.ExpertNetherCustomRitualType;
import com.estie.arcanetweaks.compat.traveloptics.CustomImpactFramePresets;
import com.estie.arcanetweaks.config.Config;
import com.estie.arcanetweaks.config.SaintsDragonVariantConfigLoader;
import com.estie.arcanetweaks.config.UndergroundBiomeConfigLoader;
import com.estie.arcanetweaks.handlers.PacketHandler;
import com.estie.arcanetweaks.handlers.ResistanceHandler;
import com.estie.arcanetweaks.handlers.ResourceReloadHandler;
import com.estie.arcanetweaks.util.SpecialDeathMessages;
import com.estie.arcanetweaks.world.level.storage.loot.predicates.ModLootConditions;
import com.mojang.logging.LogUtils;
import net.miauczel.legendary_monsters.effect.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;
import org.betterx.betterend.client.render.BetterEndSkyEffect;
import org.slf4j.Logger;

@Mod(ArcaneTweaks.MODID)
public class ArcaneTweaks {
    public static final String MODID = "arcanetweaks";
    public static final String NAME = "ArcaneTweaks";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ArcaneTweaks(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        IEventBus forgeEventBus = MinecraftForge.EVENT_BUS;
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onRegister);
        forgeEventBus.addListener(this::reloadListener);
       
        if (FMLEnvironment.dist == Dist.CLIENT) ArcaneClientCommands.register(forgeEventBus);
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC, MODID + "/arcanetweaks.toml");
    }
    
    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            RitualType.addRitualType("end", new EndCustomRitualType());
            RitualType.addRitualType("adept_nether", new AdeptNetherCustomRitualType());
            RitualType.addRitualType("expert_nether", new ExpertNetherCustomRitualType());
            RitualType.addRitualType("divine_communion", new DivineCommunionRitualType());
            BossBehaviorRegistry.init();
            BiomeConfigLoader.init();
            UndergroundBiomeConfigLoader.init();
            SaintsDragonVariantConfigLoader.init();
            BiomeFogConfigLoader.init();
            PacketHandler.register();
            ResistanceHandler.init();
            CustomImpactFramePresets.init();
            ModEffects.SOUL_FRACTURE.get().addAttributeModifier(Attributes.MAX_HEALTH, "CB3F55D3-645C-4F38-A497-9C13A33DB5CF", -Config.soulFractureStrength, AttributeModifier.Operation.MULTIPLY_TOTAL);
            
            ClimateReplacementManager.register(
                    ClimateReplacementManager.ClimateReplacement
                            .builder(Biomes.STONY_SHORE)
                            .temperature(-Float.MAX_VALUE, -0.45F)
                            .replaceWith(ArcaneBiomes.HOWLING_GLACIERS)
                            .build()
            );
            
            //ReskillableGenerator.generateReskillableEntries();
            //ItemObliteratorGenerator.generateObliteratorBlacklist();
        });
    }
    
    private void reloadListener(AddReloadListenerEvent event) {
        event.addListener(new ResourceReloadHandler());
    }
    
    private void onRegister(RegisterEvent event) {
        event.register(Registries.BIOME_SOURCE, ArcaneBiomeSources::register);
        event.register(Registries.LOOT_CONDITION_TYPE, helper -> {helper.register(new ResourceLocation(ArcaneTweaks.MODID, "game_stage_per_player"), ModLootConditions.GAME_STAGE_PER_PLAYER);});
    }
    
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        
        @SubscribeEvent
        public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
            event.register(new ResourceLocation(MODID, "the_end_skybox"), new EndSkyboxEffects());
            event.register(new ResourceLocation("minecraft", "the_end"), new BetterEndSkyEffect());
        }
        
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                SpecialDeathMessages.init();
            });
        }
    }
}