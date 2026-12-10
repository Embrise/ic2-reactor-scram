package dev.embrise.ic2reactorscram.mixin;

import java.util.List;
import java.util.OptionalInt;
import dev.embrise.ic2reactorscram.ReactorAlerts;
import gregtech.common.data.GTPowerfailTracker;
import gregtech.common.data.GTPowerfailTracker.Powerfail;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = GTPowerfailTracker.class, remap = false)
public abstract class PowerfailSyncMixin {
    // Only decorate outgoing display snapshots. /powerfails list and the saved GT history stay authoritative.
    @Redirect(method = "sendPlayerPowerfailStatus", require = 1, at = @At(value = "INVOKE",
            target = "Lgregtech/common/data/GTPowerfailTracker;getPowerfails(Lnet/minecraft/entity/player/EntityPlayerMP;Ljava/util/OptionalInt;)Ljava/util/List;"))
    private List<Powerfail> scram$includeReactors(GTPowerfailTracker tracker, EntityPlayerMP player, OptionalInt dim) {
        return ReactorAlerts.INSTANCE.withMarkers(player, tracker.getPowerfails(player, dim));
    }
}
