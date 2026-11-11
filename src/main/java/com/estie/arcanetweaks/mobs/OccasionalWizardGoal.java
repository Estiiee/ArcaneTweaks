package com.estie.arcanetweaks.mobs;

import io.redspace.ironsspellbooks.api.entity.IMagicEntity;
import io.redspace.ironsspellbooks.entity.mobs.goals.WizardAttackGoal;

//wizard goal but with breaks to allow regular mob attacks. figured I'd keep it here and not content as it's exclusive to tweaks
public class OccasionalWizardGoal extends WizardAttackGoal {
    private final int cdMin, cdMax;
    private int nextCastTick;
    private int startTick;
    
    public OccasionalWizardGoal(IMagicEntity mob, int cdMin, int cdMax) {
        super(mob, 1, 10);
        this.cdMin = cdMin;
        this.cdMax = cdMax;
        this.nextCastTick = this.mob.tickCount + this.randomCooldown();
    }
    
    private int randomCooldown() {
        return this.mob.getRandom().nextInt(cdMin, cdMax + 1);
    }
    
    @Override
    public boolean canUse() {
        if (this.mob.tickCount < this.nextCastTick) return false;
        if (!super.canUse()) return false;
        return this.mob.getSensing().hasLineOfSight(this.target)
                && this.mob.distanceToSqr(this.target) <= this.spellcastingRangeSqr;
    }
    
    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse()
                && (this.spellCastingMob.isCasting() || this.mob.tickCount - this.startTick < 10);
    }
    
    @Override
    public void start() {
        this.startTick = this.mob.tickCount;
        this.spellAttackDelay = 1;
    }
    
    @Override
    public void stop() {
        this.target = null;
        this.seeTime = 0;
        this.spellAttackDelay = -1;
        this.nextCastTick = this.mob.tickCount + this.randomCooldown();
    }
}