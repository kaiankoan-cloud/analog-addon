package io.github.kaiankoan.analogaddon;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("analogaddon")
public class AnalogAddon {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("analogaddon");
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("analogaddon");

    public static final DeferredBlock<Block> TOWER = BLOCKS.registerSimpleBlock("torre_reforcada",
            BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.METAL).noOcclusion());

    static {
        ITEMS.registerSimpleBlockItem(TOWER);
    }

    public AnalogAddon(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                event.accept(TOWER.get());
            }
        });
    }
}
