package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Actual registry stacks and the regular Minecraft item renderer, including the wine predicate. */
public final class Stage14ArtBoard {
    public static final String[] PAGES={"art14-swords","art14-eggs","art14-wines","art14-books","art14-relics"};
    private static final String[] SWORD={"changhong","bingpo","ziyun","benlei","qingguang","yuhua","xuanfeng","shexing"};
    private static final String[] GRADE={"wood","stone","iron","gold","diamond","netherite","true"};
    private static final String[] HERO={"hongmao","lantu","shali","daben","tiaotiao","doudou","dada"};
    private static final String[] WINE={"shaodaozi","nverhong","zhuyeqing","guihuayun","qingmei","xuepo","zuixian","zhuojiu"};
    private Stage14ArtBoard(){}
    private static ItemStack item(String path){
        var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("guoman","qixia_"+path)));
        if(stack.isEmpty())throw new AssertionError("Missing art fixture "+path);
        return stack;
    }
    private static void label(GuiGraphics g,String name,int x,int y,int width){
        var font=Minecraft.getInstance().font;
        name=font.plainSubstrByWidth(name,width-2);
        g.drawString(font,name,x+(width-font.width(name))/2,y,0xfff9deaa,false);
    }
    private static void tile(GuiGraphics g,ItemStack stack,int x,int y,int width,int height,String title){
        boolean caption=title!=null;
        int span=height-(caption?14:1);
        g.fillGradient(x+1,y+1,x+width-1,y+span,0xffb0c8bf,0xff719089);
        float size=Math.min(width-3,span-2);
        g.pose().pushPose();
        g.pose().translate(x+width*.5f,y+span*.5f,0);
        g.pose().scale(size/16,size/16,1);
        g.renderItem(stack,-8,-8);
        g.pose().popPose();
        if(caption)label(g,title,x,y+span+2,width);
    }
    public static void draw(GuiGraphics g,int w,int h,int idx){
        g.fill(0,0,w,h,0xff102927);
        String title=switch(idx){
            case 0 -> "七剑与蛇形剑   /   木  ·  石  ·  铁  ·  金  ·  钻石  ·  下界合金  ·  真品";
            case 1 -> "江湖群像   /   金边头像";
            case 2 -> "快活林   /   八味酒";
            case 3 -> "七侠剑诀   /   三重秘籍";
            default -> "百宝囊   /   丹药与铸剑零件";
        };
        label(g,title,0,5,w);
        int cols=idx==3?7:8;
        int rows=switch(idx){case 0->7;case 1->5;case 2,3->3;default->3;};
        int pad=idx==0?47:6;
        int width=(w-pad-6)/cols,height=(h-33)/rows;
        if(idx==1 || idx==4){
            var keys=idx==1?BuiltInRegistries.ITEM.keySet().stream()
                .filter(k->k.getNamespace().equals("guoman")&&k.getPath().startsWith("qixia_egg_"))
                .map(k->k.getPath().substring(6)).sorted().toList():
                List.of("zhenqi_dan","huiqi_dan","ximai_dan","xixin_dan","wudao_stone","qu","huanhuan_jade","forge_hammer",
                        "part_blade","part_guard","part_grip","part_tassel","challenge","bestiary","yujian_scroll","yujian_talisman",
                        "left_manual","ziyun_sword","water_fire_staff","benlei_sword","lingxi_yubi","dada_qin","silk_parasol","medic_pouch");
            if(idx==1 && keys.size()!=34)throw new AssertionError("spawn egg inventory "+keys.size());
            for(int i=0;i<keys.size();i++){
                ItemStack stack=item(keys.get(i));
                String name=stack.getHoverName().getString().replace("刷怪蛋","").replace("召唤","").strip();
                tile(g,stack,pad+i%cols*width,18+i/cols*height,width,height,name);
            }
        }else{
            String[] header=idx==0?new String[]{"长虹","冰魄","紫云","奔雷","青光","雨花","旋风","蛇形"}:
                idx==2?new String[]{"烧刀子","女儿红","竹叶青","桂花酿","青梅煮酒","雪魄","醉仙酿","浊酒"}:
                new String[]{"虹猫","蓝兔","莎丽","大奔","跳跳","逗逗","达达"};
            for(int col=0;col<cols;col++)label(g,header[col],pad+col*width,18+height*rows+3,width);
            for(int row=0;row<rows;row++){
                if(idx==0)label(g,new String[]{"木","石","铁","金","钻石","下界合金","真品"}[row],1,18+row*height+height/2-4,pad-1);
                for(int col=0;col<cols;col++){
                    ItemStack stack=switch(idx){
                        case 0->item(SWORD[col]+"_sword_"+GRADE[row]);
                        case 2->switch(row){
                            case 0->QixiaWineVessels.bottle(WINE[col]);
                            case 1->QixiaWineVessels.bowl(WINE[col]);
                            default->QixiaWines.cup(WINE[col]);
                        };
                        default->item("book_"+HERO[col]+"_"+new String[]{"core","adv","ult"}[row]);
                    };
                    if(stack.isEmpty())throw new AssertionError("empty art stack");
                    tile(g,stack,pad+col*width,18+row*height,width,height,null);
                }
            }
        }
        g.flush();
    }
}
