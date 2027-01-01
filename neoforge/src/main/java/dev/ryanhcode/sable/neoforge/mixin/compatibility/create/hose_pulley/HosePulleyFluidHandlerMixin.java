package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.hose_pulley;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyFluidHandler;
import com.simibubi.create.content.fluids.transfer.FluidDrainingBehaviour;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

@Mixin(HosePulleyFluidHandler.class)
public abstract class HosePulleyFluidHandlerMixin {

	@Shadow
	private FluidDrainingBehaviour drainer;

	@Shadow
	private Supplier<BlockPos> rootPosGetter;
	@Unique
	private BlockPos sable$lastValidPos = null;

	@Inject(method = "extract(ILnet/neoforged/neoforge/transfer/fluid/FluidResource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)I", at = @At("HEAD"))
	public void sable$updateLastValidPos(final int index, final FluidResource resource, final int maxAmount, final TransactionContext transaction, final CallbackInfoReturnable<Integer> cir) {
		final ActiveSableCompanion helper = Sable.HELPER;
		final Level level = this.drainer.getWorld();
		final float distance = 1.5f;

		this.sable$lastValidPos = helper.runIncludingSubLevels(level, Vec3.atCenterOf(this.rootPosGetter.get()), true, helper.getContaining(level, this.drainer.getPos()), (sublevel, pos) -> {
			if (sable$hasFluid(level, pos)) {
				//add some leniency to the fluid gathering, while keeping large jumps (local -> other sublevel etc) possible
				if (this.sable$lastValidPos == null || this.sable$lastValidPos.distSqr(pos) > distance * distance) {
					return pos;
				}

				//no changes needed
				return this.sable$lastValidPos;
			}

			return null;
		});
	}

	@WrapOperation(method = "extract(ILnet/neoforged/neoforge/transfer/fluid/FluidResource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)I", at = @At(value = "INVOKE", target = "Ljava/util/function/Supplier;get()Ljava/lang/Object;", ordinal = 0))
	public Object sable$modifyExtractRootPos(final Supplier<?> instance, final Operation<Object> original) {
		if (this.sable$lastValidPos != null) {
			return this.sable$lastValidPos;
		}

		return original.call(instance);
	}

	@WrapOperation(method = {"getResource(I)Lnet/neoforged/neoforge/transfer/fluid/FluidResource;", "getAmountAsLong(I)J"}, at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/fluids/transfer/FluidDrainingBehaviour;getDrainableFluid(Lnet/minecraft/core/BlockPos;)Lnet/neoforged/neoforge/fluids/FluidStack;"))
	public FluidStack sable$modifyGetFluidInTank(final FluidDrainingBehaviour instance, final BlockPos rootPos, final Operation<FluidStack> original) {
		if (this.sable$lastValidPos != null) {
			return original.call(instance, this.sable$lastValidPos);
		}

		return original.call(instance, rootPos);
	}

	@Unique
	private static boolean sable$hasFluid(final Level level, final BlockPos pos) {
		return !level.getFluidState(pos).isEmpty();
	}
}
