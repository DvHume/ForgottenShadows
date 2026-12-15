package main.mixin;

import main.init.ModEffects;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerEntity.class)
public abstract class GoodRestExhaustionMixin {

    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float goodrest$scaleExhaustion(float exhaustion) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self.hasEffect(ModEffects.GOOD_REST.get())) {
            return exhaustion * 0.35f;
        }
        return exhaustion;
    }
}
