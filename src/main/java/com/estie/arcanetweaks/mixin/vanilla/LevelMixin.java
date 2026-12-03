package com.estie.arcanetweaks.mixin.vanilla;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin {
    
    @Unique
    private static final ResourceKey<Biome> arcanetweaks$DEFILED_PLAINS =
            ResourceKey.create(Registries.BIOME, new ResourceLocation("defiled_lands_preborn", "defiled_plains"));
    
    @Inject(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void noFireInBiome(BlockPos pos, BlockState state, int flags, int depth, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() instanceof BaseFireBlock && ((Level) (Object) this).getBiome(pos).is(arcanetweaks$DEFILED_PLAINS)) cir.setReturnValue(false);
    }
}