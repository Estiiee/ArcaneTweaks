package com.estie.arcanetweaks.mixin.vanilla;

import com.estie.arcanetweaks.util.LangRenamer;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

//more whimsy requests
@Mixin(ClientLanguage.class)
public abstract class ClientLanguageMixin {
    @Shadow @Final @Mutable
    private Map<String, String> storage;
    
    @Inject(method = "<init>", at = @At("RETURN"))
    private void arcane$rename(Map<String, String> map, boolean rtl, CallbackInfo ci) {
        Map<String, String> out = new HashMap<>(storage.size());
        storage.forEach((k, v) -> out.put(k, LangRenamer.apply(k, v)));
        storage = Collections.unmodifiableMap(out);
    }
}