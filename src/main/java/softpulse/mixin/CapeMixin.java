package softpulse.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import softpulse.SoftPulse;

// Cape on your own player, visible only on your screen
@Mixin(AbstractClientPlayer.class)
public class CapeMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void cape(CallbackInfoReturnable<PlayerSkin> cir) {
        int n = SoftPulse.cape();
        if (n == 0 || (Object) this != Minecraft.getInstance().player) return;
        var s = cir.getReturnValue();
        var cape = new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("hunterxvisuals", "cape" + n));
        cir.setReturnValue(new PlayerSkin(s.body(), cape, s.elytra(), s.model(), s.secure()));
    }
}
