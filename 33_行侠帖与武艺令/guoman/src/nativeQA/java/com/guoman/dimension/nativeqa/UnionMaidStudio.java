package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.maid.*;
import com.github.tartaricacid.touhoulittlemaid.client.resource.models.MaidModels;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class UnionMaidStudio extends Screen {
    private EntityMaid maid;
    private int index, rendered;
    private String name;
    private float bodyHeight;
    UnionMaidStudio(){super(Component.literal("从属造型"));}
    private boolean load(){
        var form=QixiaMaidModels.values()[index];
        maid=InitEntities.MAID.get().create(minecraft.level);
        if(maid==null)return false;
        QixiaMaidSystem.dress(maid,form);
        name=form.cn();bodyHeight=form.height();
        maid.setCustomName(null);maid.tickCount=80;maid.setOnGround(true);
        var models=MaidModels.getInstance();
        boolean key=maid.getModelId().equals("guoman_qixia:"+form.rig());
        var bedrock=models.getModel(maid.getModelId()).orElse(null);
        UnionProbe.log("TLM "+maid.getModelId()+" loaded="+(bedrock!=null));
        return key && bedrock!=null&&bedrock.hasHead()&&bedrock.hasLeftArm()&&bedrock.hasRightArm();
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        g.fillGradient(0,0,width,height,0xff081c27,0xff1c3c42);
        if(maid==null)return;
        g.drawCenteredString(font,"七侠同行   /   "+name,width/2,14,0xffffdb96);
        for(int i=0;i<3;i++){
            int x=(2*i+1)*width/6;
            int scale=(int)((height-68)/bodyHeight);
            float a=i==0?-7:i==1?-85:180;
            maid.yBodyRotO=maid.yHeadRotO=maid.yRotO=maid.yBodyRot=maid.yHeadRot=a;
            maid.setYRot(a);
            InventoryScreen.renderEntityInInventory(g,x,height-39,scale,new Vector3f(),new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),maid);
        }
        rendered++;
    }
    @Override public boolean isPauseScreen(){return false;}
    void sample(Minecraft mc){
        if(mc.screen!=this){UnionProbe.end(mc,false,"TLM gallery closed");return;}
        if(maid==null){if(!load())UnionProbe.end(mc,false,"missing TLM model "+index);return;}
        if(rendered<5)return;
        UnionProbe.shot(mc,index);maid=null;rendered=0;
        if(++index==QixiaMaidModels.count()){mc.setScreen(null);UnionProbe.end(mc,true,"TLM models "+index);}
    }
}
