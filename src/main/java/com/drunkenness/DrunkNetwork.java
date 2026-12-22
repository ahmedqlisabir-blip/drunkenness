package com.drunkenness;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class DrunkNetwork {
    private static final String PROTO = "1";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DrunkennessMod.MODID, "main"), () -> PROTO, PROTO::equals, PROTO::equals);

    public static void register() {
        CH.registerMessage(0, S2CSync.class, S2CSync::enc, S2CSync::dec, S2CSync::handle);
    }

    public static void sync(ServerPlayer sp, float level, int blackoutTicks) {
        CH.send(PacketDistributor.PLAYER.with(() -> sp), new S2CSync(level, blackoutTicks));
    }

    public record S2CSync(float level, int blackoutTicks) {
        static void enc(S2CSync m, FriendlyByteBuf b) { b.writeFloat(m.level); b.writeInt(m.blackoutTicks); }
        static S2CSync dec(FriendlyByteBuf b) { return new S2CSync(b.readFloat(), b.readInt()); }
        static void handle(S2CSync m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    ClientDrunkState.update(m.level, m.blackoutTicks)));
            c.get().setPacketHandled(true);
        }
    }
}
