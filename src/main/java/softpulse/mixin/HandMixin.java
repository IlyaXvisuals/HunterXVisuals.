package softpulse.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import softpulse.SoftPulse;

// Changes only how the sword is drawn on your own screen
@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void before(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
                        ItemStack item, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pose.pushPose();
        if (hand != InteractionHand.MAIN_HAND || !item.is(ItemTags.SWORDS)) return;
        switch (SoftPulse.swordStyle()) {
            case 1 -> pose.translate(0f, -0.15f, 0f);
            case 2 -> pose.translate(-0.2f, 0f, 0f);
            case 3 -> { pose.translate(0.12f, -0.08f, 0f); pose.scale(0.85f, 0.85f, 0.85f); }
            case 4 -> pose.translate(0f, 0f, -0.25f);
            default -> { }
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void after(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
                       ItemStack item, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pose.popPose();
    }
}
