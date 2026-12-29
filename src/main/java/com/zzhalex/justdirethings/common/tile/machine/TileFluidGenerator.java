package com.zzhalex.justdirethings.common.tile.machine;

import com.zzhalex.justdirethings.config.JDTConfig;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

public class TileFluidGenerator extends TileGeneratorBase {

    private static final int MAX_FLUID = 4000;

    public TileFluidGenerator() {
        super(JDTConfig.generatorFluidT1MaxFe, () -> JDTConfig.generatorFluidT1FePerTick);
        getFluidState().setCapacity(MAX_FLUID);
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) {
            return;
        }

        absorbFluidContainer();
        evaluateRedstoneControl();
        if (isRedstoneActive()) {
            generateFromFluid();
        }
        if (providePowerAdjacent() > 0) {
            markDirtyClient();
        }
    }

    private void absorbFluidContainer() {
        ItemStack stack = getItemHandler().getStackInSlot(0);
        if (stack.isEmpty()) {
            return;
        }

        FluidStack contained = FluidUtil.getFluidContained(stack);
        if (contained == null || contained.amount <= 0) {
            return;
        }
        if (!isRefinedFuel(contained)) {
            return;
        }
        if (!getFluidState().getFluidName().isEmpty() && !getFluidState().getFluidName().equals(contained.getFluid().getName())) {
            return;
        }
        int room = getFluidState().getCapacity() - getFluidState().getAmount();
        if (room <= 0) {
            return;
        }

        IFluidHandlerItem handler = FluidUtil.getFluidHandler(stack);
        if (handler == null) {
            return;
        }

        FluidStack drained = handler.drain(Math.min(contained.amount, room), true);
        if (drained == null || drained.amount <= 0) {
            return;
        }

        getFluidState().setFluidName(drained.getFluid().getName());
        getFluidState().setAmount(getFluidState().getAmount() + drained.amount);
        getItemHandler().setStackInSlot(0, handler.getContainer());
        markDirtyClient();
    }

    private void generateFromFluid() {
        if (generateOneFluidTick()) {
            markDirtyClient();
        }
    }

    boolean generateOneFluidTick() {
        int fePerMb = getFePerFuelTick(getFluidState().getFluidName());
        if (fePerMb <= 0 || getFluidState().getAmount() <= 0) {
            return false;
        }

        if (getEnergyState().forceReceiveEnergy(fePerMb, true) != fePerMb) {
            return false;
        }

        getEnergyState().forceReceiveEnergy(fePerMb, false);
        getFluidState().setAmount(getFluidState().getAmount() - 1);
        return true;
    }

    public int getCurrentFePerFuelTick() {
        return getFePerFuelTick(getFluidState().getFluidName());
    }

    public static boolean isRefinedFuel(FluidStack fluidStack) {
        return fluidStack != null && fluidStack.amount > 0 && fluidStack.getFluid() != null && isRefinedFuelName(fluidStack.getFluid().getName());
    }

    public static int getFePerFuelTick(String fluidName) {
        if ("refined_t2_fluid".equals(fluidName)) {
            return JDTConfig.fuelTier2FePerMb;
        }
        if ("refined_t3_fluid".equals(fluidName)) {
            return JDTConfig.fuelTier3FePerMb;
        }
        if ("refined_t4_fluid".equals(fluidName)) {
            return JDTConfig.fuelTier4FePerMb;
        }
        return 0;
    }

    private static boolean isRefinedFuelName(String fluidName) {
        return "refined_t2_fluid".equals(fluidName)
                || "refined_t3_fluid".equals(fluidName)
                || "refined_t4_fluid".equals(fluidName);
    }

    @Override
    protected boolean isFluidValid(FluidStack resource) {
        return isRefinedFuel(resource);
    }
}
