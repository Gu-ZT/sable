package dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create;


import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;

public interface StickerBlockEntityExtension {

    boolean sable$hasConstraint();

    void sable$removeConstraint();

    void sable$tickConstraint();

    CompoundTag sable$saveToContraption(HolderGetter.Provider registries);
}
