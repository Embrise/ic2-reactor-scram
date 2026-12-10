package dev.embrise.ic2reactorscram.mixin;

import java.util.StringJoiner;
import java.util.UUID;
import dev.embrise.ic2reactorscram.PlacedReactor;
import dev.embrise.ic2reactorscram.ReactorAlerts;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ic2.core.block.invslot.InvSlotReactor;
import ic2.core.util.Util;
import ic2.core.ContainerBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "ic2.core.block.reactor.tileentity.TileEntityNuclearReactorElectric", remap = false)
public abstract class ElectricReactorMixin implements PlacedReactor {
    @Unique private UUID scram$placer;

    public void scram$setPlacer(UUID placer) {
        scram$placer = placer;
    }

    @Inject(method = "func_145841_b", at = @At("RETURN"), require = 1)
    private void scram$saveOwner(NBTTagCompound nbt, CallbackInfo ci) {
        if (scram$placer != null) {
            nbt.func_74772_a("ScramPlacerMost", scram$placer.getMostSignificantBits());
            nbt.func_74772_a("ScramPlacerLeast", scram$placer.getLeastSignificantBits());
        }
    }

    @Inject(method = "func_145839_a", at = @At("RETURN"), require = 1)
    private void scram$loadOwner(NBTTagCompound nbt, CallbackInfo ci) {
        scram$placer = nbt.func_150297_b("ScramPlacerMost", 4) && nbt.func_150297_b("ScramPlacerLeast", 4)
                ? new UUID(nbt.func_74763_f("ScramPlacerMost"), nbt.func_74763_f("ScramPlacerLeast")) : null;
    }
    @Shadow public int heat;
    @Shadow public int maxHeat;
    @Shadow public float output;
    @Shadow @Final public InvSlotReactor reactorSlot;
    @Shadow public abstract boolean isFluidCooled();

    @Inject(method = "getGuiContainer", at = @At("RETURN"), require = 1)
    private void scram$acknowledge(EntityPlayer player, CallbackInfoReturnable<ContainerBase<?>> result) {
        if (player instanceof EntityPlayerMP && result.getReturnValue() != null) {
            ReactorAlerts.INSTANCE.clearCore((TileEntity) (Object) this, "opened");
        }
    }

    @Inject(method = "calculateHeatEffects()Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void scram$handleMeltdown(CallbackInfoReturnable<Boolean> result) {
        if (heat < maxHeat || isFluidCooled()) {
            return;
        }

        StringJoiner contents = new StringJoiner(", ");
        int destroyedSlots = 0;
        for (int slot = 0; slot < reactorSlot.size(); slot++) {
            ItemStack stack = reactorSlot.get(slot);
            if (stack != null) {
                destroyedSlots++;
                contents.add(slot + "=" + stack);
            }
        }
        LogManager.getLogger("ReactorProtection").warn("Electric reactor meltdown at {}: heat {}/{}, destroyed [{}]",
                Util.formatPosition((TileEntity) (Object) this), heat, maxHeat, contents);

        reactorSlot.clear();
        heat = 0;
        output = 0;
        // IC2 uses false when the tile survives. Its caller then updates activity, marks it dirty and syncs output.
        result.setReturnValue(false);
        ReactorAlerts.INSTANCE.meltdown((TileEntity) (Object) this, scram$placer, destroyedSlots);
    }
}
