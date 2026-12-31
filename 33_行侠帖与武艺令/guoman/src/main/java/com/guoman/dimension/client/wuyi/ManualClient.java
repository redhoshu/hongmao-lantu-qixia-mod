package com.guoman.dimension.client.wuyi;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.QixiaSkillKey;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import com.guoman.dimension.volumes.qixia.wuyi.Letters.Page;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class ManualClient {
    private ManualClient(){}
    static Page state;
    private static final Map<Art,ResourceLocation> icons=new HashMap<>();
    static final KeyMapping[] keys=new KeyMapping[Manual.SIZE];
    static {
        for(int i=0;i<keys.length;i++)keys[i]=new KeyMapping("key.guoman.wuyi_"+(i+1),InputConstants.UNKNOWN.getValue(),"key.categories.guoman");
    }
    @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){for(var key:keys)e.register(key);}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){state=null;}
    public static boolean worn(){return state!=null&&state.worn();}
    public static boolean present(){
        var p=Minecraft.getInstance().player;
        if(p==null)return false;
        if(worn()||Manual.token(p.getOffhandItem()))return true;
        for(ItemStack i:p.getInventory().items)if(Manual.token(i))return true;
        return false;
    }
    static void request(int action,Art a,int slot){
        PacketDistributor.sendToServer(new Letters.Intent(action,a==null?-1:Art.ALL.indexOf(a),slot));
    }
    public static void open(boolean lesson){request(lesson?Letters.LESSON:Letters.OPEN,null,0);}
    public static void receive(Page p){
        Minecraft mc=Minecraft.getInstance();
        state=p;
        if(mc.player==null)return;
        if(p.open()){
            QixiaSkillKey.cancel();
            mc.setScreen(new SealScreen(p));
        }else if(mc.screen instanceof SealScreen screen && p.skill().length>0)screen.update(p);
        else if(!p.message().isEmpty())mc.player.displayClientMessage(Component.literal(p.message()),true);
    }
    @SubscribeEvent public static void select(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        for(int i=0;i<keys.length;i++){
            while(keys[i].consumeClick())if(mc.player!=null&&mc.screen==null&&worn())request(Letters.PICK,null,i);
        }
    }
    static void icon(GuiGraphics g,Art a,int x,int y,int size){
        if(a==null)return;
        var tex=icons.computeIfAbsent(a,key->ResourceLocation.fromNamespaceAndPath("guoman",
                "textures/gui/wuyi/"+key.id().replace('.','_')+".png"));
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(tex,x,y,size,size,0f,0f,64,64,64,64);
    }
    @SubscribeEvent public static void beltLayer(RegisterGuiLayersEvent e){
        e.registerAboveAll(ResourceLocation.fromNamespaceAndPath("guoman","wuyi_belt"),(g,delta)->belt(g));
    }
    private static void belt(GuiGraphics g){
        var mc=Minecraft.getInstance();
        if(!worn()||mc.player==null||mc.level==null||mc.screen!=null||mc.options.hideGui
                ||mc.player.isSpectator()||!mc.player.isAlive()||mc.getCameraEntity()!=mc.player)return;
        var current=state.get(state.chosen());
        if(current!=null&&current.passive())current=null;
        long passed=Math.max(0,mc.level.getGameTime()-state.now());
        int wide=Math.min(104,Math.max(67,g.guiWidth()/2-105));
        int y=g.guiHeight()-(wide<80?103:67),x=7,step=wide/Manual.SIZE;
        if(y<5)return;
        g.fill(x,y,x+7*step+2,y+14+step,0xc10b2225);
        var font=mc.font;
        String label=QixiaSkillKey.label();
        String mark=current==null?"潜行 "+label+" 配招":label+" "+current.name();
        int left=current==null?0:(int)Math.max(0,state.cds()[state.chosen()]-passed);
        String time=left==0?"":(left+19)/20+"s";
        g.drawString(font,font.plainSubstrByWidth(mark,step*7-4-font.width(time)),x+3,y+2,
                current==null?0xff92bfb8:left==0?0xfff6d581:0xffc7cec9,false);
        if(left>0)g.drawString(font,time,x+step*7-font.width(time),y+2,0xfff1b890,false);
        int top=y+12;
        for(int i=0;i<Manual.SIZE;i++){
            int a=x+i*step+1;
            var skill=state.get(i);
            if(skill==null){
                g.fill(a+1,top+1,a+step-1,top+step-1,0x463e5659);
                g.fill(a+step/2-1,top+step/2-1,a+step/2+1,top+step/2+1,0xff658687);
                continue;
            }
            boolean active=skill==current;
            icon(g,skill,a+1,top+1,step-2);
            long rest=Math.max(0,state.cds()[i]-passed);
            if(rest>0){
                int cover=Math.clamp((int)Math.ceil(rest*(step-2.)/Math.max(1,skill.recovery())),1,step-2);
                g.fill(a+1,top+step-1-cover,a+step-1,top+step-1,0xad050d18);
            }
            if(active)g.renderOutline(a,top,step,step,0xfff6d581);
            else if(skill.passive())g.fill(a+2,top+step-1,a+step-2,top+step,0xff83e3bf);
        }
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }
    public record Window(int x,int y){
        boolean journey(double mx,double my){return mx>=x&&mx<x+38&&my>=y-22&&my<y-2;}
        boolean inside(double mx,double my){return mx>=x&&mx<x+38 && my>=y&&my<y+66;}
    }
    public static Window window(Screen s){
        if(!(s instanceof AbstractContainerScreen<?> menu))return null;
        boolean book=false;
        if(s instanceof InventoryScreen inv){
            book=inv.getRecipeBookComponent().isVisible();
            if(book&&s.width<379)return null;
        }else if(!(s instanceof CreativeModeInventoryScreen inv&&inv.isInventoryOpen()))return null;
        int x=book?menu.getGuiLeft()+menu.getXSize()+3:menu.getGuiLeft()-41;
        if(x<1||x+39>s.width)return null;
        return new Window(x,menu.getGuiTop()+menu.getYSize()-69);
    }
    @SubscribeEvent public static void inventory(ScreenEvent.Render.Post event){
        Window pos=window(event.getScreen());
        if(pos==null)return;
        var mc=Minecraft.getInstance();
        var g=event.getGuiGraphics();
        int x=pos.x,y=pos.y,mx=event.getMouseX(),my=event.getMouseY();
        boolean hover=pos.inside(mx,my),button=hover&&my>=y+46;
        if(y>=23){
            boolean road=pos.journey(mx,my);
            g.fill(x,y-22,x+38,y-2,road?0xff963a27:0xff143b3b);
            g.renderOutline(x+1,y-21,36,18,road?0xfffadd98:0xffceaa65);
            g.drawCenteredString(mc.font,"行侠帖",x+19,y-16,0xffffe3a2);
        }
        g.fill(x,y,x+38,y+66,0xff152d31);
        g.renderOutline(x+1,y+1,36,64,0xffceaa65);
        g.drawCenteredString(mc.font,"武艺令",x+19,y+6,0xffffe3a2);
        g.fill(x+7,y+19,x+31,y+43,hover&&!button?0xff407269:0xff0e2025);
        g.renderOutline(x+7,y+19,24,24,worn()?0xffffd174:0xff74958d);
        if(worn())g.renderItem(new ItemStack(QixiaItems.WUYI.get()),x+11,y+23);
        else g.drawCenteredString(mc.font,"令",x+19,y+27,0xff71918c);
        g.fill(x+4,y+46,x+34,y+62,button?0xffb35735:0xff256055);
        g.drawCenteredString(mc.font,"配招",x+19,y+50,0xfffff1d4);
        if(hover&&mc.player!=null&&mc.player.containerMenu.getCarried().isEmpty()){
            String tip=button?"打开武艺令":worn()?"左键取下  ·  右键配招":present()?"左键佩戴  ·  右键配招":"在此放入武艺令";
            g.renderTooltip(mc.font,Component.literal(tip),mx,my);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void pressed(ScreenEvent.MouseButtonPressed.Pre e){
        Window pos=window(e.getScreen());
        if(pos==null)return;
        if(pos.y>=23&&pos.journey(e.getMouseX(),e.getMouseY())){
            e.setCanceled(true);
            var mc=Minecraft.getInstance();
            if(mc.player!=null&&mc.player.containerMenu.getCarried().isEmpty()&&e.getButton()==0){
                e.getScreen().onClose();
                com.guoman.dimension.client.journey.Doves.open();
            }
            return;
        }
        if(!pos.inside(e.getMouseX(),e.getMouseY()))return;
        e.setCanceled(true);
        var p=Minecraft.getInstance().player;
        if(p==null)return;
        boolean carrying=!p.containerMenu.getCarried().isEmpty();
        if(carrying){
            if(!p.isCreative()&&Manual.token(p.containerMenu.getCarried())&&!worn())request(Letters.CURSOR_IN,null,0);
            else p.displayClientMessage(Component.literal(p.isCreative()?"请将令牌放进背包，空手点击令位。":"请先腾空令位或放下物品。"),true);
        }else if(e.getButton()==1||e.getMouseY()>=pos.y+46)open(false);
        else if(e.getButton()==0)request(worn()?(p.isCreative()||Screen.hasShiftDown()?Letters.REMOVE:Letters.CURSOR_OUT):Letters.WEAR,null,0);
    }
}
