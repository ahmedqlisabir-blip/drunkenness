package com.drunkenness;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DrunkennessMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DrunkManager {
    private static final String KEY_LVL = "drunk_level";
    private static final String KEY_BLK = "drunk_blackout";
    private static final int BLACKOUT_TICKS = 120; // ровно 6 секунд

    public static float getLevel(ServerPlayer sp) { return sp.getPersistentData().getFloat(KEY_LVL); }
    public static int getBlackout(ServerPlayer sp) { return sp.getPersistentData().getInt(KEY_BLK); }

    private static void setState(ServerPlayer sp, float lvl, int blk) {
        lvl = Math.max(0F, Math.min(100F, lvl));
        blk = Math.max(0, blk);
        sp.getPersistentData().putFloat(KEY_LVL, lvl);
        sp.getPersistentData().putInt(KEY_BLK, blk);
        DrunkNetwork.sync(sp, lvl, blk);
    }

    public static void addAlcohol(ServerPlayer sp, float amount, boolean courage) {
        if (getBlackout(sp) > 0) return;
        float next = Math.min(100F, getLevel(sp) + amount);
        if (courage && next < 100F) {
            sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 0, false, false));
        }
        if (next >= 100F) {
            setState(sp, 100F, BLACKOUT_TICKS);
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 0.7F);
            sp.sendSystemMessage(Component.literal("§4Вы выпили слишком много и вырубились..."));
            sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLACKOUT_TICKS + 10, 0, false, false));
        } else {
            setState(sp, next, 0);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) return;
        int blk = getBlackout(sp);
        float lvl = getLevel(sp);

        if (blk > 0) {
            blk--;
            sp.setDeltaMovement(0, Math.min(0, sp.getDeltaMovement().y), 0);
            sp.hurtMarked = true;
            sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 10, false, false));
            sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 10, false, false));
            sp.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 25, 10, false, false));
            if (blk == 0) {
                // Пробуждение через 6 секунд с похмельем
                setState(sp, 35F, 0);
                sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 90, 0, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 300, 0, false, false));
                sp.sendSystemMessage(Component.literal("§7Вы очнулись с тяжёлым похмельем..."));
            } else {
                sp.getPersistentData().putInt(KEY_BLK, blk);
                if (blk % 5 == 0) DrunkNetwork.sync(sp, lvl, blk);
            }
            return;
        }

        if (lvl > 0F && sp.tickCount % 20 == 0) {
            lvl = Math.max(0F, lvl - 0.6F);
            setState(sp, lvl, 0);
            if (lvl >= 75F) {
                sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 1, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 1, false, false));
                if (lvl >= 85F && sp.tickCount % 100 == 0)
                    sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false));
            } else if (lvl >= 50F) {
                sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false));
            } else if (lvl >= 25F) {
                sp.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, false, false));
            } else if (lvl >= 10F) {
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, false, false));
            }
        }
    }

    @SubscribeEvent
    public static void onMilk(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getItem().is(Items.MILK_BUCKET) && getBlackout(sp) == 0) {
            float lvl = getLevel(sp);
            if (lvl > 0F) setState(sp, lvl - 25F, 0);
        }
    }

    @SubscribeEvent public static void onAttack(AttackEntityEvent e) { if (e.getEntity() instanceof ServerPlayer sp && getBlackout(sp) > 0) e.setCanceled(true); }
    @SubscribeEvent public static void onRightBlock(PlayerInteractEvent.RightClickBlock e) { if (e.getEntity() instanceof ServerPlayer sp && getBlackout(sp) > 0) e.setCanceled(true); }
    @SubscribeEvent public static void onRightItem(PlayerInteractEvent.RightClickItem e) { if (e.getEntity() instanceof ServerPlayer sp && getBlackout(sp) > 0) e.setCanceled(true); }
    @SubscribeEvent public static void onLeftBlock(PlayerInteractEvent.LeftClickBlock e) { if (e.getEntity() instanceof ServerPlayer sp && getBlackout(sp) > 0) e.setCanceled(true); }

    @SubscribeEvent public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer sp) DrunkNetwork.sync(sp, getLevel(sp), getBlackout(sp)); }
    @SubscribeEvent public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer sp) setState(sp, 0F, 0); }
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        if (!e.isWasDeath()) {
            e.getEntity().getPersistentData().putFloat(KEY_LVL, e.getOriginal().getPersistentData().getFloat(KEY_LVL));
            e.getEntity().getPersistentData().putInt(KEY_BLK, e.getOriginal().getPersistentData().getInt(KEY_BLK));
        }
    }
}
