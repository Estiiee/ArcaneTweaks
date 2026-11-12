package com.estie.arcanetweaks.util;

import com.gametechbc.traveloptics.init.TravelopticsEffects;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

public final class TOUtils {
    private static final Map<LivingEntity, Integer> LAST_STACK = new WeakHashMap<>();
    
    public static void tryStackLesserIrradiated(LivingEntity entity, int duration) {
        MobEffectInstance lesserIrradiated = entity.getEffect(TravelopticsEffects.LESSER_IRRADIATED.get());
        int amplifier = lesserIrradiated != null ? lesserIrradiated.getAmplifier() : -1;
        
        if (entity.hasEffect(ACEffectRegistry.IRRADIATED.get())) entity.removeEffect(ACEffectRegistry.IRRADIATED.get());
        
        if (!LAST_STACK.containsKey(entity) || entity.tickCount - LAST_STACK.get(entity) >= 20) {
            entity.addEffect(new MobEffectInstance(TravelopticsEffects.LESSER_IRRADIATED.get(), duration, amplifier + 1));
            LAST_STACK.put(entity, entity.tickCount);
        }
    }
}