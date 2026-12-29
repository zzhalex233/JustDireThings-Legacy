package com.zzhalex.justdirethings.common.tile.machine;

import com.zzhalex.justdirethings.common.item.fuel.FuelBurnHelper;
import com.zzhalex.justdirethings.config.JDTConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class TileGenerator extends TileGeneratorBase {

    private int burnRemaining;
    private int maxBurn;
    private int fuelBurnMultiplier = 1;

    public TileGenerator() {
        super(JDTConfig.generatorT1MaxFe, () -> JDTConfig.generatorT1FePerTick);
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) {
            return;
        }
        evaluateRedstoneControl();

        boolean redstoneActive = isRedstoneActive();
        if (burnRemaining <= 0 && redstoneActive) {
            tryStartBurn();
        }

        if (burnRemaining > 0) {
            int produced = GeneratorMath.energyPerTick(JDTConfig.generatorT1FePerFuelTick, fuelBurnMultiplier);
            getEnergyState().forceReceiveEnergy(produced, false);
            burnRemaining--;
            markDirtyClient();
        }

        if (providePowerAdjacent() > 0) {
            markDirtyClient();
        }
    }

    public int getBurnRemaining() {
        return burnRemaining;
    }

    public int getMaxBurn() {
        return maxBurn;
    }

    public int getFePerTick() {
        return GeneratorMath.energyPerTick(JDTConfig.generatorT1FePerFuelTick, fuelBurnMultiplier);
    }

    private void tryStartBurn() {
        ItemStack fuelStack = getItemHandler().getStackInSlot(0);
        int burnTime = FuelBurnHelper.getBurnTime(fuelStack);
        if (!GeneratorMath.canStartBurn(burnTime, getEnergyState().getStoredEnergy(), getEnergyState().getCapacity())) {
            return;
        }

        fuelBurnMultiplier = Math.max(1, JDTConfig.generatorT1BurnSpeedMultiplier) * FuelBurnHelper.getBurnSpeedMultiplier(fuelStack);
        burnRemaining = GeneratorMath.burnTicksRemaining(burnTime, fuelBurnMultiplier);
        maxBurn = burnRemaining;

        if (fuelStack.getItem().hasContainerItem(fuelStack)) {
            getItemHandler().setStackInSlot(0, fuelStack.getItem().getContainerItem(fuelStack));
        } else {
            fuelStack.shrink(1);
            getItemHandler().setStackInSlot(0, fuelStack);
        }

        markDirtyClient();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("BurnRemaining", burnRemaining);
        compound.setInteger("MaxBurn", maxBurn);
        compound.setInteger("FuelBurnMultiplier", fuelBurnMultiplier);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        burnRemaining = compound.getInteger("BurnRemaining");
        maxBurn = compound.getInteger("MaxBurn");
        fuelBurnMultiplier = Math.max(1, compound.getInteger("FuelBurnMultiplier"));
    }
}
