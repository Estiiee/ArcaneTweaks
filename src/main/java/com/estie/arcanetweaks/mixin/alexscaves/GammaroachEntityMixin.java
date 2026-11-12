package com.estie.arcanetweaks.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.server.entity.living.GammaroachEntity;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GammaroachEntity.class)
public class GammaroachEntityMixin {
    
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"
            )
    )
    private boolean markAndSpawn(Level level, Entity entity) {
        if (entity instanceof AreaEffectCloud cloud) cloud.setOwner((GammaroachEntity) (Object) this);
        return level.addFreshEntity(entity);
    }
}
