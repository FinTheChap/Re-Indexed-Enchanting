package com.astrazoey.indexed;

/**
 * Linear XP settings received from the server (ConfigS2CPayload), used for client-side players so the
 * XP bar matches the server. Null while not connected to a server that sent them; the local config is used then.
 */
public final class SyncedXpSettings {

    private static volatile Boolean linearXp;
    private static volatile int linearXpAmount = 30;

    private SyncedXpSettings() {
    }

    public static void set(boolean enabled, int amount) {
        linearXpAmount = amount;
        linearXp = enabled;
    }

    public static void clear() {
        linearXp = null;
    }

    public static boolean isLinearXp(boolean clientSide) {
        Boolean synced = linearXp;
        if (clientSide && synced != null) {
            return synced;
        }
        return CommonClass.getConfig() != null && CommonClass.getConfig().isEnableLinearXp();
    }

    public static int getLinearXpAmount(boolean clientSide) {
        if (clientSide && linearXp != null) {
            return linearXpAmount;
        }
        return CommonClass.getConfig().getLinearXpAmount();
    }
}
