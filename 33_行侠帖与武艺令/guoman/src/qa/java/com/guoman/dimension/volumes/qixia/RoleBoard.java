package com.guoman.dimension.volumes.qixia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import com.guoman.dimension.client.rig.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class RoleBoard {
    record Role(String id,String rig,String cn,String form,String key){}
    static final Role[] ROLES={
        new Role("qixia_hero_hongmao","hongmao","虹猫","红日回锋","hongmao"),
        new Role("qixia_hero_lantu","lantu","蓝兔","冰轮拂雪","lantu"),
        new Role("qixia_hero_shali","shali","莎丽","紫云翻袖","shali"),
        new Role("qixia_hero_daben","daben","大奔","雷落千钧","daben"),
        new Role("qixia_hero_tiaotiao","tiaotiao","跳跳","飞叶侧旋","tiaotiao"),
        new Role("qixia_hero_doudou","doudou","逗逗","雨燕点水","doudou"),
        new Role("qixia_hero_dada","dada","达达","竹影拂弦","dada"),
        new Role("qixia_elder","bai_mao","白猫","松风拂尘","bai_mao"),
        new Role("qixia_cast_da_ben_ganniang","da_ben_ganniang","大奔干娘","掸尘护院","da_ben_ganniang"),
        new Role("qixia_cast_zi_tu_shinv","zi_tu_shi_nv","紫兔侍女","玉袖引路","zi_tu_shi_nv"),
        new Role("qixia_zheng_pai_bing","mo_jiao_bing","正派白衣兵","护卫开路","zheng_pai_bing"),
        new Role("qixia_lou_luo","mo_jiao_bing","魔教喽啰","赶步","lou_luo"),
        new Role("qixia_ying_wei","fan_pai_base","魔教影卫","藏影突步","fan_pai_base"),
        new Role("qixia_zhu_wujie","zhu_wujie","猪无戒","回身探月","zhu_wujie"),
        new Role("qixia_niu_xuanfeng","niu_xuanfeng","牛旋风","沉牛撼地","niu_xuanfeng"),
        new Role("qixia_hei_xiaohu","hei_xiaohu","黑小虎","乌云回旋","hei_xiaohu"),
        new Role("qixia_cast_ma_sanniang","ma_sanniang","马三娘","紫影折身","ma_sanniang"),
        new Role("qixia_cast_mo_jiao_xiaobing","mo_jiao_xiaobing","魔教小兵","白衣错步","mo_jiao_xiaobing"),
        new Role("qixia_cast_heihu_guard","heihu_guard","黑虎崖亲兵","重甲护身","heihu_guard"),
        new Role("qixia_mo_jiao_jin","mo_jiao_jin","魔教·金旗兵","金钟架势","mo_jiao_jin"),
        new Role("qixia_mo_jiao_mu","mo_jiao_bing","魔教·木旗兵","青木横拦","mo_jiao_mu"),
        new Role("qixia_mo_jiao_shui","mo_jiao_bing","魔教·水旗兵","涟漪回步","mo_jiao_shui"),
        new Role("qixia_mo_jiao_huo","mo_jiao_bing","魔教·火旗兵","火星急进","mo_jiao_huo"),
        new Role("qixia_mo_jiao_tu","mo_jiao_bing","魔教·土旗兵","厚土立桩","mo_jiao_tu"),
        new Role("qixia_gong_shou","gong_shou","魔教弓手","侧身望月","gong_shou"),
        new Role("qixia_lei_shou","mo_jiao_bing","魔教雷手","俯身抛掷","lei_shou"),
        new Role("qixia_yi_shi","mo_jiao_bing","魔教医师","合掌施术","yi_shi"),
        new Role("qixia_chi_hou","mo_jiao_bing","魔教斥候","飞身掠影","chi_hou"),
        new Role("qixia_ju_mang","ju_mang","巨蟒","盘颈探首","ju_mang"),
        new Role("qixia_qi_cai_zhu","qi_cai_zhu","七彩蜘蛛","八足伏身","qi_cai_zhu"),
        new Role("qixia_heart_tiger","hei_xinhu","黑心虎","虎啸沉肩","hei_xinhu"),
        new Role("qixia_qilin","qi_lin","玉麒麟","云蹄踏雾","qi_lin")
    };
    final Mob[] roster=new Mob[32];
    RoleBoard(){
        var level=Minecraft.getInstance().level;
        int checked=0;
        for(int i=0;i<ROLES.length;i++){
            Role r=ROLES[i];
            Mob m=(Mob)BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("guoman",r.id)).create(level);
            roster[i]=m;
            
            var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+r.rig+".json"));
            for(String mode:new String[]{"lead","turn","wind","break"}){
                String key=RoleMotion.clip(r.rig,m,mode);
                if(!key.equals("flow_"+r.key+"_"+mode)||!model.has(key)||model.clip(key).length<=.2f)throw new AssertionError(key);
                checked++;
            }
        }
        if(checked!=128)throw new AssertionError("count="+checked);
        System.out.println("QA06-PASS role-bindings-32-clips-128");
    }
    void draw(GuiGraphics g,int width,int height,int page){
        int group=page%4,mode=page/4;
        String clip=new String[]{"lead","turn","wind","break"}[mode];
        var font=Minecraft.getInstance().font;
        g.fill(0,0,width,height,0xff102727);
        g.drawString(font,"七 侠   /   身 法 录",12,11,0xffefcf93,false);
        String heading=new String[]{"起式","回式","蓄势","破势"}[mode]+"    ·    "+(group+1)+" / 4";
        g.drawString(font,heading,width-15-font.width(heading),11,0xff91dac8,false);
        int cw=(width-18)/4,ch=(height-32)/2;
        for(int i=0;i<8;i++){
            int j=group*8+i, x=9+i%4*cw,y=26+i/4*ch;
            Mob m=roster[j];Role r=ROLES[j];
            g.fill(x+2,y+1,x+cw-2,y+ch-3,0xffd9d3b8);
            g.fill(x+2,y+1,x+cw-2,y+ch-27,0xffb6cebf);
            g.fill(x+cw/2-19,y+ch-33,x+cw/2+19,y+ch-30,0x33305450);
            int cx=x+cw/2;
            g.drawCenteredString(font,r.cn,cx,y+ch-25,0xfff9edcb);
            String style=r.form;g.drawString(font,style,cx-font.width(style)/2,y+ch-15,0xff354f4d,false);
            float angle=mode==1?208:153;
            m.tickCount=38;
            m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=angle;m.setYRot(angle);
            float high=2;
            {
                var profile=RigProfiles.of(r.rig);
                high=profile.targetHeight()>0?profile.targetHeight():m.getBbHeight();
                var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+r.rig+".json"));
                String key=RoleMotion.clip(r.rig,m,clip);
                CastPreview.show(m,key,model.clip(key).length*(mode<2?.52f:.76f));
            }
            float sc=(ch-42)/high;
            if(r.key.equals("ju_mang"))sc*=.66f;
            if(r.key.equals("qi_cai_zhu"))sc*=.67f;
            g.enableScissor(x+2,y+1,x+cw-2,y+ch-27);
            InventoryScreen.renderEntityInInventory(g,(float)cx,y+ch-31.0f,sc,new Vector3f(),
                    new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
            g.disableScissor();
        }
        g.flush();
    }
}
