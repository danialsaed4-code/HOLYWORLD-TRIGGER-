package dev.legitcrit.hw.mixin;

import dev.legitcrit.hw.CritController;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "tickMovement", at = @At("HEAD"))
    private void legitcrit$forceJump(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        if (CritController.shouldJumpNow(self)) {
            // Штатный прыжок — тот же путь, что при нажатии пробела.
            self.jump();
            CritController.consumeJump();
        }
    }

    @Inject(
        method = "damage(Lnet/minecraft/entity/damage/DamageSource;F)Z",
        at = @At("HEAD")
    )
    private void legitcrit$onDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        CritController.onLocalPlayerDamaged();
    }
}
