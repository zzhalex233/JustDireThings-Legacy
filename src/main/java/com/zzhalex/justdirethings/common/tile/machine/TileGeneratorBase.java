package com.zzhalex.justdirethings.common.tile.machine;

import com.zzhalex.justdirethings.common.tile.base.EnergyTransferHelper;
import com.zzhalex.justdirethings.common.tile.base.TileInventoryMachineBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.function.IntSupplier;

abstract class TileGeneratorBase extends TileInventoryMachineBase implements ITickable {

    TileGeneratorBase(int capacity, IntSupplier outputLimit) {
        super(1);
        getEnergyState().setCapacity(capacity);
        getEnergyState().setMaxExtract(capacity);
        // Adjacent pushes and pipe pulls share one budget, regardless of tick order.
        getEnergyState().setOutputBudget(() -> world == null ? 0L : world.getTotalWorldTime(), outputLimit);
    }

    protected int providePowerAdjacent() {
        int sent = 0;
        for (EnumFacing facing : EnumFacing.VALUES) {
            int available = getEnergyState().extractEnergy(Integer.MAX_VALUE, true);
            if (available <= 0) {
                break;
            }
            TileEntity tile = world.getTileEntity(pos.offset(facing));
            if (tile == null || !tile.hasCapability(CapabilityEnergy.ENERGY, facing.getOpposite())) {
                continue;
            }
            IEnergyStorage receiver = tile.getCapability(CapabilityEnergy.ENERGY, facing.getOpposite());
            if (receiver != null && receiver.canReceive()) {
                sent += EnergyTransferHelper.transmitPower(getEnergyState(), receiver, available);
            }
        }
        return sent;
    }
}
