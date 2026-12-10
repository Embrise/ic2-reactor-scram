package dev.embrise.ic2reactorscram;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.GTMod;
import gregtech.common.data.GTPowerfailTracker.Powerfail;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.event.HoverEvent;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import org.apache.logging.log4j.LogManager;
import serverutils.data.ClaimedChunks;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.math.ChunkDimPos;

public final class ReactorAlerts {
    public static final ReactorAlerts INSTANCE = new ReactorAlerts();
    public static final class SavedAlerts extends WorldSavedData {
        private static final String KEY = "ic2reactorscram_alerts";
        private final List<Alert> active = new ArrayList<>();

        public SavedAlerts(String name) { super(name); }

        static SavedAlerts get(World world) {
            SavedAlerts data = (SavedAlerts) world.func_72943_a(SavedAlerts.class, KEY);
            if (data == null) {
                data = new SavedAlerts(KEY);
                world.func_72823_a(KEY, data);
            }
            return data;
        }

        @Override
        public void func_76184_a(NBTTagCompound root) {
            active.clear();
            NBTTagList entries = root.func_150295_c("Alerts", 10);
            for (int i = 0; i < entries.func_74745_c(); i++) active.add(new Alert(entries.func_150305_b(i)));
        }

        @Override
        public void func_76187_b(NBTTagCompound root) {
            NBTTagList entries = new NBTTagList();
            for (Alert alert : active) entries.func_74742_a(alert.save());
            root.func_74782_a("Alerts", entries);
        }
    }

    private static final class Alert {
        final Powerfail marker = new Powerfail();
        final Set<UUID> recipients;

        Alert(NBTTagCompound nbt) {
            marker.dim = nbt.func_74762_e("Dim");
            marker.x = nbt.func_74762_e("X");
            marker.y = nbt.func_74762_e("Y");
            marker.z = nbt.func_74762_e("Z");
            marker.mteId = -1;
            marker.count = nbt.func_74762_e("Count");
            marker.lastOccurrence = new Date(nbt.func_74763_f("Time"));
            if (nbt.func_150297_b("Recipients", 9)) {
                recipients = new HashSet<>();
                NBTTagList ids = nbt.func_150295_c("Recipients", 10);
                for (int i = 0; i < ids.func_74745_c(); i++) {
                    NBTTagCompound id = ids.func_150305_b(i);
                    recipients.add(new UUID(id.func_74763_f("Most"), id.func_74763_f("Least")));
                }
            } else recipients = null;
        }

        NBTTagCompound save() {
            NBTTagCompound nbt = new NBTTagCompound();
            nbt.func_74768_a("Dim", marker.dim);
            nbt.func_74768_a("X", marker.x);
            nbt.func_74768_a("Y", marker.y);
            nbt.func_74768_a("Z", marker.z);
            nbt.func_74768_a("Count", marker.count);
            nbt.func_74772_a("Time", marker.lastOccurrence.getTime());
            if (recipients != null) {
                NBTTagList ids = new NBTTagList();
                for (UUID uuid : recipients) {
                    NBTTagCompound id = new NBTTagCompound();
                    id.func_74772_a("Most", uuid.getMostSignificantBits());
                    id.func_74772_a("Least", uuid.getLeastSignificantBits());
                    ids.func_74742_a(id);
                }
                nbt.func_74782_a("Recipients", ids);
            }
            return nbt;
        }

        Alert(TileEntity core, UUID placer) {
            marker.dim = core.func_145831_w().field_73011_w.field_76574_g;
            marker.x = core.field_145851_c;
            marker.y = core.field_145848_d;
            marker.z = core.field_145849_e;
            // IC2 has no GT meta-tile ID. Never assign the name of an unrelated machine.
            marker.mteId = -1;
            marker.count = 1;
            marker.lastOccurrence = new Date();
            ForgeTeam team = ClaimedChunks.isActive() ? ClaimedChunks.instance.getChunkTeam(
                    new ChunkDimPos(marker.x >> 4, marker.z >> 4, marker.dim)) : null;
            if (team != null) {
                recipients = new HashSet<>();
                for (ForgePlayer member : team.getMembers()) recipients.add(member.getId());
            } else {
                recipients = placer == null ? null : Collections.singleton(placer);
            }
        }

