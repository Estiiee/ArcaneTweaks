package com.estie.arcanetweaks.command;

import com.estie.arcanetweaks.ArcaneTweaks;
import com.estie.arcanetweaks.client.screen.RecipeGeneratorScreen;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ArcaneClientCommands {
    private ArcaneClientCommands() {}
    
    public static void register(IEventBus forgeBus) {
        forgeBus.addListener(ArcaneClientCommands::onRegisterClientCommands);
    }
    
    private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal(ArcaneTweaks.MODID)
                .then(Commands.literal("create:mechanical_crafting")
                        .then(Commands.literal("new")
                                .executes(ctx -> open(3))
                                .then(Commands.argument("size", IntegerArgumentType.integer())
                                        .executes(ctx -> open(IntegerArgumentType.getInteger(ctx, "size")))))));
    }
    
    private static int open(int size) {
        Minecraft mc = Minecraft.getInstance();
        mc.tell(() -> mc.setScreen(new RecipeGeneratorScreen(size, size)));
        return Command.SINGLE_SUCCESS;
    }
}