package io.github.kaiankoan.analogaddon;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.palm1.analogbroadcasting.api.RadioNetworkAPI;
import com.palm1.analogbroadcasting.util.InterferingSignal;
import com.palm1.analogbroadcasting.util.ReceiverData;
import com.palm1.analogbroadcasting.util.SignalPropagationEngine;
import com.palm1.analogbroadcasting.util.SignalType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = "analogaddon")
public class RadioServer {
    private static final RadioNetworkAPI API = new RadioNetworkAPI();
    // Mesmo alcance de antena do receptor sem torre
    private static final double ANTENNA_RANGE = 128;

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        ItemStack radio = findRadio(player);
        if (radio == null) return;
        float frequency = RadioItem.frequency(radio);
        if (!API.isPlayerAllowedFrequency(player, frequency)) return;

        ReceiverData receiver = new ReceiverData(player.blockPosition(), player.level().dimension(),
                frequency, frequency >= 530 ? SignalType.AM : SignalType.FM, ANTENNA_RANGE, null);
        receiver.setActive(true);
        var result = SignalPropagationEngine.evaluateReception(player.level(), receiver);

        List<RadioSignal.Station> stations = new ArrayList<>();
        for (InterferingSignal s : result.audibleSignals) {
            stations.add(new RadioSignal.Station(s.getCassetteItem(), s.getStartTime(), s.getVolume(),
                    s.isLooping(), (float) s.getDegradationFactor(), (float) s.getRelativeStrength()));
        }
        PacketDistributor.sendToPlayer(player, new RadioSignal(stations));
    }

    // Primeiro radio ligado no inventario
    private static ItemStack findRadio(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(AnalogAddon.RADIO.get()) && RadioItem.isOn(stack)) return stack;
        }
        return null;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("radio")
                .then(Commands.argument("frequencia", FloatArgumentType.floatArg(88.1f, 1700f))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            float frequency = FloatArgumentType.getFloat(context, "frequencia");
                            ItemStack stack = player.getMainHandItem();
                            if (!stack.is(AnalogAddon.RADIO.get())) {
                                player.sendSystemMessage(Component.literal("Segure o radio na mao"));
                                return 0;
                            }
                            if (frequency > 107.9f && frequency < 530f) {
                                player.sendSystemMessage(Component.literal("Use FM 88.1 a 107.9 ou AM 530 a 1700"));
                                return 0;
                            }
                            RadioItem.setFrequency(stack, frequency);
                            player.sendSystemMessage(Component.literal("Radio em " + RadioItem.describe(frequency)));
                            return 1;
                        })));
    }
}
