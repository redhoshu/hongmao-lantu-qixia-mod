package com.guoman.mixin;

import com.guoman.dimension.client.rig.QinPerformance;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class QinHandMixin {
    @Inject(method="renderArmWithItem",at=@At("HEAD"),cancellable=true)
    private void guoman$strings(LivingEntity e,ItemStack item,ItemDisplayContext mode,HumanoidArm side,
            PoseStack pose,MultiBufferSource buf,int light,CallbackInfo ci){
        if(e instanceof Player wielder && item.is(com.guoman.dimension.volumes.qixia.QixiaItems.METEOR.get()) &&
            com.guoman.dimension.client.anim.ChainCast.third(wielder,item,side,
                (net.minecraft.client.model.ArmedModel)((ItemInHandLayer<?,?>)(Object)this).getParentModel(),pose,buf,light)){
            ci.cancel();return;
        }
        if(e instanceof Player hero && com.guoman.dimension.client.rig.ReversePose.active(hero)){
            com.guoman.dimension.client.rig.ReversePose.third(hero,side,pose,buf,light);
            ci.cancel();return;
        }
        if(e instanceof Player sitter && com.guoman.dimension.client.rig.JadePose.active(sitter)){
            if(side==HumanoidArm.RIGHT)com.guoman.dimension.client.rig.JadePose.third(sitter,pose,buf);
            ci.cancel();return;
        }
        if(e instanceof Player archer && com.guoman.dimension.client.rig.PlayerLongbow.active(archer)){
            if(side==HumanoidArm.RIGHT)com.guoman.dimension.client.rig.PlayerLongbow.third(archer,pose,buf,light);
            ci.cancel();
            return;
        }
        if(e instanceof Player p&&QinPerformance.active(p)){
            if(side==HumanoidArm.RIGHT)QinPerformance.playerInstrument(p,pose,buf,light);
            ci.cancel();
        }
    }
}
