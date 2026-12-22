package com.drunkenness;

public class ClientDrunkState {
    public static float targetLevel = 0F;
    public static float displayLevel = 0F;
    public static int blackoutTicks = 0;

    public static void update(float lvl, int blk) {
        targetLevel = lvl;
        blackoutTicks = blk;
    }

    public static void reset() { targetLevel = 0F; displayLevel = 0F; blackoutTicks = 0; }
}
