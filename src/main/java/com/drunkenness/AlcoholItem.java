package com.drunkenness;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AlcoholItem extends Item {
    private final float strength;
    private final boolean grantsCourage;
    private final String note;

    public AlcoholItem(float strength, int nutrition, boolean grantsCourage, String note) {
        super(new Properties().stacksTo(16).food(new FoodProperties.Builder()
                .nutrition(nutrition).saturationMod(0.2F).alwaysEdible().build()));
        this.strength = strength;
        this.grantsCourage = grantsCourage;
        this.note = note;
    }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
    @Override public SoundEvent getDrinkingSound() { return SoundEvents.GENERIC_DRINK; }
    @Override public SoundEvent getEatingSound() { return SoundEvents.GENERIC_DRINK; }
    @Override public int getUseDuration(ItemStack s) { return 32; }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack res = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            DrunkManager.addAlcohol(sp, strength, grantsCourage);
        }
        if (entity instanceof Player p && !p.getAbilities().instabuild) {
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (res.isEmpty()) return bottle;
            if (!p.getInventory().add(bottle)) p.drop(bottle, false);
        }
        return res;
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level lvl, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§6Опьянение: §e+" + (int) strength + "%"));
        tip.add(Component.literal("§7§o" + note));
    }
}
