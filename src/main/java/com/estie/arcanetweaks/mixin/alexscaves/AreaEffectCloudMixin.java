package com.estie.arcanetweaks.mixin.alexscaves;

import com.estie.arcanetweaks.util.TOUtils;
import com.github.alexmodguy.alexscaves.server.entity.living.GammaroachEntity;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Map;

@Mixin(AreaEffectCloud.class)
public class AreaEffectCloudMixin {
    //potentially unnecessary but had some random complications
    @Shadow @Final private Map<Entity, Integer> victims;
    
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"
            ),
            remap = false
    )
    private boolean replaceGammaroachIrradiation(LivingEntity target, MobEffectInstance effect, Entity source) {
        AreaEffectCloud cloud = (AreaEffectCloud)(Object)this;
        
        LivingEntity owner = cloud.getOwner(); //so nobody bothered setting it huh
        
        if (owner instanceof GammaroachEntity && effect.getEffect() == ACEffectRegistry.IRRADIATED.get()) {
            TOUtils.tryStackLesserIrradiated(target, effect.getDuration());
            victims.remove(target);
            return true;
        }
        
        return target.addEffect(effect, source);
    }
}