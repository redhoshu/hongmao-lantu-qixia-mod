package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.rig.SevenBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;

/** QA-only. Let Minecraft render the actual custom items, then test each tile of its framebuffer. */
final class Stage19BladeBoard extends Screen {
    private static final QixiaIdentity[] HEROES=QixiaIdentity.values();
    private static final QixiaWeaponGrades.Grade[] GRADES=QixiaWeaponGrades.Grade.values();
    private final ItemStack[][] items=new ItemStack[7][8];
    private static final int TILE=0xffa9c3b9;
    int frames;
    private int dx,dy,x0,y0;

    Stage19BladeBoard(Minecraft mc){
        super(Component.literal("七剑鉴赏"));
        var ids=new HashSet<ResourceLocation>();
        for(int row=0;row<7;row++){
            var hero=HEROES[row];
            for(int col=0;col<8;col++){
                var grade=col==0?null:GRADES[col-1];
                var stack=items[row][col]=new ItemStack((grade==null?QixiaItems.sword(hero):QixiaWeaponGrades.swordOf(hero,grade)).get());
                var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
                var model=mc.getItemRenderer().getModel(stack,mc.level,null,0);
                int slot=SevenBlade.slot(stack);
                String suffix=grade==null||grade==QixiaWeaponGrades.Grade.TRUE?"":"_"+grade.id();
                var texture=ResourceLocation.fromNamespaceAndPath("guoman","textures/item/seven_swords"+suffix+".png");
                if(stack.isEmpty() || !ids.add(id) || QixiaWeaponGrades.swordIdentity(stack)!=hero
                        || QixiaWeaponGrades.gradeOf(stack)!=grade || slot<0 || SevenBlade.tip(slot)<=0
                        || model==mc.getModelManager().getMissingModel() || !model.isCustomRenderer()
                        || !IClientItemExtensions.of(stack).getCustomRenderer().getClass().getName().startsWith(SevenBlade.class.getName()+"$")
                        || mc.getResourceManager().getResource(texture).isEmpty())
                    throw new AssertionError("FX19 board invalid "+id+" slot="+slot+" texture="+texture);
            }
        }
        System.out.println("FX19-BOARD models="+ids.size()+" custom-renderer=SevenBlade");
    }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        dx=(width-54)/8;
        dy=(height-38)/7;
        x0=49+(width-54-dx*8)/2;
        y0=31+(height-38-dy*7)/2;
        g.fill(0,0,width,height,0xff102a29);
        g.drawCenteredString(font,"七剑鉴赏   /   本命剑与七档材质",width/2,4,0xffffdf9f);
        for(int col=0;col<8;col++){
            String name=col==0?"本命":GRADES[col-1].cn();
            g.drawCenteredString(font,name,x0+col*dx+dx/2,18,0xfff5e7c6);
        }
        for(int row=0;row<7;row++){
            int y=y0+row*dy;
            g.drawCenteredString(font,HEROES[row].swordCn(),x0/2,y+dy/2-4,0xfff5e7c6);
            for(int col=0;col<8;col++){
                int x=x0+col*dx;
                g.fill(x+1,y+1,x+dx-1,y+dy-1,TILE);
                float scale=(Math.min(dx,dy)-4)/16f;
                g.pose().pushPose();
                g.pose().translate(x+dx*.5f,y+dy*.5f,0);
                g.pose().scale(scale,scale,1);
                g.renderItem(items[row][col],-8,-8);
                g.pose().popPose();
            }
        }
        g.flush();
        frames++;
    }

    void capture(Minecraft mc,File file){
        try(var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            shot.writeToFile(file);
            var image=ImageIO.read(file);
            double sx=(double)image.getWidth()/width, sy=(double)image.getHeight()/height;
            var failures=new java.util.ArrayList<String>();
            int valid=0;
            for(int row=0;row<7;row++)for(int col=0;col<8;col++){
                int x0px=(int)Math.ceil((x0+col*dx+3)*sx),x1px=(int)((x0+(col+1)*dx-3)*sx);
                int y0px=(int)Math.ceil((y0+row*dy+3)*sy),y1px=(int)((y0+(row+1)*dy-3)*sy);
                int ink=0,purple=0;
                for(int y=y0px;y<y1px;y++)for(int x=x0px;x<x1px;x++){
                    int rgb=image.getRGB(x,y);
                    int r=(rgb>>>16)&255, green=(rgb>>>8)&255, b=rgb&255;
                    if(Math.abs(r-169)+Math.abs(green-195)+Math.abs(b-185)>18)ink++;
                    if(r>140&&green<12&&b>140&&Math.abs(r-b)<15)purple++;
                }
                var id=BuiltInRegistries.ITEM.getKey(items[row][col].getItem());
                if(ink<Math.max(6,(x1px-x0px)*(y1px-y0px)/200) || purple>Math.max(3,ink/8))
                    failures.add(id+" pixels="+ink+" missing-color="+purple);
                else valid++;
            }
            System.out.println("FX19-BOARD visible="+valid+"/56 image="+file+" errors="+failures);
            if(!failures.isEmpty())throw new AssertionError("FX19 board missing items "+failures);
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
}
