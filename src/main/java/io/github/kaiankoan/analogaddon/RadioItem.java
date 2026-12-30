package io.github.kaiankoan.analogaddon;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class RadioItem extends Item {
    public RadioItem(Item.Properties properties) {
        super(properties);
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static boolean isOn(ItemStack stack) {
        return data(stack).getBoolean("ligado");
    }

    public static float frequency(ItemStack stack) {
        CompoundTag tag = data(stack);
        return tag.contains("freq") ? tag.getFloat("freq") : 88.1f;
    }

    public static void setFrequency(ItemStack stack, float frequency) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putFloat("freq", frequency);
            tag.putBoolean("ligado", true);
        });
    }

    public static String describe(float frequency) {
        return frequency >= 530 ? "AM " + Math.round(frequency) : "FM " + Math.round(frequency * 10) / 10f;
    }

    // Botao direito liga e desliga
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            boolean on = !isOn(stack);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean("ligado", on));
            player.displayClientMessage(Component.literal(on
                    ? "Radio ligado: " + describe(frequency(stack)) : "Radio desligado"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(describe(frequency(stack)) + (isOn(stack) ? " (ligado)" : " (desligado)")));
        lines.add(Component.literal("Trocar: /radio 98.5"));
    }
}
