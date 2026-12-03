package com.estie.arcanetweaks.config;

import com.electronwill.nightconfig.core.UnmodifiableCommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.estie.arcanetweaks.ArcaneTweaks;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.*;

public class SaintsDragonVariantConfigLoader {
    private static final String FILE_NAME = "saints_dragon_variants.toml";
    private static final Map<ResourceLocation, List<DragonVariantConfig>> CONFIG = new HashMap<>();
    
    public static void init() {
        File file = FMLPaths.CONFIGDIR.get().resolve(ArcaneTweaks.MODID).resolve(FILE_NAME).toFile();
        
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
                writeDefaults(file);
            } catch (IOException e) {
                return;
            }
        }
        loadConfig(file);
    }
    
    private static void writeDefaults(File file) {
        String defaultToml = """
        # Define which Saint's Dragon variants may spawn in which biomes
        # Useful tags:
        # weight - how likely each variant is to be chosen if multiple are allowed for the same biome. 0 = off, default = 1
        # isTag - if the string should match biome tags instead of biome ids
        
        [[saints_dragon_variants]]
        dragonId = "saintsdragons:ignivorus"
        biomeId = "minecraft:plains"
        
            [[saints_dragon_variants.candidates]]
            variantId = "saintsdragons:crimson"
        
        [[saints_dragon_variants]]
        dragonId = "saintsdragons:cindervane"
        biomeId = "forge:is_hot"
        isTag = true
        
            [[saints_dragon_variants.candidates]]
            variantId = "saintsdragons:alpine"
        
            [[saints_dragon_variants.candidates]]
            variantId = "saintsdragons:piebald"
            weight = 2
        """;
        
        try {
            Files.writeString(file.toPath(), defaultToml, StandardOpenOption.APPEND);
        } catch (IOException e) {
            ArcaneTweaks.LOGGER.error("Could not write default saint's dragon variants config!", e);
        }
    }
    
    private static void loadConfig(File file) {
        CONFIG.clear();
        
        try {
            CommentedFileConfig toml = CommentedFileConfig.builder(file.toPath())
                    .sync()
                    .build();
            
            toml.load();
            
            List<? extends UnmodifiableCommentedConfig> dragons = toml.get("saints_dragon_variants");
            
            if (dragons == null) {
                ArcaneTweaks.LOGGER.warn("No saint's dragon variants found in config!");
                toml.close();
                return;
            }
            
            for (UnmodifiableCommentedConfig dragon : dragons) {
                try {
                    ResourceLocation dragonId = new ResourceLocation(dragon.get("dragonId"));
                    ResourceLocation biomeId = new ResourceLocation(dragon.get("biomeId"));
                    
                    boolean isTag = dragon.getOrElse("isTag", false);
                    
                    List<DragonVariantConfig.WeightedVariant> candidates = new ArrayList<>();
                    
                    List<? extends UnmodifiableCommentedConfig> candidateConfigs = dragon.get("candidates");
                    
                    if (candidateConfigs != null) {
                        for (UnmodifiableCommentedConfig candidate : candidateConfigs) {
                            ResourceLocation variantId = new ResourceLocation(candidate.get("variantId"));
                            
                            int weight = candidate.getOrElse("weight", 1);
                            
                            if (weight < 0) {
                                ArcaneTweaks.LOGGER.warn("Ignoring variant {} for dragon {}: negative weight {}", variantId, dragonId, weight);
                                continue;
                            }
                            
                            if (weight > 0) candidates.add(new DragonVariantConfig.WeightedVariant(variantId, weight));
                        }
                    }
                    
                    CONFIG.computeIfAbsent(dragonId, k -> new ArrayList<>())
                            .add(new DragonVariantConfig(biomeId, isTag, List.copyOf(candidates)));
                    
                } catch (Exception e) {
                    ArcaneTweaks.LOGGER.warn("Skipping invalid saint's dragon variant entry: {}", e.getMessage());
                }
            }
            
            toml.close();
            
            int total = CONFIG.values().stream().mapToInt(List::size).sum();
            ArcaneTweaks.LOGGER.info("Loaded {} saint's dragon variant entries for {} dragons.", total, CONFIG.size());
            
        } catch (Exception e) {
            ArcaneTweaks.LOGGER.error("Could not load saint's dragon variants config!", e);
        }
    }
    
    public static Map<ResourceLocation, List<DragonVariantConfig>> getConfig() {
        return Collections.unmodifiableMap(CONFIG);
    }
    
    public record DragonVariantConfig(ResourceLocation biomeId, boolean isTag, List<WeightedVariant> candidates) {
        public boolean matches(Holder<Biome> biome) {
            return isTag ? biome.is(TagKey.create(Registries.BIOME, biomeId)) : biome.is(biomeId);
        }
        public record WeightedVariant(ResourceLocation variantId, int weight) {}
    }
}
