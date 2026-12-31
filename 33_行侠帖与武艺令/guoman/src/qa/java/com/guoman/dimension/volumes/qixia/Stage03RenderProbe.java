package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.client.rig.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.io.File;

final class Stage03RenderProbe extends Screen {
    int frames;
    private final RoleBoard board=new RoleBoard();
    private final Wardrobe wardrobe=new Wardrobe(board);
    private final PropBoard props=new PropBoard(wardrobe);
    private final Stage10Board battle=new Stage10Board(wardrobe);
    private final Stage11Board forms=new Stage11Board(wardrobe);
    private final Stage12Board faces=new Stage12Board(wardrobe);
    private final Mob[] group=new Mob[3];
    private final String[] names={"doudou","lantu","ma_sanniang"};
    Stage03RenderProbe() {
        super(Component.literal("Stage 06"));
        var level=Minecraft.getInstance().level;
        com.guoman.dimension.client.bestiary.Stage06PreviewProbe.verify(level);
        group[0]=QixiaHeroEntities.type(QixiaIdentity.DOUDOU).create(level);
        group[1]=QixiaHeroEntities.type(QixiaIdentity.LANTU).create(level);
        group[2]=QixiaCastEntities.type(QixiaCastRole.MA_SANNIANG).create(level);
        for (String id:java.util.List.of("dada","mo_jiao_nv","mo_jiao_jin","gong_shou","bai_mao","da_ben_ganniang","daben","doudou","fan_pai_base","hei_xiaohu","hei_xinhu","heihu_guard","hongmao","ju_mang","lantu","ma_sanniang","mo_jiao_bing","mo_jiao_xiaobing","niu_xuanfeng","qi_cai_zhu","qi_lin","shali","tiaotiao","zhu_wujie","zi_tu_shi_nv")){
            var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+id+".json"));
            var profile=RigProfiles.of(id);
            for(var key:java.util.List.of(profile.idle(),profile.walk(),profile.run(),profile.attack(),profile.hurt(),profile.death())){
                if(!model.has(key)||model.clip(key).length<=0)throw new AssertionError("missing clip "+id+" "+key);
            }
        }
        System.out.println("QA06-PASS 25-rigs-6-actions");
        for (String name:names) {
            var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+name+".json"));
            if (model==null || RigProfiles.of(name)==null || model.indexOf("hand_r")==null)
                throw new AssertionError(name);
            for (String clip:new String[]{"idle","walk","run","attack","hurt","look","salute","face_smile","face_stern","face_tears","face_wink","face_surprise","face_nervous","face_proud","face_sly","face_blink","face_angry"})
                if (!model.has(clip)) throw new AssertionError(name+"/"+clip);
            System.out.println("QA06-PASS rig-"+name+" bones="+model.bones().length);
        }
    }
    @Override public boolean isPauseScreen(){return true;}
    @Override public void render(GuiGraphics g,int a,int b,float pt) {
        g.fill(0,0,width,height,0xffc4d7d4);
        String[] pages={"front","angle","back","signature","mood","tears","guard","playful","angry","roles-lead-1","roles-lead-2","roles-lead-3","roles-lead-4","roles-turn-1","roles-turn-2","roles-turn-3","roles-turn-4","roles-wind-1","roles-wind-2","roles-wind-3","roles-wind-4","roles-break-1","roles-break-2","roles-break-3","roles-break-4","style","new-front","new-back","wear","new-angle","grip-1","grip-2","grip-3","grip-4","grip-5","relics","new-pose","height","strike-1","strike-2","strike-3","strike-4","strike-5","close","shield","items9","carry","back9-1","back9-2","back9-3","back9-4","back9-5","swing-0","swing-1","swing-2","swing-3","swing-4","swing-5","swing-6","swing-7","swing-8","swing-9","swing-10","swing-11","swing-12","swing-13","swing-14","swing-15","swing-16","swing-17","swing-18","swing-19","swing-20","swing-21","swing-22","swing-23","party9","draw10","blade10","clash10","guard10","staff10","twin10","reach10-0","reach10-1","reach10-2","reach10-3","reach10-4","reach10-5","reach10-6","reach10-7","reach10-8","reach10-9","reach10-10","reach10-11","reach10-12","reach10-13","reach10-14","reach10-15","exchange10-0","exchange10-1","exchange10-2","exchange10-3","exchange10-4","exchange10-5","exchange10-6","exchange10-7","exchange10-8","exchange10-9","exchange10-10","exchange10-11","exchange10-12","exchange10-13","exchange10-14","exchange10-15","exchange10-16","exchange10-17","exchange10-18","exchange10-19"};
        int firstForm=pages.length;
        pages=Stage11Board.pages(pages);
        int firstFace=pages.length;
        pages=Stage12Board.pages(pages);
        int firstArt=pages.length;
        pages=java.util.Arrays.copyOf(pages,firstArt+Stage14ArtBoard.PAGES.length);
        System.arraycopy(Stage14ArtBoard.PAGES,0,pages,firstArt,Stage14ArtBoard.PAGES.length);
        int page=Math.min(pages.length-1,frames/3);
        if(page>=firstArt)Stage14ArtBoard.draw(g,width,height,page-firstArt);
        else if(page>=firstFace)faces.draw(g,width,height,page-firstFace);
        else if(page>=firstForm)forms.draw(g,width,height,page-firstForm);
        else if(page>=77)battle.draw(g,width,height,page-77);else if(page>=44)props.draw(g,width,height,page-44);else if(page>=25)wardrobe.draw(g,width,height,page-25);else if(page>=9)board.draw(g,width,height,page-9);else{
        float angle=page==1?130:page==2?0:page==3?163:180;
        for(int i=0;i<3;i++) {
            var npc=group[i];
            npc.tickCount=37;
            npc.yBodyRotO=npc.yBodyRot=npc.yHeadRotO=npc.yHeadRot=npc.yRotO=angle;
            npc.setYRot(angle);
            String clip=switch(page){
                case 3->new String[]{"scratch","strings","flute"}[i];
                case 4->new String[]{"face_surprise","face_wink","face_sly"}[i];
                case 5->"face_tears";
                case 6->new String[]{"cower","protect","fan"}[i];
                case 7->new String[]{"face_proud","face_smile","face_smile"}[i];
                case 8->"face_angry";
                default->"idle";
            };
            var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+names[i]+".json"));
            if(!model.has(clip))throw new AssertionError(clip);
            CastPreview.show(npc,clip,model.clip(clip).length*.5f);
            float sc=Math.min(height*.388f,width/5.3f);
            InventoryScreen.renderEntityInInventory(g,width*(i+.5f)/3,height*.92f,sc,new Vector3f(),
                    new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),npc);
        }
        g.flush();}
        if (frames>=pages.length*3)return;
        if (++frames%3==0) {
            try (var shot=Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
                shot.writeToFile(new File(minecraft.gameDirectory,(Boolean.getBoolean("guoman.qaLarge")?"large-":"wide-")+pages[page]+".png"));
                System.out.println("QA06-PASS model-view-"+page);
            } catch(Exception ex) {System.out.println("QA06-FAIL "+ex);}
            if (frames==pages.length*3) {
                Stage03ClientProbe.rendered=true;
            }
        }
    }
}
