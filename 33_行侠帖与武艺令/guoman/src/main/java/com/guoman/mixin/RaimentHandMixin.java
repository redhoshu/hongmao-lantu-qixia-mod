package com.guoman.mixin;

import com.guoman.dimension.client.rig.RaimentModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class RaimentHandMixin {
    @Inject(method="renderHand",at=@At("TAIL"))
    private void guoman$cloth(PoseStack pose,MultiBufferSource buffer,int light,AbstractClientPlayer p,
                              ModelPart hand,ModelPart sleeve,CallbackInfo ci){
        var model=((PlayerRenderer)(Object)this).getModel();
        RaimentModel.sleeve(p,model.leftArm==hand,hand,pose,buffer,light);
    }
}
