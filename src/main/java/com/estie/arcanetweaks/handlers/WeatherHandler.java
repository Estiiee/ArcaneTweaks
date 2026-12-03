package com.estie.arcanetweaks.handlers;

import cn.leolezury.eternalstarlight.common.data.ESDimensions;
import com.estie.arcanecontent.init.ArcaneSounds;
import com.estie.arcanetweaks.config.Config;
import com.estie.arcanetweaks.mixin.vanilla.LevelAccessorArcane;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public class WeatherHandler {
    
    //more frequent thundering in Starlight, no standalone rain
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;
        if (!level.dimension().equals(ESDimensions.STARLIGHT_KEY)) return;
        
        StormData data = StormData.get(level);
        if (data.timer < 0) { data.timer = rollDelay(level); data.setDirty(); }
        
        if (--data.timer <= 0) {
            data.storming = !data.storming;
            data.timer = data.storming
                    ? UniformInt.of(Config.starlightThunderMinDuration, Config.starlightThunderMaxDuration).sample(level.random)
                    : rollDelay(level);
            data.setDirty();
        }
        
        LevelAccessorArcane acc = (LevelAccessorArcane) level;
        float step = data.storming ? 0.01F : -0.01F;
      
        float oldRain = acc.arcanetweaks$getRain();
        float oldThunder = acc.arcanetweaks$getThunder();
        
        acc.arcanetweaks$setORain(oldRain);
        acc.arcanetweaks$setOThunder(oldThunder);
        acc.arcanetweaks$setRain(Mth.clamp(oldRain + step, 0F, 1F));
        acc.arcanetweaks$setThunder(Mth.clamp(oldThunder + step, 0F, 1F));
        
        if (acc.arcanetweaks$getORain() != acc.arcanetweaks$getRain()) {
            level.getServer().getPlayerList().broadcastAll(
                    new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                            acc.arcanetweaks$getRain()), level.dimension());
        }
        if (acc.arcanetweaks$getOThunder() != acc.arcanetweaks$getThunder()) {
            level.getServer().getPlayerList().broadcastAll(
                    new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE,
                            acc.arcanetweaks$getThunder()), level.dimension());
        }
    }
    
    private static int rollDelay(ServerLevel level) {
        return UniformInt.of(Config.starlightThunderMinInterval, Config.starlightThunderMaxInterval).sample(level.random);
    }
    
    private static class StormData extends SavedData {
        public boolean storming;
        public int timer = -1;
        
        public static StormData load(CompoundTag tag) {
            StormData d = new StormData();
            d.storming = tag.getBoolean("storming");
            d.timer = tag.getInt("timer");
            return d;
        }
        
        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("storming", storming);
            tag.putInt("timer", timer);
            return tag;
        }
        
        public static StormData get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(StormData::load, StormData::new, "arcanetweaks_storm");
        }
    }
    
    @Mod.EventBusSubscriber(value = Dist.CLIENT)
    public static class Client {
      
        @SubscribeEvent
        public static void onPlaySound(PlaySoundEvent e) {
            SoundInstance s = e.getSound();
            if (s == null) return;
            
            Level level = Minecraft.getInstance().level;
            if (level == null || !level.dimension().equals(ESDimensions.STARLIGHT_KEY)) return;
            
            if (s.getLocation().equals(SoundEvents.LIGHTNING_BOLT_THUNDER.getLocation())) {
                RandomSource rand = RandomSource.create();
                e.setSound(new SimpleSoundInstance(
                        ArcaneSounds.STARLIGHT_THUNDER.get(), SoundSource.WEATHER,
                        10000.0F, 0.8F + rand.nextFloat() * 0.2F, rand,
                        s.getX(), s.getY(), s.getZ()));
            }
        }
    }
}