package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.SyncedXpSettings;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Linear XP: every level costs linear_xp_amount XP. With enable_linear_xp=false this does nothing and vanilla
 * getXpNeededForNextLevel runs. Client-side players use the server's synced value (ConfigS2CPayload).
 */
@Mixin(Player.class)
public class LinearXpMixin {
    @Inject(method = "getXpNeededForNextLevel", at = @At("HEAD"), cancellable = true)
    private void makeXpLinear(CallbackInfoReturnable<Integer> cir) {
        boolean clientSide = ((Player) (Object) this).level().isClientSide();
        if (SyncedXpSettings.isLinearXp(clientSide)) {
            cir.setReturnValue(SyncedXpSettings.getLinearXpAmount(clientSide));
        }
    }
}
