package com.estie.arcanetweaks.compat.goety.ritualtype;

import com.Polarice3.Goety.api.ritual.IRitualType;
import com.Polarice3.Goety.common.blocks.entities.RitualBlockEntity;
import com.Polarice3.Goety.common.ritual.RitualChecker;
import com.Polarice3.Goety.common.ritual.RitualRequirements;
import com.github.L_Ender.cataclysm.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;

public class DivineCommunionRitualType implements IRitualType {
    private static final ResourceLocation ACROPOLIS_ID = new ResourceLocation("cataclysm", "acropolis");
    
    @Override
    public String getName() {
        return "divine_communion";
    }
    
    @Override
    public ItemStack getJeiIcon() {
        return ModItems.AZURE_SEASTONE_BRICKS.get().getDefaultInstance();
    }
    
    @Override
    public boolean getRequirement(RitualBlockEntity pTileEntity, Player pPlayer, BlockPos pPos, Level pLevel) {
        if (!(pLevel instanceof ServerLevel serverLevel)) return false;
        Structure acropolis = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ACROPOLIS_ID);
        if (acropolis == null || !serverLevel.structureManager().getStructureWithPieceAt(pPos, acropolis).isValid()) {
            if (pPlayer != null) pPlayer.displayClientMessage(Component.translatable("info.goety.ritual.structure.divine_communion"), true);
            return false;
        }
        
        return getStructure(pPlayer, pPos, pLevel);
    }
    
    public static boolean getStructure(Player player, BlockPos pos, Level level) {
        RitualChecker finder = new RitualChecker(level, pos, (blockState) -> true, RitualRequirements.RANGE, 0);
        if (!finder.hasBlocks(blockstate -> blockstate.getBlock() == Blocks.SEA_LANTERN, 1)) {
            if (player != null) player.displayClientMessage(Component.translatable("info.goety.ritual.structure.noSeaLantern"), true);
            return false;
        }
        
        boolean hasSkyAccess = true;
        
        BlockPos currentPos = new BlockPos(pos.getX() - RitualRequirements.RANGE / 2, pos.getY() + 5, pos.getZ() - RitualRequirements.RANGE / 2);
        
        skyCheck:
        for (int x = 0; x < RitualRequirements.RANGE; x++) {
            for (int z = 0; z < RitualRequirements.RANGE; z++) {
                BlockPos checkPos = currentPos.offset(x, 0, z);
                
                if (!level.canSeeSky(checkPos)) {
                    hasSkyAccess = false;
                    break skyCheck;
                }
            }
        }
        
        if (!hasSkyAccess && player != null) player.displayClientMessage(Component.translatable("info.goety.ritual.structure.noSkyAccess"), true);
        return hasSkyAccess;
    }
}