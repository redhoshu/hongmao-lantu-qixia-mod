package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** 三条状态只读服务器数值。窄屏时整体上移以避开快捷栏。 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaQiHud implements LayeredDraw.Layer {

    private static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_qi_bar");
    static void reset(){qi=-1;}

    private void meter(GuiGraphics g,int x,int y,int w,String title,int value,int limit,int color){
        var font=Minecraft.getInstance().font;
        int end=x+w;
        g.fill(x,y,end,y+12,0xdb112f31);
        g.fill(x,y,x+2,y+12,color);
        g.drawString(font,title,x+5,y+2,0xfffff6da,false);
        String n=String.valueOf(value);
        int right=end-font.width(n)-6,left=x+26;
        g.fill(left,y+4,right,y+8,0xff4d6159);
        int pos=left+Math.round(Math.max(0,right-left)*Math.clamp((float)value/Math.max(1,limit),0,1));
        g.fill(left,y+4,pos,y+8,color);
        g.drawString(font,n,right+3,y+2,color,false);
    }
    private static int qi = -1;
    private static int max = 100;

    private QixiaQiHud() {
    }

    /** 收到服务端同步（客户端线程）。 */
    public static void accept(int value, int maxValue) {
        qi = value;
        max = Math.max(1, maxValue);
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, ID, new QixiaQiHud());
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || qi < 0) {
            return;
        }
        // 与饱食度同进退：创造/旁观不画
        if (mc.player.isCreative() || mc.player.isSpectator()) {
            return;
        }
        if(mc.screen!=null)return;
        JournalClient.hud(graphics);
        int x=7,y=graphics.guiHeight()-35;
        int wide=Math.min(104,Math.max(67,graphics.guiWidth()/2-105));
        if(wide<80)y-=36;
        meter(graphics,x,y,wide,"真气",qi,max,0xff7dd2e8);
    }
}