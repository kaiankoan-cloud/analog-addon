package io.github.kaiankoan.analogaddon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

// O que o servidor manda para quem esta com o radio ligado
public record RadioSignal(List<Station> stations) implements CustomPacketPayload {
    public record Station(ItemStack cassette, long startTime, float volume, boolean looping,
                          float degradation, float strength) {}

    public static final CustomPacketPayload.Type<RadioSignal> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("analogaddon", "sinal"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RadioSignal> CODEC =
            StreamCodec.of(RadioSignal::write, RadioSignal::read);

    private static void write(RegistryFriendlyByteBuf buf, RadioSignal signal) {
        buf.writeVarInt(signal.stations().size());
        for (Station s : signal.stations()) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, s.cassette());
            buf.writeLong(s.startTime());
            buf.writeFloat(s.volume());
            buf.writeBoolean(s.looping());
            buf.writeFloat(s.degradation());
            buf.writeFloat(s.strength());
        }
    }

    private static RadioSignal read(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Station> stations = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            stations.add(new Station(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readLong(),
                    buf.readFloat(), buf.readBoolean(), buf.readFloat(), buf.readFloat()));
        }
        return new RadioSignal(stations);
    }

    @Override
    public CustomPacketPayload.Type<RadioSignal> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (signal, context) -> RadioClient.receive(signal));
    }
}
