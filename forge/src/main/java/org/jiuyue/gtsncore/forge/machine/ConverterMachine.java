package org.jiuyue.gtsncore.forge.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.SimpleTieredMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableEnergyContainer;
import com.gregtechceu.gtceu.utils.InfiniteEnergyContainer;

import it.unimi.dsi.fastutil.ints.Int2IntFunction;

import org.jetbrains.annotations.Nullable;

public class ConverterMachine extends SimpleTieredMachine {

    public ConverterMachine(IMachineBlockEntity holder, int tier, Int2IntFunction tankScalingFunction,
                            Object... args) {
        super(holder, tier, tankScalingFunction, args);
    }

    @Override
    protected NotifiableEnergyContainer createEnergyContainer(Object... args) {
        return new InfiniteEnergyContainer(this, 1, 1, 1, 0, 0);
    }

    @Override
    public boolean hasAutoOutputItem() {
        return false;
    }

    @Override
    public boolean hasAutoOutputFluid() {
        return false;
    }

    @Override
    public void setAutoOutputItems(boolean allow) {}

    @Override
    public void setAutoOutputFluids(boolean allow) {}

    @Override
    public void setOutputFacingItems(@Nullable net.minecraft.core.Direction outputFacing) {}

    @Override
    public void setOutputFacingFluids(@Nullable net.minecraft.core.Direction outputFacing) {}

    @Override
    public boolean isAutoOutputItems() {
        return false;
    }

    @Override
    public boolean isAutoOutputFluids() {
        return false;
    }
}