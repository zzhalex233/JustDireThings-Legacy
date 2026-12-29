package com.zzhalex.justdirethings.common.container.handler;

import com.zzhalex.justdirethings.common.item.fuel.FuelBurnHelper;
import com.zzhalex.justdirethings.common.item.misc.PocketGeneratorItem;
import com.zzhalex.justdirethings.data.JDTDataKeys;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;

public class PocketGeneratorFuelHandler extends ItemStackHandler {

    private final ItemStack generatorStack;
    private final PocketGeneratorItem generatorItem;
    private NBTTagCompound fuelTag;

    public PocketGeneratorFuelHandler(ItemStack generatorStack, PocketGeneratorItem generatorItem) {
        super(1);
        this.generatorStack = generatorStack;
        this.generatorItem = generatorItem;
        refreshFuel();
    }

    // Burning replaces or removes the fuel tag independently of the open menu.
    private void refreshFuel() {
        NBTTagCompound current = generatorStack.getSubCompound(JDTDataKeys.POCKET_GENERATOR_INVENTORY);
        if (current != fuelTag) {
            stacks.set(0, generatorItem.getFuelStack(generatorStack));
            fuelTag = current;
        }
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        refreshFuel();
        return super.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
        refreshFuel();
        return super.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        refreshFuel();
        return super.extractItem(slot, amount, simulate);
    }

    @Override
    protected void onContentsChanged(int slot) {
        generatorItem.setFuelStack(generatorStack, super.getStackInSlot(slot));
        fuelTag = generatorStack.getSubCompound(JDTDataKeys.POCKET_GENERATOR_INVENTORY);
    }

    @Override
    public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
        return FuelBurnHelper.getBurnTime(stack) > 0;
    }
}
