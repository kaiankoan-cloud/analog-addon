package io.github.kaiankoan.analogaddon;

import com.palm1.analogaudio.api.event.VoiceReceiveEvent;
import com.palm1.analogaudio.api.event.VoiceTransmitEvent;
import com.palm1.analogbroadcasting.api.RadioNetworkAPI;
import java.util.Map;
import java.util.Set;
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
    private static final double RANGE = 500;
    private static final RadioNetworkAPI API = new RadioNetworkAPI();
    // Copia lida pela thread do voice chat
    private static final Map<ResourceKey<Level>, Set<BlockPos>> CACHE = new ConcurrentHashMap<>();

    public static class Towers extends SavedData {
        final Set<BlockPos> positions = ConcurrentHashMap.newKeySet();

        static Towers load(CompoundTag tag, HolderLookup.Provider provider) {
            Towers towers = new Towers();
            for (long value : tag.getLongArray("antennas")) {
                towers.positions.add(BlockPos.of(value));
            }
            return towers;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putLongArray("antennas", positions.stream().mapToLong(BlockPos::asLong).toArray());
            return tag;
        }
    }

    private static Towers get(ServerLevel level) {
        Towers towers = level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Towers::new, Towers::load), "analogaddon_towers");
        CACHE.put(level.dimension(), towers.positions);
        return towers;
    }

    private static boolean register(ServerLevel level, BlockPos pos) {
        if (!API.isAntennaBlock(level, pos)) return false;
        Towers towers = get(level);
        if (towers.positions.add(pos.immutable())) towers.setDirty();
        return true;
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) get(level);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) register(level, event.getPos());
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && register(level, event.getPos())) {
            event.getEntity().displayClientMessage(Component.literal("Antena registrada"), true);
        }
    }

    // A cada 5 segundos remove antenas quebradas
    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 100 != 0) return;
        Towers towers = get(level);
        if (towers.positions.removeIf(p -> level.isLoaded(p) && !API.isAntennaBlock(level, p))) {
            towers.setDirty();
        }
    }

    private static boolean covered(Player player) {
        for (BlockPos p : CACHE.getOrDefault(player.level().dimension(), Set.of())) {
            double dx = player.getX() - p.getX();
            double dz = player.getZ() - p.getZ();
            if (dx * dx + dz * dz <= RANGE * RANGE) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onTransmit(VoiceTransmitEvent event) {
        if (event.isWalkieTalkie() && !covered(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onReceive(VoiceReceiveEvent event) {
        if (event.isWalkieTalkie() && event.getReceivingPlayer() != null
                && !covered(event.getReceivingPlayer())) {
            event.setCanceled(true);
        }
    }
}
