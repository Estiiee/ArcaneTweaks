package com.estie.arcanetweaks.mixin.ironsspellbooks;

import com.github.L_Ender.cataclysm.entity.InternalAnimationMonster.Draugar.Royal_Draugr_Entity;
import io.redspace.ironsspellbooks.api.entity.IMagicEntity;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Illusioner;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Illusioner.class, Witch.class, Royal_Draugr_Entity.class})
public class MagicEntityMixin extends PathfinderMob implements IMagicEntity {
   
    protected MagicEntityMixin(EntityType<? extends PathfinderMob> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }
    
    @Unique private MagicData arcane$magicData;
    @Unique private boolean arcane$hasUsedSingleAttack;
    @Unique private SpellData arcane$castingSpell;
    
    @Override
    public MagicData getMagicData() {
        if (arcane$magicData == null) {
            arcane$magicData = new MagicData(true);
            arcane$magicData.setSyncedData(new SyncedSpellData(this));
        }
        return arcane$magicData;
    }
    
    @Override
    public void setSyncedSpellData(SyncedSpellData data) {
        getMagicData().setSyncedData(data);
    }
    
    @Override
    public void initiateCastSpell(AbstractSpell spell, int level) {
        MagicData magicData = getMagicData();
        
        if (spell == SpellRegistry.none()) {
            arcane$castingSpell = null;
            return;
        }
        
        arcane$castingSpell = new SpellData(spell, level);
        
        if (!this.level().isClientSide
                && !spell.checkPreCastConditions(this.level(), level,
                this, magicData)) {
            arcane$castingSpell = null;
            return;
        }
        
        magicData.initiateCast(
                spell,
                level,
                spell.getEffectiveCastTime(level, this),
                CastSource.MOB,
                SpellSelectionManager.MAINHAND
        );
        
        if (!this.level().isClientSide) {
            spell.onServerPreCast(
                    this.level(), level, this, magicData
            );
        }
    }
    
    @Override
    public void cancelCast() {
        if (isCasting()) {
            castComplete();
            getMagicData().resetCastingState();
        }
    }
    
    @Override
    public void castComplete() {
        if (!this.level().isClientSide && arcane$castingSpell != null) {
            arcane$castingSpell.getSpell().onServerCastComplete(
                    this.level(),
                    arcane$castingSpell.getLevel(),
                    this,
                    getMagicData(),
                    false
            );
        }
        
        arcane$castingSpell = null;
    }
    
    @Override
    public boolean isCasting() {
        return getMagicData().isCasting();
    }
    
    @Override
    public void notifyDangerousProjectile(Projectile projectile) {}
    
    @Override public boolean setTeleportLocationBehindTarget(int distance) { return false; }
    @Override public void setBurningDashDirectionData() { }
    //crude but will do until(unless) something else uses this method
    @Override public boolean isDrinkingPotion() {
        if ((Object)this instanceof Witch) return this.getEntityData().get(Witch.DATA_USING_ITEM);
        return false;
    }
    
    @Override
    public boolean getHasUsedSingleAttack() { return arcane$hasUsedSingleAttack; }
    
    @Override
    public void setHasUsedSingleAttack(boolean value) { arcane$hasUsedSingleAttack = value; }
    
    @Override public void startDrinkingPotion() {}
    
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        
        if (this.level().isClientSide || arcane$castingSpell == null) return;
        
        MagicData magicData = getMagicData();
        
        magicData.handleCastDuration();
        
        if (!magicData.isCasting()) {
            return;
        }
        
        AbstractSpell spell = arcane$castingSpell.getSpell();
        int level = arcane$castingSpell.getLevel();
        
        spell.onServerCastTick(
                this.level(), level, this, magicData
        );
        
        //LivingEntity target = ((Mob) entity).getTarget();
        
        if (magicData.getCastDurationRemaining() <= 0) {
            if (spell.getCastType() == CastType.LONG
                    || spell.getCastType() == CastType.INSTANT) {
                spell.onCast(
                        this.level(), level, this,
                        CastSource.MOB, magicData
                );
            }
            
            castComplete();
        } else if (spell.getCastType() == CastType.CONTINUOUS
                && (magicData.getCastDurationRemaining() + 1) % 10 == 0) {
            spell.onCast(
                    this.level(), level, this,
                    CastSource.MOB, magicData
            );
        }
    }
}