        boolean visibleTo(EntityPlayerMP player) {
            if (recipients != null) return recipients.contains(player.func_110124_au());
            return player.field_71093_bK == marker.dim
                    && player.func_70092_e(marker.x + 0.5, marker.y + 0.5, marker.z + 0.5) <= 64 * 64;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void placed(BlockEvent.PlaceEvent event) {
        if (event.world.field_72995_K || !(event.player instanceof EntityPlayerMP) || event.player instanceof FakePlayer) return;
        TileEntity tile = event.world.func_147438_o(event.x, event.y, event.z);
        if (tile instanceof PlacedReactor) {
            ((PlacedReactor) tile).scram$setPlacer(event.player.func_110124_au());
            tile.func_70296_d();
        }
    }

    public void meltdown(TileEntity core, UUID placer, int slots) {
        Alert alert = new Alert(core, placer);
        Powerfail marker = alert.marker;
        SavedAlerts data = SavedAlerts.get(core.func_145831_w());
        for (Iterator<Alert> it = data.active.iterator(); it.hasNext();) {
            Alert old = it.next();
            if (old.marker.dim == marker.dim && old.marker.getCoord() == marker.getCoord()) {
                marker.count = old.marker.count + 1;
                it.remove();
                break;
            }
        }
        data.active.add(alert);
        data.func_76185_a();
        String location = marker.dim == 0 ? "主世界" : "维度 " + marker.dim;
        String damage = slots > 0 ? "元件烧毁，" : "";
        ChatComponentText message = new ChatComponentText("§c[堆芯过热]§r " + damage + "紧急停堆！§7" + location
                + " (" + marker.x + "," + marker.y + "," + marker.z + ")");
        String details = slots > 0 ? "堆内元件已烧毁。堆体完好，堆温已归零。" : "堆芯内无元件。堆体完好，堆温已归零。";
        message.func_150256_b().func_150209_a(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(details)));
        int delivered = 0;
        for (EntityPlayerMP player : online()) {
            if (!alert.visibleTo(player)) continue;
            player.func_145747_a(message);
            if (player.field_71093_bK == marker.dim) sync(player);
            delivered++;
        }
        LogManager.getLogger("ReactorProtection").info("Overheat alert dim={} pos={},{},{} clearedSlots={} onlineRecipients={}",
                marker.dim, marker.x, marker.y, marker.z, slots, delivered);
    }

    public List<Powerfail> withMarkers(EntityPlayerMP player, List<Powerfail> actual) {
        List<Powerfail> combined = actual;
        for (Alert alert : SavedAlerts.get(player.field_70170_p).active) {
            Powerfail marker = alert.marker;
            if (marker.dim != player.field_71093_bK || !alert.visibleTo(player)) continue;
            if (actual.stream().anyMatch(p -> p.getCoord() == marker.getCoord())) continue;
            if (combined == actual) combined = new ArrayList<>(actual);
            combined.add(marker);
        }
        if (combined != actual) {
            LogManager.getLogger("ReactorProtection").info("Sending marker snapshot to {}: GT={} reactor={}",
                    player.func_70005_c_(), actual.size(), combined.size() - actual.size());
        }
        return combined;
    }

    public void clearCore(TileEntity core, String reason) {
        World world = core.func_145831_w();
        if (world == null || world.field_72995_K) return;
        int dim = world.field_73011_w.field_76574_g;
        SavedAlerts data = SavedAlerts.get(world);
        if (!data.active.removeIf(a -> a.marker.dim == dim && a.marker.x == core.field_145851_c
                && a.marker.y == core.field_145848_d && a.marker.z == core.field_145849_e)) return;
        data.func_76185_a();
        for (EntityPlayerMP player : online()) if (player.field_71093_bK == dim) sync(player);
        LogManager.getLogger("ReactorProtection").info("Cleared reactor marker ({}) dim={} pos={},{},{}",
                reason, dim, core.field_145851_c, core.field_145848_d, core.field_145849_e);
    }

    private static void sync(EntityPlayerMP player) {
        GTMod.proxy.powerfailTracker.sendPlayerPowerfailStatus(player);
    }

    @SuppressWarnings("unchecked")
    private static List<EntityPlayerMP> online() {
        return MinecraftServer.func_71276_C().func_71203_ab().field_72404_b;
    }

}
