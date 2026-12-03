package com.estie.arcanetweaks.mixin.vanilla;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Level.class)
public interface LevelAccessorArcane {
    @Accessor("rainLevel")    float arcanetweaks$getRain();
    @Accessor("rainLevel")    void  arcanetweaks$setRain(float v);
    @Accessor("oRainLevel")   float arcanetweaks$getORain();
    @Accessor("oRainLevel")   void  arcanetweaks$setORain(float v);
    
    @Accessor("thunderLevel")  float arcanetweaks$getThunder();
    @Accessor("thunderLevel")  void  arcanetweaks$setThunder(float v);
    @Accessor("oThunderLevel") float arcanetweaks$getOThunder();
    @Accessor("oThunderLevel") void  arcanetweaks$setOThunder(float v);
}