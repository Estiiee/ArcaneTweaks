package com.estie.arcanetweaks.mixin.alexscaves;

import com.estie.arcanetweaks.util.TOUtils;
import com.github.alexmodguy.alexscaves.server.entity.living.BrainiacEntity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrainiacEntity.class)
public class BrainiacEntityMixin {
    
    @Inject(method = "postAttackEffect", at = @At("HEAD"), cancellable = true, remap = false)
    private void swapForLesserIrradiated(LivingEntity entity, CallbackInfo ci) {
        if (entity != null && entity.isAlive()) TOUtils.tryStackLesserIrradiated(entity, 400);
        ci.cancel();
    }
}
