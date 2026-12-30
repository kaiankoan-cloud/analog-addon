package io.github.kaiankoan.analogaddon;

import com.palm1.analogaudio.api.common.AudioMediumUtil;
import com.palm1.analogaudio.client.ClientHooks;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

// So roda no computador do jogador: toca o que o servidor mandou
@EventBusSubscriber(modid = "analogaddon", value = Dist.CLIENT)
public class RadioClient {
    private static List<RadioSignal.Station> stations = List.of();
    private static int ticksLeft = 0;
    private static int playing = 0;

    public static void receive(RadioSignal signal) {
        stations = signal.stations();
        ticksLeft = 30;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        var player = Minecraft.getInstance().player;
        if (player == null || ticksLeft <= 0) {
            stopFrom(0);
            ticksLeft = 0;
            return;
        }
        ticksLeft--;

        float total = 0;
        for (RadioSignal.Station s : stations) total += s.strength();
        if (total <= 0) total = 1;

        int count = 0;
        for (RadioSignal.Station s : stations) {
            var medium = AudioMediumUtil.getMedium(s.cassette());
            if (medium == null || medium.url().isEmpty()) continue;
            ClientHooks.tickRadio("analogaddon_radio_" + count, player.getEyePosition(), medium,
                    s.startTime(), s.volume() * s.strength() / total, s.looping(), 16.0, s.degradation());
            count++;
        }
        stopFrom(count);
        playing = count;
    }

    private static void stopFrom(int first) {
        for (int i = first; i < playing; i++) ClientHooks.stopRadio("analogaddon_radio_" + i);
        if (first < playing) playing = first;
    }
}
