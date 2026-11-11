package com.estie.arcanetweaks.compat.create;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class MechanicalCraftingRecipeWriter {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    
    private MechanicalCraftingRecipeWriter() {}
    
    public static String generate(ItemStack[][] cells, int cols, int rows, ItemStack result, int count, boolean mirrored) {
        if (result.isEmpty()) {
            throw new IllegalArgumentException("Set a result first: carry an item and click the gold slot.");
        }
        
        //trim to the bounding box of used cells (the game shrinks patterns on load anyway).
        int minR = Integer.MAX_VALUE, maxR = -1, minC = Integer.MAX_VALUE, maxC = -1;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (cells[r][c].isEmpty()) continue;
                minR = Math.min(minR, r);
                maxR = Math.max(maxR, r);
                minC = Math.min(minC, c);
                maxC = Math.max(maxC, c);
            }
        }
        if (maxR < 0) {
            throw new IllegalArgumentException("The grid is empty.");
        }
        
        Map<ResourceLocation, Character> keys = new LinkedHashMap<>();
        Set<Character> used = new HashSet<>();
        JsonArray pattern = new JsonArray();
        
        for (int r = minR; r <= maxR; r++) {
            StringBuilder row = new StringBuilder();
            for (int c = minC; c <= maxC; c++) {
                ItemStack stack = cells[r][c];
                if (stack.isEmpty()) {
                    row.append(' ');
                    continue;
                }
                ResourceLocation id = idOf(stack);
                Character key = keys.get(id);
                if (key == null) {
                    key = pickKey(id, used);
                    keys.put(id, key);
                }
                row.append(key.charValue());
            }
            pattern.add(row.toString());
        }
        
        JsonObject keyObj = new JsonObject();
        for (Map.Entry<ResourceLocation, Character> e : keys.entrySet()) {
            JsonObject ingredient = new JsonObject();
            ingredient.addProperty("item", e.getKey().toString());
            keyObj.add(String.valueOf(e.getValue().charValue()), ingredient);
        }
        
        JsonObject res = new JsonObject();
        res.addProperty("count", count);
        res.addProperty("item", idOf(result).toString());
        
        JsonObject root = new JsonObject();
        root.addProperty("type", "create:mechanical_crafting");
        root.addProperty("acceptMirrored", mirrored);
        root.add("key", keyObj);
        root.add("pattern", pattern);
        root.add("result", res);
        return GSON.toJson(root);
    }
    
    /** Writes to <gamedir>/arcanetweaks/generated_recipes/<result_path>.json */
    public static Path save(String json, ItemStack result) throws IOException {
        ResourceLocation id = idOf(result);
        Path dir = FMLPaths.GAMEDIR.get().resolve("arcanetweaks").resolve("generated_recipes");
        Files.createDirectories(dir);
        Path file = dir.resolve(id.getPath().replace('/', '_') + ".json");
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file;
    }
    
    private static ResourceLocation idOf(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) {
            throw new IllegalArgumentException("Unregistered item: " + stack);
        }
        return id;
    }
    
    /** Mnemonic key: first free letter/digit of the item path, then A-Z, a-z, 0-9. */
    private static char pickKey(ResourceLocation id, Set<Character> used) {
        for (char ch : id.getPath().toCharArray()) {
            char up = Character.toUpperCase(ch);
            if (up < 128 && Character.isLetterOrDigit(up) && used.add(up)) return up;
        }
        for (char c = 'A'; c <= 'Z'; c++) if (used.add(c)) return c;
        for (char c = 'a'; c <= 'z'; c++) if (used.add(c)) return c;
        for (char c = '0'; c <= '9'; c++) if (used.add(c)) return c;
        throw new IllegalArgumentException("Too many distinct items for single-character keys.");
    }
}