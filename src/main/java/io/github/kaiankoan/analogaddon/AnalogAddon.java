package io.github.kaiankoan.analogaddon;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("analogaddon")
public class AnalogAddon {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("analogaddon");

    public static final DeferredItem<Item> RADIO = ITEMS.register("radio_portatil",
            () -> new RadioItem(new Item.Properties().stacksTo(1)));

    public AnalogAddon(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(RadioSignal::register);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(RADIO.get());
            }
        });
    }
}
