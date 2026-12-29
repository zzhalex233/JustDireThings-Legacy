package com.zzhalex.justdirethings.capability.inventory;

import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemStackHandler;

public class InternalItemHandler extends ItemStackHandler {

    public InternalItemHandler(int size) {
        super(size);
    }

    public void dropContents(World world, BlockPos pos) {
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stack = getStackInSlot(slot);
            if (!stack.isEmpty()) {
                setStackInSlot(slot, ItemStack.EMPTY);
                InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
    }
}
