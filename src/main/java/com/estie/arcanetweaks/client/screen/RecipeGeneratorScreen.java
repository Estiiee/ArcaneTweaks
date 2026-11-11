package com.estie.arcanetweaks.client.screen;

import com.estie.arcanetweaks.ArcaneTweaks;
import com.estie.arcanetweaks.compat.create.MechanicalCraftingRecipeWriter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RecipeGeneratorScreen extends Screen {
    private static final int SLOT = 18;
    private static final int MIN = 2;
    private static final int MAX = 9;
    private static final int GRID_MAX = MAX * SLOT;
    private static final int PAL_COLS = 9;
    private static final int PAL_ROWS = 6;
    private static final int GAP = 14;
    private static final int TOTAL_W = GRID_MAX + GAP + PAL_COLS * SLOT;
    private static final int TOTAL_H = 14 + GRID_MAX + 6 + SLOT + 14;
    private static final Pattern SIZE = Pattern.compile("(\\d{1,3})(?:\\s*[xX*]\\s*(\\d{1,3}))?");
    
    private final ItemStack[][] cells = new ItemStack[MAX][MAX];
    private ItemStack result = ItemStack.EMPTY;
    private ItemStack carried = ItemStack.EMPTY;
    private int cols;
    private int rows;
    private boolean mirrored = true;
    private boolean inventoryMode;
    private String searchText = "";
    private String countText = "1";
    
    private final List<ItemStack> palette = new ArrayList<>();
    private List<ItemStack> allItems;
    private int scrollRow;
    
    private String status = "";
    private int statusColor = 0xAAAAAA;
    
    private int left, top, gridX, gridY, rightX, palX, palY, resultX, resultY;
    private EditBox sizeBox;
    private EditBox searchBox;
    private EditBox countBox;
    
    public RecipeGeneratorScreen(int cols, int rows) {
        super(Component.literal("Mechanical Crafting"));
        for (ItemStack[] row : cells) Arrays.fill(row, ItemStack.EMPTY);
        this.cols = Mth.clamp(cols, MIN, MAX);
        this.rows = Mth.clamp(rows, MIN, MAX);
    }
    
    @Override
    protected void init() {
        left = (width - TOTAL_W) / 2;
        top = (height - TOTAL_H) / 2;
        gridX = left;
        gridY = top + 14;
        rightX = left + GRID_MAX + GAP;
        palX = rightX;
        palY = gridY + 40;
        resultX = left;
        resultY = gridY + GRID_MAX + 6;
        
        addRenderableWidget(Button.builder(Component.literal("3x3"), b -> setSize(3, 3))
                .bounds(rightX, gridY, 34, 16).build());
        addRenderableWidget(Button.builder(Component.literal("5x5"), b -> setSize(5, 5))
                .bounds(rightX + 37, gridY, 34, 16).build());
        
        sizeBox = new EditBox(font, rightX + 74, gridY, 56, 16, Component.literal("Custom size"));
        sizeBox.setMaxLength(7);
        sizeBox.setFilter(s -> s.matches("[0-9xX*]*"));
        sizeBox.setHint(Component.literal("custom"));
        addRenderableWidget(sizeBox);
        
        addRenderableWidget(Button.builder(Component.literal("Set"), b -> applyCustomSize())
                .bounds(rightX + 133, gridY, 29, 16).build());
   
        searchBox = new EditBox(font, rightX, gridY + 20, GRID_MAX, 16, Component.literal("Search"));
        searchBox.setMaxLength(64);
        searchBox.setHint(Component.literal("Search items..."));
        searchBox.setValue(searchText);
        searchBox.setResponder(s -> {
            searchText = s;
            refreshPalette();
        });
        addRenderableWidget(searchBox);

        countBox = new EditBox(font, resultX + 28, resultY + 1, 28, 16, Component.literal("Count"));
        countBox.setMaxLength(2);
        countBox.setFilter(s -> s.matches("[0-9]*"));
        countBox.setValue(countText);
        countBox.setResponder(s -> countText = s);
        addRenderableWidget(countBox);
        
        addRenderableWidget(Button.builder(mirrorLabel(), b -> {
            mirrored = !mirrored;
            b.setMessage(mirrorLabel());
        }).bounds(resultX + 60, resultY, 102, SLOT).build());
        
        addRenderableWidget(Button.builder(Component.literal("Export"), b -> export())
                .bounds(rightX, resultY, 62, SLOT).build());
        addRenderableWidget(Button.builder(Component.literal("Clear"), b -> clearAll())
                .bounds(rightX + 64, resultY, 40, SLOT).build());
        addRenderableWidget(Button.builder(sourceLabel(), b -> {
            inventoryMode = !inventoryMode;
            b.setMessage(sourceLabel());
            refreshPalette();
        }).bounds(rightX + 106, resultY, 56, SLOT).build());
        
        refreshPalette();
    }
    
    private Component mirrorLabel() {
        return Component.literal("Mirrored: " + (mirrored ? "yes" : "no"));
    }
    
    private Component sourceLabel() {
        return Component.literal(inventoryMode ? "Inventory" : "All items");
    }

    private void setSize(int c, int r) {
        cols = Mth.clamp(c, MIN, MAX);
        rows = Mth.clamp(r, MIN, MAX);
        if (sizeBox != null) sizeBox.setValue("");
        if (c != cols || r != rows) {
            setStatus("Size limited to " + MIN + "-" + MAX + " per side, now " + cols + "x" + rows + ".", 0xFFAA00);
        } else {
            setStatus("Grid is now " + cols + "x" + rows + ".", 0xAAAAAA);
        }
    }
    
    private void applyCustomSize() {
        Matcher m = SIZE.matcher(sizeBox.getValue().trim());
        if (!m.matches()) {
            setStatus("Custom size: type 5 or 4x6 (columns x rows).", 0xFF5555);
            return;
        }
        int c = Integer.parseInt(m.group(1));
        int r = m.group(2) != null ? Integer.parseInt(m.group(2)) : c;
        setSize(c, r);
    }
    
    private void clearAll() {
        for (ItemStack[] row : cells) Arrays.fill(row, ItemStack.EMPTY);
        result = ItemStack.EMPTY;
        carried = ItemStack.EMPTY;
        setStatus("Cleared.", 0xAAAAAA);
    }
    
    private void setStatus(String text, int color) {
        status = text;
        statusColor = color;
    }
    
    private void refreshPalette() {
        String q = searchText.trim().toLowerCase(Locale.ROOT);
        List<ItemStack> source = new ArrayList<>();
        
        if (inventoryMode && minecraft != null && minecraft.player != null) {
            Inventory inv = minecraft.player.getInventory();
            Set<Item> seen = new HashSet<>();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (!s.isEmpty() && seen.add(s.getItem())) source.add(s);
            }
        } else {
            if (allItems == null) {
                allItems = new ArrayList<>();
                for (Item item : ForgeRegistries.ITEMS) {
                    if (item != Items.AIR) allItems.add(new ItemStack(item));
                }
            }
            source = allItems;
        }
        
        palette.clear();
        for (ItemStack s : source) {
            if (q.isEmpty() || matches(s, q)) palette.add(one(s));
        }
        scrollRow = 0;
    }
    
    private static boolean matches(ItemStack s, String q) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
        if (id != null && id.toString().contains(q)) return true;
        return s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q);
    }
    
    private static ItemStack one(ItemStack s) {
        ItemStack c = s.copy();
        c.setCount(1);
        return c;
    }
    
    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void export() {
        try {
            int count = Mth.clamp(parseInt(countText, 1), 1, 64);
            String json = MechanicalCraftingRecipeWriter.generate(cells, cols, rows, result, count, mirrored);
            Path file = MechanicalCraftingRecipeWriter.save(json, result);
            minecraft.keyboardHandler.setClipboard(json);
            setStatus("Saved + copied: " + file.getFileName(), 0x55FF55);
            
            if (minecraft.player != null) {
                Component link = Component.literal(file.toString()).withStyle(s -> s
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, file.toString())));
                minecraft.player.sendSystemMessage(
                        Component.literal("[ArcaneTweaks] Recipe saved and copied to clipboard: ").append(link));
            }
        } catch (IllegalArgumentException e) {
            setStatus(e.getMessage(), 0xFF5555);
        } catch (IOException e) {
            ArcaneTweaks.LOGGER.error("Failed to save generated recipe", e);
            setStatus("Could not write file: " + e.getMessage(), 0xFF5555);
        }
    }
    
    // ---------------------------------------------------------------- rendering
    
    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.fill(left - 8, top - 8, left + TOTAL_W + 8, top + TOTAL_H + 8, 0xE0101010);
        g.renderOutline(left - 8, top - 8, TOTAL_W + 16, TOTAL_H + 16, 0xFF6A6AB0);
        g.drawString(font, title.getString() + "  " + cols + "x" + rows, left, top + 2, 0xFFFFFF);
        
        ItemStack hovered = ItemStack.EMPTY;
        
        // grid
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = gridX + c * SLOT;
                int y = gridY + r * SLOT;
                boolean hov = in(mx, my, x, y, SLOT, SLOT);
                drawSlot(g, x, y, hov);
                ItemStack s = cells[r][c];
                if (!s.isEmpty()) {
                    g.renderItem(s, x + 1, y + 1);
                    if (hov) hovered = s;
                }
            }
        }
        
        // result slot
        boolean hovRes = in(mx, my, resultX, resultY, SLOT, SLOT);
        drawSlot(g, resultX, resultY, hovRes);
        g.renderOutline(resultX - 1, resultY - 1, SLOT + 2, SLOT + 2, 0xFFFFAA00);
        if (!result.isEmpty()) {
            g.renderItem(result, resultX + 1, resultY + 1);
            if (hovRes) hovered = result;
        }
        g.drawString(font, "x", resultX + 21, resultY + 5, 0xAAAAAA);
        
        // palette
        for (int i = 0; i < PAL_COLS * PAL_ROWS; i++) {
            int idx = scrollRow * PAL_COLS + i;
            int x = palX + (i % PAL_COLS) * SLOT;
            int y = palY + (i / PAL_COLS) * SLOT;
            boolean hov = in(mx, my, x, y, SLOT, SLOT);
            drawSlot(g, x, y, hov);
            if (idx < palette.size()) {
                ItemStack s = palette.get(idx);
                g.renderItem(s, x + 1, y + 1);
                if (hov) hovered = s;
            }
        }
        g.drawString(font, palette.size() + " items (scroll)", palX, palY + PAL_ROWS * SLOT + 3, 0x888888);
        
        // status line
        g.drawString(font, font.plainSubstrByWidth(status, TOTAL_W), left, resultY + SLOT + 4, statusColor);
        
        super.render(g, mx, my, partial);
        
        if (!hovered.isEmpty()) {
            List<Component> tip = new ArrayList<>();
            tip.add(hovered.getHoverName());
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(hovered.getItem());
            if (id != null) tip.add(Component.literal(id.toString()).withStyle(ChatFormatting.DARK_GRAY));
            g.renderComponentTooltip(font, tip, mx, my);
        }
        
        if (!carried.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.renderItem(carried, mx - 8, my - 8);
            g.pose().popPose();
        }
    }
    
    private static void drawSlot(GuiGraphics g, int x, int y, boolean hover) {
        g.fill(x, y, x + SLOT, y + SLOT, 0xFF373737);
        g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF8B8B8B);
        if (hover) g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x80FFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        
        int[] cell = cellAt(mx, my);
        if (cell != null) {
            int r = cell[0];
            int c = cell[1];
            if (button == 0 && !carried.isEmpty()) cells[r][c] = one(carried);
            else if (button == 1) cells[r][c] = ItemStack.EMPTY;
            else if (button == 2 && !cells[r][c].isEmpty()) carried = cells[r][c].copy();
            return true;
        }
        
        if (in(mx, my, resultX, resultY, SLOT, SLOT)) {
            if (button == 0 && !carried.isEmpty()) result = one(carried);
            else if (button == 1) result = ItemStack.EMPTY;
            else if (button == 2 && !result.isEmpty()) carried = result.copy();
            return true;
        }
        
        int idx = paletteIndexAt(mx, my);
        if (idx >= 0 && (button == 0 || button == 2)) {
            carried = palette.get(idx).copy();
            return true;
        }
        
        if (button == 1) {
            carried = ItemStack.EMPTY;
            return true;
        }
        return false;
    }
    
    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (in(mx, my, palX, palY, PAL_COLS * SLOT, PAL_ROWS * SLOT)) {
            int maxRow = Math.max(0, (palette.size() + PAL_COLS - 1) / PAL_COLS - PAL_ROWS);
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(delta), 0, maxRow);
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }
    
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && sizeBox != null && sizeBox.isFocused()) {
            applyCustomSize();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
    
    private int[] cellAt(double mx, double my) {
        if (!in(mx, my, gridX, gridY, cols * SLOT, rows * SLOT)) return null;
        return new int[]{(int) ((my - gridY) / SLOT), (int) ((mx - gridX) / SLOT)};
    }
    
    private int paletteIndexAt(double mx, double my) {
        if (!in(mx, my, palX, palY, PAL_COLS * SLOT, PAL_ROWS * SLOT)) return -1;
        int col = (int) ((mx - palX) / SLOT);
        int row = (int) ((my - palY) / SLOT);
        int idx = (scrollRow + row) * PAL_COLS + col;
        return idx < palette.size() ? idx : -1;
    }
    
    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}