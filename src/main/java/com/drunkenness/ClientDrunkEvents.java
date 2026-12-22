package com.drunkenness;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class ClientDrunkEvents {
    @Mod.EventBusSubscriber(modid = DrunkennessMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void registerOverlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("drunkenness_bar", (gui, g, pt, sw, sh) -> renderOverlay(g, sw, sh, pt));
        }
    }

    @Mod.EventBusSubscriber(modid = DrunkennessMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBus {
        @SubscribeEvent
        public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
            if (ClientDrunkState.blackoutTicks > 0 || ClientDrunkState.displayLevel < 15F) return;
            float t = (Minecraft.getInstance().player != null) ? (Minecraft.getInstance().player.tickCount + (float) e.getPartialTick()) : 0F;
            float amt = (ClientDrunkState.displayLevel - 15F) / 85F;
            e.setRoll(e.getRoll() + Mth.sin(t * 0.06F) * (1.5F + amt * 9.5F));
            e.setPitch(e.getPitch() + Mth.sin(t * 0.09F) * amt * 2.8F);
            e.setYaw(e.getYaw() + Mth.cos(t * 0.05F) * amt * 2.2F);
        }

        @SubscribeEvent
        public static void onInput(MovementInputUpdateEvent e) {
            if (ClientDrunkState.blackoutTicks > 0) {
                e.getInput().forwardImpulse = 0F;
                e.getInput().leftImpulse = 0F;
                e.getInput().jumping = false;
                e.getInput().shiftKeyDown = false;
            }
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) { ClientDrunkState.reset(); }
    }

    private static void renderOverlay(GuiGraphics g, int sw, int sh, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;

        ClientDrunkState.displayLevel = Mth.lerp(0.08F, ClientDrunkState.displayLevel, ClientDrunkState.targetLevel);
        int blk = ClientDrunkState.blackoutTicks;
        float lvl = ClientDrunkState.displayLevel;

        // Экран отруба на 6 секунд с плавным входом/выходом
        if (blk > 0) {
            float alpha = 1.0F;
            if (blk > 110) alpha = (120 - blk) / 10.0F;
            else if (blk < 15) alpha = blk / 15.0F;
            int a = Mth.clamp((int) (alpha * 255), 0, 255);
            g.fill(0, 0, sw, sh, (a << 24));
            if (alpha > 0.45F) {
                int sec = Math.max(1, (int) Math.ceil(blk / 20.0));
                g.drawCenteredString(font, "§cВы вырубились...", sw / 2, sh / 2 - 12, 0xFFEAE0CE);
                g.drawCenteredString(font, "§7Просыпаетесь через " + sec + " сек.", sw / 2, sh / 2 + 4, 0xFF9C9485);
            }
            return;
        }

        if (lvl < 0.5F) return;

        // Полоска "Степень опьянения" сверху по центру (в стиле твоего мода на NPC)
        int bw = 172, bh = 10;
        float shake = (lvl >= 60F) ? Mth.sin((mc.player.tickCount + pt) * 0.9F) * ((lvl - 60F) / 40F) * 2.5F : 0F;
        int x = (sw - bw) / 2 + (int) shake;
        int y = 20;

        String title = "Степень опьянения: " + Math.round(lvl) + "%";
        g.drawCenteredString(font, title, x + bw / 2, y - 11, 0xFFEAE0CE);

        g.fill(x - 2, y - 2, x + bw + 2, y + bh + 2, 0xEE111317);
        g.renderOutline(x - 1, y - 1, bw + 2, bh + 2, 0xFFA5844C);

        int fillW = (int) (bw * Mth.clamp(lvl / 100F, 0F, 1F));
        int colL = 0xFFD9A648;
        int colR = lvl >= 75F ? 0xFFC92E2E : (lvl >= 45F ? 0xFFD25233 : 0xFFE08C34);
        if (fillW > 0) g.fillGradient(x, y, x + fillW, y + bh, colL, colR);

        String stage = lvl >= 75F ? "§cВ стельку" : lvl >= 50F ? "§6Пьян" : lvl >= 25F ? "§eПодшофе" : "§aЛёгкое веселье";
        g.drawCenteredString(font, stage, x + bw / 2, y + bh + 4, 0xFFEAE0CE);
    }
}
