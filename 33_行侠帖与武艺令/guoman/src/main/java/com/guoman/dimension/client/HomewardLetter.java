package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.prologue.Couriers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** An unsealed letter can be read repeatedly. Only handing it to its recipient advances the story. */
public final class HomewardLetter extends Screen {
    private final boolean reply,ending;
    private final ResourceLocation paper;
    private final String[] ink;
    private final String destination;
    private int age;
    public static void open(int kind){
        if(kind>=1&&kind<=3)Minecraft.getInstance().setScreen(new HomewardLetter(kind));
    }
    private HomewardLetter(int kind){
        super(Component.literal(kind==1?"白猫的家书":kind==2?"虹儿的回信":"白猫的留书"));
        reply=kind==2;ending=kind==3;
        paper=ResourceLocation.fromNamespaceAndPath("guoman","textures/gui/homeward_"+(reply?"maple":"bamboo")+".png");
        ink=Couriers.LINES[kind];
        destination=kind==3?"山河无恙  ·  信物册可重读":reply?"持信右键白猫  ·  /baimao 寻人":"火枫林猫家庄  ·  持信右键虹猫";
    }
    @Override public Component getNarrationMessage(){
        return Component.literal(String.join("。",ink)+"。"+destination+"。右键或按返回键收起。");
    }
    @Override public void tick(){age++;}
    @Override public boolean isPauseScreen(){return true;}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button==1||button==0&&y>=height*.79){onClose();return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean keyPressed(int key,int scanCode,int mods){
        if(key==32||key==257||key==335||key==259||minecraft.options.keyInventory.matches(key,scanCode)){
            onClose();return true;
        }
        return super.keyPressed(key,scanCode,mods);
    }
    private void column(GuiGraphics g,String word,float x,float y,float step,float scale,int color){
        for(int i=0;i<word.length();i++){
            String letter=word.substring(i,i+1);
            var pose=g.pose();pose.pushPose();pose.translate(x,y+i*step,0);
            pose.scale(scale,scale,1);
            g.drawString(font,letter,-font.width(letter)*.5f,0,color,false);
            pose.popPose();
        }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        g.fillGradient(0,0,width,height,0x84111720,0xbd0b1521);
        float scale=Math.min(1.78f,Math.min((width-10)/300f,(height-8)/184f));
        float progress=Math.min(1,(age+partial)/7f);
        float offset=9*(1-progress)*(1-progress);
        var pose=g.pose();pose.pushPose();pose.translate((width-300*scale)*.5f,(height-184*scale)*.5f+offset,0);
        pose.scale(scale,scale,1);
        g.fill(2,3,303,168,0x58070d11);
        g.blit(paper,0,0,300,164,0f,0f,1200,656,1200,656);
        int color=reply?0xff83311b:0xff184740;
        column(g,ink[0],264,reply?28:38,19,1.56f,color);
        for(int i=1;i<8;i++)column(g,ink[i],230.5f-(i-1)*19,29,13.1f,1.08f,0xff312624);
        column(g,ink[8],87.5f,reply||ending?65:86,12,1,color);
        g.fill(80,119,96,135,0xffaf3926);
        g.fill(81,120,95,134,0xfff4c194);
        g.fill(82,121,94,133,0xffa42e21);
        column(g,ending?"白":reply?"虹":"父",88.5f,122,10,1,0xffffebc1);
        g.fill(3,167,297,184,0xce101e22);
        g.drawString(font,destination,10,171,0xfff2d39a,false);
        String close="右键 / Esc 收起";
        g.drawString(font,close,288-font.width(close),171,0xffc5ddcf,false);
        pose.popPose();
    }
}
