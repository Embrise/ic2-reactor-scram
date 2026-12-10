package dev.embrise.ic2reactorscram.mixin;

import dev.embrise.ic2reactorscram.PlacedReactor;
import dev.embrise.ic2reactorscram.ReactorAlerts;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "ic2.core.block.TileEntityBlock", remap = false)
public abstract class ReactorRemovalMixin {
    // IC2 has a separate onChunkUnload path. Only invalidate acknowledges a removed core.
    @Inject(method = "func_145843_s", at = @At("HEAD"), require = 1)
    private void scram$removed(CallbackInfo ci) {
        if (this instanceof PlacedReactor) ReactorAlerts.INSTANCE.clearCore((TileEntity) (Object) this, "removed");
    }
}
