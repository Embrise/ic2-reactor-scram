package dev.embrise.ic2reactorscram;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.common.MinecraftForge;

@Mod(modid = "ic2reactorscram", name = "IC2 Reactor SCRAM", version = "1.0.0-beta.1",
        dependencies = "required-after:IC2;required-after:gregtech;required-after:serverutilities", acceptableRemoteVersions = "*")
@LateMixin
public final class ReactorProtection implements ILateMixinLoader {
    @Override
    public String getMixinConfig() {
        return "mixins.ic2reactorscram.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        return Arrays.asList("ElectricReactorMixin", "PowerfailSyncMixin", "ReactorRemovalMixin");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(ReactorAlerts.INSTANCE);
    }
}
