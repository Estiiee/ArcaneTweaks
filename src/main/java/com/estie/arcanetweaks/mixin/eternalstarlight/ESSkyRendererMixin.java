package com.estie.arcanetweaks.mixin.eternalstarlight;

import cn.leolezury.eternalstarlight.common.client.renderer.world.ESSkyRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Set;

//just can't get enough of whimsy
@Mixin(ESSkyRenderer.class)
public abstract class ESSkyRendererMixin {
    
    @Unique
    private static final Set<ResourceLocation> arcanetweaks$NO_STARS = Set.of(
            new ResourceLocation("eternal_starlight", "starlight_taiga"),
            new ResourceLocation("eternal_starlight", "starlight_permafrost_forest"),
            new ResourceLocation("eternal_starlight", "permafrost_peaks")
    );
    @Unique private static final float arcanetweaks$FADE_SECONDS = 3.0F;
    @Unique private static float arcanetweaks$starAlpha = 1.0F;
    @Unique private static long arcanetweaks$lastNanos = 0L;
    
    @Redirect(
            method = "renderSky",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V",
                    ordinal = 3
            )
    )
    private static void fadeStars(float r, float g, float b, float a) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = arcanetweaks$lastNanos == 0L ? 0F : Math.min((now - arcanetweaks$lastNanos) / 1.0E9F, 0.1F);
        arcanetweaks$lastNanos = now;
        
        boolean hide = mc.level != null
                && mc.level.getBiome(mc.gameRenderer.getMainCamera().getBlockPosition())
                .unwrapKey()
                .map(k -> arcanetweaks$NO_STARS.contains(k.location()))
                .orElse(false);
        
        float target = hide ? 0F : 1F;
        float maxStep = dt / arcanetweaks$FADE_SECONDS;
        arcanetweaks$starAlpha += Mth.clamp(target - arcanetweaks$starAlpha, -maxStep, maxStep);
        
        float f = arcanetweaks$starAlpha;
        if (mc.level != null) f *= 1.0F - mc.level.getRainLevel(mc.getPartialTick());
        RenderSystem.setShaderColor(r * f, g * f, b * f, a * f);
    }
}