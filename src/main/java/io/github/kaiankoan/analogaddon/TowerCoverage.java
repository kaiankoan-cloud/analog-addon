package io.github.kaiankoan.analogaddon;

import com.palm1.analogaudio.api.event.VoiceReceiveEvent;
import com.palm1.analogaudio.api.event.VoiceTransmitEvent;
import com.palm1.analogbroadcasting.api.RadioNetworkAPI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = "analogaddon")
public class TowerCoverage {
    // Alcance com 32 camadas, para torres 1x1, 2x2, 3x3 e 4x4
    private static final int[] MAX_RANGE = {500, 2000, 5000, 10000};
    private static final int MAX_LAYERS = 32;
    private static final RadioNetworkAPI API = new RadioNetworkAPI();
    private static final Map<ResourceKey<Level>, Map<BlockPos, Double>> CACHE = new ConcurrentHashMap<>();
    // Guarda quem está falando no walkie-talkie
    private static final ThreadLocal<Player> SPEAKING = new ThreadLocal<>();

    public static class Towers extends SavedData {
        final Map<BlockPos, Double> ranges = new ConcurrentHashMap<>();

        static Towers load(CompoundTag tag, HolderLookup.Provider provider) {
            Towers towers = new Towers();
            long[] positions = tag.getLongArray("antennas");
            long[] saved = tag.getLongArray("ranges");
            for (int i = 0; i < positions.length; i++) {
                towers.ranges.put(BlockPos.of(positions[i]), i < saved.length ? (double) saved[i] : 0);
            }
            return towers;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            var entries = ranges.entrySet().stream().toList();
            tag.putLongArray("antennas", entries.stream().mapToLong(e -> e.getKey().asLong()).toArray());
            tag.putLongArray("ranges", entries.stream().mapToLong(e -> Math.round(e.getValue())).toArray());
            return tag;
        }
    }

    private record Tower(int size, int layers, int range) {}

    private static boolean isPart(ServerLevel level, BlockPos pos, int size) {
        if (level.getBlockState(pos).is(AnalogAddon.TOWER.get())) return true;
        return size <= 2 && API.isTowerBlock(level, pos);
    }

    private static boolean fullLayer(ServerLevel level, BlockPos corner, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                if (!isPart(level, corner.offset(x, 0, z), size)) return false;
            }
        }
        return true;
    }

    private static Tower measure(ServerLevel level, BlockPos antenna) {
        Tower best = new Tower(1, 0, 0);
        for (int size = 1; size <= 4; size++) {
            for (int ox = 0; ox < size; ox++) {
                for (int oz = 0; oz < size; oz++) {
                    int layers = 0;
                    while (layers < MAX_LAYERS
                            && fullLayer(level, antenna.offset(-ox, -layers - 1, -oz), size)) {
                        layers++;
                    }
                    int range = MAX_RANGE[size - 1] * layers / MAX_LAYERS;
                    if (range > best.range()) best = new Tower(size, layers, range);
                }
            }
        }
        return best;
    }

    private static Towers get(ServerLevel level) {
        Towers towers = level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Towers::new, Towers::load), "analogaddon_towers");
        CACHE.put(level.dimension(), towers.ranges);
        return towers;
    }

    private static Tower update(ServerLevel level, BlockPos pos) {
        Tower tower = measure(level, pos);
        Towers towers = get(level);
        Double old = towers.ranges.put(pos.immutable(), (double) tower.range());
        if (old == null || old != tower.range()) towers.setDirty();
        return tower;
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) get(level);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && API.isAntennaBlock(level, event.getPos())) {
            update(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && API.isAntennaBlock(level, event.getPos())) {
            Tower t = update(level, event.getPos());
            event.getEntity().displayClientMessage(Component.literal("Torre " + t.size() + "x" + t.size()
                    + ", " + t.layers() + " de altura: " + t.range() + " blocos"), true);
        }
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 100 != 0) return;
        Towers towers = get(level);
        for (BlockPos pos : towers.ranges.keySet()) {
            if (!level.hasChunksAt(pos.offset(-3, 0, -3), pos.offset(3, 0, 3))) continue;
            if (API.isAntennaBlock(level, pos)) {
                update(level, pos);
            } else {
                towers.ranges.remove(pos);
                towers.setDirty();
            }
        }
    }

    private static boolean inRange(Map.Entry<BlockPos, Double> tower, double x, double z) {
        double dx = x - tower.getKey().getX();
        double dz = z - tower.getKey().getZ();
        return tower.getValue() > 0 && dx * dx + dz * dz <= tower.getValue() * tower.getValue();
    }

    private static boolean covered(Player player) {
        for (var tower : CACHE.getOrDefault(player.level().dimension(), Map.of()).entrySet()) {
            if (inRange(tower, player.getX(), player.getZ())) return true;
        }
        return false;
    }

    private static boolean sameTower(Player speaker, Level level, double x, double z) {
        if (speaker.level().dimension() != level.dimension()) return false;
        for (var tower : CACHE.getOrDefault(level.dimension(), Map.of()).entrySet()) {
            if (inRange(tower, speaker.getX(), speaker.getZ()) && inRange(tower, x, z)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onTransmit(VoiceTransmitEvent event) {
        SPEAKING.remove();
        if (!event.isWalkieTalkie()) return;
        if (covered(event.getPlayer())) {
            SPEAKING.set(event.getPlayer());
        } else {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onReceive(VoiceReceiveEvent event) {
        Player speaker = SPEAKING.get();
        Player listener = event.getReceivingPlayer();
        if (event.isWalkieTalkie() && listener != null) {
            if (speaker == null || !sameTower(speaker, listener.level(), listener.getX(), listener.getZ())) {
                event.setCanceled(true);
            }
        } else if (event.isSpeaker() && speaker != null) {
            BlockPos pos = event.getSpeakerPos();
            if (pos != null && !sameTower(speaker, event.getLevel(), pos.getX(), pos.getZ())) {
                event.setCanceled(true);
            }
        }
    }
}
