package com.guoman.dimension.client.bestiary;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.client.tome.QixiaTomeScreen;
import com.guoman.dimension.volumes.qixia.bestiary.*;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu.Row;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;
import java.util.List;

/** A single container owns both the field book and legacy reference. Coordinates use page units. */
public final class FieldGuideScreen extends QixiaTomeScreen {
    private static final int W=448,H=286, INK=0xff362b25, MUTE=0xff75614a, RED=0xff993e2c,
            GREEN=0xff245951, GOLD=0xffb68645, PAPER=0xfffff2d4;
    private static final String[] GROUPS={"全卷","七侠","魔教","人物","生灵","物品","未录","书签"};
    private static final String[] TABS={"见闻","寻踪","掉落","轶事","缘分"};
    private static final String[] ACT={"静候","行走","奔跑","出招","受击","绝技","起式","回式","蓄势","破势"};
    private record Zone(int x,int y,int w,int h,Runnable action) {
        boolean at(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}
    }
    private record Link(String id,String text){}
    private record Jump(Row row,int panel,int scroll) {}
    private final List<Zone> zones=new ArrayList<>();
    private final Deque<Jump> history=new ArrayDeque<>();
    private final Map<String,BestiaryDetails.Notes> notes=new HashMap<>();
    private List<FieldPoses.Action> poses=List.of();
    private void poseAt(int index){
        act=index;
        if(!poses.isEmpty())subjects.remove(selected.id());
    }
    private final Map<String,Entity> subjects=new LinkedHashMap<>();
    private final Map<String,String[]> raw=new HashMap<>();
    private final Map<String,String> titles=new HashMap<>();
    private final List<Row> found=new ArrayList<>();
    private final List<String> journal=new ArrayList<>();
    private final Map<Integer,Row> links=new HashMap<>();
    private final Map<Integer,ItemStack> icons=new HashMap<>();
    private int group,page,panel,scroll,act,skin,clock,queued,scene,focus;
    private float scale,ox,oy,mx,my,zoom=1,angle,tilt;
    private boolean tome,typing,drag;
    private Row selected;
    private String search="";
    private QixiaBestiaryText extra;
    public FieldGuideScreen(QixiaBestiaryMenu menu,Inventory inventory,Component title) {
        super(menu,inventory,title);
        try(var input=Minecraft.getInstance().getResourceManager().openAsReader(ResourceLocation.parse("guoman:bestiary/field.json"))){
            com.google.gson.JsonParser.parseReader(input).getAsJsonObject().entrySet().forEach(e->
                raw.put("minecraft:"+e.getKey(),new com.google.gson.Gson().fromJson(e.getValue(),String[].class)));
        }catch(Exception error){com.guoman.dimension.GuomanMod.LOGGER.warn("图鉴资料加载失败",error);}
        for(var row:menu.rows()){
            var e=FieldIndex.get(row.id());
            if(e!=null && row.unlocked())titles.put(row.id(),e.title().getString());
        }
        filter();
    }
    public static void receive(BestiaryDetails.Page reply){
        if(Minecraft.getInstance().screen instanceof FieldGuideScreen s && s.menu.containerId==reply.menu()){
            Row current=s.menu.row(reply.id());
            if(current==null || !current.unlocked() || s.isItem(current))return;
            s.notes.put(reply.id(),reply.notes());
            if(s.selected!=null && s.selected.id().equals(reply.id()))s.queued=0;
        }
    }
    @Override protected void init(){
        super.init();
        scale=Math.min((width-6f)/W,(height-4f)/H);
        scale=Math.min(1.45f,scale);
        ox=(width-W*scale)*.5f; oy=(height-H*scale)*.5f;
    }
    private boolean isItem(Row r){return r.id().startsWith("item/");}
    private String title(Row r){return titles.getOrDefault(r.id(),isItem(r)?"未录物品":"未录身影");}
    private String data(Row r,int i){var d=raw.get(r.id());return d==null||i>=d.length?"":d[i];}
    private boolean canon(Row r){return QixiaBestiaryCatalog.byId(r.id())!=null;}
    private String kind(Row r){
        if(isItem(r))return "物品";
        if(!r.unlocked())return "未收录";
        if(canon(r)){
            if(r.id().equals("qixia_heart_tiger"))return "魔教";
            if(r.id().equals("qixia_qilin"))return "灵兽";
            return FieldIndex.get(r.id()).kind().cn();
        }
        return switch(data(r,0)){case "NETHER"->"下界";case "WATER"->"水域";case "END"->"末地";case "OVERWORLD"->"主世界";default->"异域";};
    }
    private void filter(){
        found.clear();
        for(var r:menu.rows()){
            var e=FieldIndex.get(r.id());
            if(e==null)continue;
            if(!search.isBlank() && (!r.unlocked() ||
                    !(title(r)+" "+e.key()+" "+kind(r)).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))))continue;
            if(switch(group){
                case 1->kind(r).equals("七侠"); case 2->kind(r).equals("魔教");
                case 3->!isItem(r)&&e.key().getNamespace().equals("guoman");
                case 4->!isItem(r)&&!e.key().getNamespace().equals("guoman");
                case 5->isItem(r);case 6->!r.unlocked(); case 7->r.unlocked()&&menu.pins.contains(r.id()); default->true;
            })found.add(r);
        }
        page=0;
    }
    private int pages(){return Math.max(1,(found.size()+7)/8);}
    private void turn(int delta){page=Math.clamp(page+delta,0,pages()-1);}
    private void visit(Row r){
        if(r==null)return;
        if(selected!=null && selected!=r){if(history.size()>=30)history.removeFirst();history.addLast(new Jump(selected,panel,scroll));}
        if(selected!=null)subjects.remove(selected.id());
        poses=r.unlocked() && r.id().startsWith("minecraft:") && !r.id().equals("minecraft:end_crystal")
                ?FieldPoses.actions(r.id().substring(10),r.damage()>0):List.of();
        selected=r;panel=r.unlocked()?0:1;scroll=skin=act=scene=focus=0;zoom=1;angle=-12;tilt=0;drag=typing=false;
        extra=r.unlocked()&&canon(r)?QixiaBestiaryText.of(FieldIndex.get(r.id())):QixiaBestiaryText.blank();
        queued= r.unlocked() && !isItem(r) && menu.containerId>=0 && !notes.containsKey(r.id())?3:0;
        subjects.remove(r.id());
    }
    private void back(){
        typing=drag=false;
        if(tome){tome=false;return;}
        if(!history.isEmpty()){
            var old=history.removeLast();if(selected!=null)subjects.remove(selected.id());selected=null;visit(old.row());panel=old.panel();scroll=old.scroll();return;
        }
        if(selected!=null)subjects.remove(selected.id());
        selected=null;queued=0;
    }
    private void star(){
        var r=selected;
        if(!r.unlocked())return;
        if(!menu.pins.remove(r.id()))menu.pins.add(r.id());
        if(menu.containerId>=0)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,2*menu.rows().indexOf(r)+1);
        int saved=page;filter();turn(saved);
    }
    @Override protected void containerTick(){
        clock++;
        if(tome){super.containerTick();return;}
        if(queued>0 && --queued==0 && selected!=null && minecraft.gameMode!=null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,menu.rows().indexOf(selected)*2);
        for(var e:subjects.values())if(e!=null){
            if(selected!=null && !poses.isEmpty() && e==subjects.get(selected.id()) && e instanceof LivingEntity sample){
                FieldPoses.apply(sample,poses.get(act),sample.tickCount+1);
                continue;
            }
            e.tickCount++;
            if(e instanceof LivingEntity mob && selected!=null && e==subjects.get(selected.id())){
                if(selected!=null && act==3 && clock%21==1)mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                if(mob.swinging){mob.attackAnim=++mob.swingTime/7f;if(mob.swingTime>=7){mob.swinging=false;mob.attackAnim=0;mob.swingTime=0;}}
                mob.hurtTime=selected!=null && act==4?Math.max(0,10-clock%20):0;
                mob.walkAnimation.update(selected!=null && (act==1||act==2)?act*.48f:0,.5f);
            }
        }
    }
    private void text(GuiGraphics g,String s,int x,int y,int color){g.drawString(font,s,x,y,color,false);}
    private void center(GuiGraphics g,String s,int cx,int y,int color){text(g,s,cx-font.width(s)/2,y,color);}
    private void bar(GuiGraphics g,int x,int y,int w,int h,int color){g.fill(x,y,x+w,y+h,color);}
    private boolean hover(int x,int y,int w,int h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
    private void button(GuiGraphics g,int x,int y,int w,String label,boolean active,Runnable task){
        boolean hot=hover(x,y,w,15);
        zones.add(new Zone(x,y,w,15,task));
        bar(g,x,y,w,15,active?GREEN:hot?0xffe5bb78:0x22a9783d);
        bar(g,x,y+14,w,1,active?GOLD:0x66824d29);
        center(g,font.plainSubstrByWidth(label,w-2),x+w/2,y+3,active?PAPER:INK);
    }
    private void image(GuiGraphics g,String path,int x,int y,int w,int h){
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(ResourceLocation.parse("guoman:textures/gui/guide/"+path+".png"),x,y,w,h,0f,0f,1,1,1,1);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        zones.clear();
        if(tome){super.renderBg(g,partial,mouseX,mouseY);mx=mouseX;my=mouseY;button(g,4,4,49,"回图鉴",true,this::back);return;}
        mx=(mouseX-ox)/scale;my=(mouseY-oy)/scale;
        var pose=g.pose();pose.pushPose();pose.translate(ox,oy,0);pose.scale(scale,scale,1);
        image(g,"book",0,0,W,H);
        if(selected==null)directory(g);else detail(g);
        pose.popPose();
    }
    private void directory(GuiGraphics g){
        int count=menu.unlockedCount(), total=menu.rows().size(), next=Math.min(total,(count/5+1)*5);
        bar(g,32,24,17,17,RED);center(g,"录",40,28,PAPER);
        text(g,"江湖万象",55,27,INK);
        text(g,FieldIndex.rank(count)+"  "+count+"/"+total,117,27,GREEN);
        bar(g,32,46,173,3,0x44745837);bar(g,32,46,Math.round(173f*count/Math.max(1,total)),3,GOLD);
        text(g,count==total?"全卷集齐 · 山河有幸":("再录 "+(next-count)+" 种   "+(next%5==0?"下次奖励 "+FieldIndex.xp(next)+" 经验":"即将集齐")),32,55,RED);
        button(g,242,24,106,(typing?"› ":"")+ (search.isBlank()?"查已录名称 / ID":search)+(typing?"_":""),typing,()->typing=!typing);
        button(g,350,24,17,"×",false,()->{typing=false;search="";filter();});
        button(g,370,24,47,"手册",true,()->{typing=false;tome=true;});
        for(int i=0;i<GROUPS.length;i++){int k=i;button(g,242+i*22,49,21,GROUPS[i],i==group,()->{group=k;typing=false;filter();});}
        if(found.isEmpty()){center(g,group==7?"在条目中点收藏，留待下次寻访。":"没有符合条件的条目",118,137,MUTE);}
        for(int i=0;i<8&&page*8+i<found.size();i++){
            var r=found.get(page*8+i);
            int x=(i<4?32:242)+(i%2)*89,y=69+(i%4/2)*78;
            boolean hot=hover(x,y,85,75);
            zones.add(new Zone(x,y,85,75,()->visit(r)));
            bar(g,x,y,85,75,hot?RED:GOLD);
            bar(g,x+1,y+1,83,73,hot?0xffffeec0:0xfff4e0ba);
            if(r.unlocked()){
                image(g,background(r),x+2,y+2,81,55);
                picture(g,r,x+2,y+2,81,55,true);
            }else{
                art.sealed(g,FieldIndex.get(r.id()),x+2,y+2,81,55);
            }
            if(menu.pins.contains(r.id())){bar(g,x+3,y+3,12,12,RED);text(g,"★",x+5,y+5,PAPER);}
            if(menu.recent.equals(r.id())){bar(g,x+68,y+3,13,13,RED);text(g,"新",x+70,y+5,PAPER);}
            center(g,font.plainSubstrByWidth(title(r),80),x+42,y+60,hot?RED:INK);
        }
        text(g,"入手物品 · 交互或击败生灵",32,227,GREEN);
        var recent=menu.row(menu.recent);
        if(recent!=null)button(g,32,242,155,"新录  "+title(recent),false,()->visit(recent));
        else text(g,"右侧「手册」查配方与功法",32,243,MUTE);
        button(g,242,228,40,"上页",false,()->turn(-1));button(g,377,228,40,"下页",false,()->turn(1));
        center(g,(page+1)+"  /  "+pages(),329,231,INK);
        center(g,"共 "+found.size()+" 条  ·  滚轮翻页",329,247,MUTE);
    }

    private String background(Row r){
        if(isItem(r))return "biome_taiga";
        if(r==selected && scene>0){
            var n=notes.get(r.id());
            if(n!=null && !n.spawns().isEmpty()){
                String key=n.spawns().get((scene-1)%n.spawns().size()).id().split(":")[1];
                for(String k:List.of("ancient_city","bastion_remnant","end_city","fortress","igloo","mansion","mineshaft","monument","pillager_outpost","stronghold","swamp_hut","village_desert"))if(key.contains(k))return k;
                for(String k:List.of("basalt_deltas","beach","crimson","deep_dark","desert","jungle","lush_caves","mushroom","snow","swamp","taiga","warm_ocean"))if(key.contains(k))return "biome_"+k;
            }
        }
        if(r.id().contains("lantu"))return "biome_snow";
        if(r.id().contains("shali")||r.id().contains("ma_sanniang"))return "biome_swamp";
        if(r.id().contains("daben")||r.id().contains("niu_xuanfeng"))return "biome_desert";
        if(r.id().contains("tiaotiao"))return "biome_jungle";
        if(r.id().contains("dada") ||r.id().contains("hei_xiaohu"))return "biome_taiga";
        if(r.id().contains("elder"))return "biome_beach";
        if(r.id().contains("mo_jiao_xiaobing"))return "biome_deep_dark";
        if(r.id().contains("doudou"))return "biome_lush_caves";
        if(kind(r).equals("魔教"))return "biome_crimson";
        return switch(data(r,0)){case "END"->"end";case "NETHER"->"nether";case "WATER"->"water";default->"overworld";};
    }
    private List<String> variants(){
        if(!selected.unlocked())return List.of();
        return selected.id().startsWith("minecraft:") ? BestiaryVariants.labels(FieldIndex.get(selected.id()).key().getPath()):List.of();
    }
    private String rigName(Row r,Entity entity){
        if(entity instanceof com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity f)return f.variant().rig();
        String key=r.id().replaceFirst("^qixia_(hero_|cast_)?","");
        return switch(key) {
            case "zi_tu_shinv"->"zi_tu_shi_nv";case "elder"->"bai_mao";case "heart_tiger"->"hei_xinhu";case "qilin"->"qi_lin";
            case "lou_luo","ying_wei"->"fan_pai_base";
            default->RigProfiles.of(key)!=null?key:"mo_jiao_bing";
        };
    }
    private Entity make(Row r){
        var type=BuiltInRegistries.ENTITY_TYPE.get(FieldIndex.get(r.id()).key());
        var model=type.create(minecraft.level);
        if(model==null)return null;
        if(model instanceof LivingEntity sample && r.id().startsWith("minecraft:")){
            FieldPoses.setup(sample,r.id().substring(10));
            FieldPoses.apply(sample,r==selected && !poses.isEmpty()?poses.get(act):FieldPoses.Action.IDLE,1);
        }
        if(r==selected && !variants().isEmpty()){
            if(model instanceof LivingEntity l)BestiaryVariants.apply(l,skin);
        }
        if(canon(r) && model instanceof Mob m)com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout.initial(m);
        model.setCustomName(null);model.setCustomNameVisible(false);
        if(model instanceof net.minecraft.world.entity.decoration.ArmorStand stand)stand.setShowArms(true);
        return model;
    }
    private void picture(GuiGraphics g,Row r,int x,int y,int w,int h,boolean small){
        if(isItem(r)){
            CollectionArt.item(g,CollectionArt.stack(FieldIndex.get(r.id())),x+w*.5f,y+h*.5f,h*.78f);
            return;
        }
        if(!subjects.containsKey(r.id())){
            if(subjects.size()>16)subjects.clear();
            try{subjects.put(r.id(),make(r));}catch(RuntimeException|LinkageError broken){subjects.put(r.id(),null);}
        }
        Entity e=subjects.get(r.id());
        if(e==null){center(g,kind(r),x+w/2,y+h/2,PAPER);return;}
        float yaw=180+(small?-15:angle);
        float tall=Math.max(.38f,e.getBbHeight()),wide=Math.max(.35f,e.getBbWidth());
        if(e instanceof LivingEntity living){
            living.yBodyRot=living.yBodyRotO=living.yHeadRot=living.yHeadRotO=yaw;
            living.setYRot(yaw);living.yRotO=yaw;living.setXRot(0);
            if(canon(r)&&e instanceof Mob m){
                var profile=RigProfiles.of(rigName(r,m));
                if(profile!=null){
                    tall=profile.targetHeight();wide=Math.max(wide,tall*.77f);
                    String clip=switch(small?0:act){
                        case 1->profile.walk();case 2->profile.run()!=null?profile.run():profile.walk();
                        case 3->profile.attack();case 4->profile.hurt();case 5->profile.special();
                        case 6,7,8,9->RoleMotion.clip(profile.rig(),m,switch(act){case 6->"lead";case 7->"turn";case 8->"wind";default->"break";});
                        default->profile.idle();
                    };
                    CastPreview.show(m,clip==null?profile.idle():clip,clock*(act==2?.081f:.05f));
                }
            }
        }
        float sc=Math.min(h*.835f/tall,w*.81f/wide)*(small?1:zoom);
        if(r.id().equals("minecraft:cow") || r.id().equals("minecraft:mooshroom"))sc*=.83f;
        if(r.id().contains("ender_dragon"))sc*=.61f;
        if(r.id().contains("ju_mang"))sc*=.7f;
        if(r.id().endsWith("ghast")||r.id().endsWith("squid"))sc*=.73f;
        if(focus==1&&!small)sc*=1.65f;
        float foot=y+h*.925f+(focus==1&&!small?sc*tall*.39f:0);
        g.flush();
        g.enableScissor(Math.round(ox+x*scale),Math.round(oy+y*scale),Math.round(ox+(x+w)*scale),Math.round(oy+(y+h)*scale));
        try{
            var turn=new Quaternionf().rotateZ((float)Math.PI).rotateX(small?0:tilt);
            if(e instanceof LivingEntity living){
                InventoryScreen.renderEntityInInventory(g,x+w*.5f,foot,sc,new Vector3f(),turn,new Quaternionf(),living);
            }else{
                var p=g.pose();p.pushPose();p.translate(x+w*.5f,foot,45);p.scale(sc,sc,-sc);p.mulPose(turn);
                minecraft.getEntityRenderDispatcher().render(e,0,0,0,yaw,1,p,g.bufferSource(),15728880);
                g.flush();p.popPose();
            }
        }finally{g.disableScissor();}
    }
    private void detail(GuiGraphics g){
        var r=selected;var e=FieldIndex.get(r.id());var n=notes.get(r.id());
        button(g,32,25,33,"返回",false,this::back);
        text(g,font.plainSubstrByWidth(title(r),94),71,28,INK);
        journal.clear();links.clear();icons.clear();
        if(!r.unlocked()){
            art.sealed(g,e,32,46,174,117);
            text(g,"墨影未明",32,179,GREEN);
            text(g,"初次收录可得经验与留名印记。",32,199,MUTE);
            text(g,"每五次收录还有额外奖励。",32,219,RED);
            text(g,"如何收录",242,28,RED);
            add(e.item()?"§物归行囊":"§相逢江湖");
            add(e.item()?"将实物放入自己的背包。拾取、合成、熔炼或从容器取出均可。":
                "走近对方后右键交互，或持本册潜行右键观察。亲手击败也能收录。");
            add(e.item()?"浏览配方和打开箱子不会提前点亮物品。":"远望或路过不会留下记录。");
            add("§留存");
            add("每人单独记录。收录后可以搜索、收藏和翻阅，离开世界后仍会保留。");
            lines(g);
            return;
        }
        button(g,167,25,39,menu.pins.contains(r.id())?"已藏":"收藏",menu.pins.contains(r.id()),this::star);
        image(g,background(r),32,46,174,117);
        picture(g,r,32,46,174,117,false);
        if(e.item()){
            var stack=CollectionArt.stack(e);
            text(g,"物品志",242,28,RED);
            text(g,"每组上限  "+stack.getMaxStackSize(),32,177,GREEN);
            text(g,stack.isDamageableItem()?"耐久  "+stack.getMaxDamage():"已入册 · 无需随身携带",32,194,INK);
            text(g,"登记编号",32,217,MUTE);
            String id=e.key().toString(), first=font.plainSubstrByWidth(id,173);
            text(g,first,32,230,GREEN);
            text(g,font.plainSubstrByWidth(id.substring(first.length()),173),32,242,GREEN);
            add("§"+title(r));
            var info=stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(minecraft.level),minecraft.player,
                    net.minecraft.world.item.TooltipFlag.NORMAL);
            for(int i=1;i<info.size();i++)add(net.minecraft.ChatFormatting.stripFormatting(info.get(i).getString()));
            if(journal.size()==1)add("已亲手取得这件物品。");
            add("§收藏记录");
            add(menu.recent.equals(r.id())?"最近一次收录的物品。":"这件物品已经永久入册。");
            add("点击收藏，可在书签中快速翻阅。");
            lines(g);
            return;
        }
        bar(g,33,47,37,13,0xbb18312d);center(g,kind(r),51,49,PAPER);
        if(r.unlocked()){
            var variants=variants();
            int actions=poses.isEmpty()?(canon(r)?10:5):poses.size();
            if(!r.id().equals("minecraft:end_crystal"))
                button(g,32,169,41,poses.isEmpty()?ACT[act]:poses.get(act).label,true,()->poseAt((act+1)%actions));
            else text(g,"结晶",40,172,MUTE);
            if(!variants.isEmpty())button(g,76,169,65,variants.get(skin),false,()->{skin=(skin+1)%variants.size();subjects.remove(r.id());});
            else button(g,76,169,65,focus==0?"局部放大":"全身",focus>0,()->focus=1-focus);
            button(g,144,169,29,hasVoice()?"听声":"清音",false,this::listen);
            button(g,176,169,30,"复位",false,()->{angle=tilt=0;zoom=1;focus=0;poseAt(0);});
            int a=32;
            for(String s:List.of("生命 "+number(r.health()),"护甲 "+number(r.armor()),"攻击 "+number(r.damage()))){
                bar(g,a,191,56,22,0x33ad753e);center(g,font.plainSubstrByWidth(s,54),a+28,198,GREEN);a+=59;
            }
            text(g,"拖动旋转 · 滚轮缩放 · 右键特写",32,220,MUTE);
            String xp=n!=null&&n.experience()>=0?"基础经验 "+n.experience():"基础属性仅供参考";
            text(g,xp,32,232,RED);
            if(n!=null&&!n.spawns().isEmpty())button(g,32,244,172,scene==0?"切换栖息地":where(n.spawns().get(scene-1)),false,()->scene=(scene+1)%(n.spawns().size()+1));
            else text(g,font.plainSubstrByWidth(r.id(),169),32,245,MUTE);
        }
        for(int i=0;i<TABS.length;i++){
            int k=i;button(g,242+35*i,25,33,TABS[i],panel==i,()->{if(r.unlocked()||k==1){panel=k;scroll=0;}});
        }
        journal.clear();links.clear();icons.clear();
        if(panel==1){
            add("§寻访线索");
            add(canon(r)?extra.findingOr(e.finding()):data(r,7).isBlank()?"循着同类生物的踪迹寻找，或查看当地生物群系。":data(r,7));
            if(n!=null){
                add("§"+n.placement()+"  ·  "+n.total()+" 处生成记录");
                add("权重为同类相对值，后列为每群数量。");
                if(!n.egg().isBlank())item(n.egg(),"刷怪蛋");
                for(var spot:n.spawns())add(where(spot)+"  "+spot.weight()+"  ×"+spot.min()+"~"+spot.max());
                if(n.total()==0)add("未登记常规群系或结构刷新，留意剧情与特殊生成。");
            }
        }else if(panel==0){
            add("§"+kind(r)+"  /  行为");
            add(canon(r)?extra.behaviorOr(e.behavior()):data(r,3));
            if(!data(r,2).isBlank()&&!data(r,2).equals("@"))add("招式  "+data(r,2).replace("¹",""));
            if(n!=null&&!n.goals().isEmpty()){add("§习性");add(String.join("、",n.goals()));}
            add("§身形");var type=BuiltInRegistries.ENTITY_TYPE.get(e.key());
            add(String.format(Locale.ROOT,"宽 %.2f  ·  高 %.2f 格",type.getWidth(),type.getHeight()));
        }else if(panel==2){
            add("§战利品  /  条件概率估算");
            if(n==null)add("正在向服务器查阅……");
            else if(n.drops().isEmpty())add("没有可解析的固定掉落。剧情奖励和特殊事件另计。");
            else for(var drop:n.drops()){
                item(drop.item(),"");add(drop.amount()+"  "+drop.probability());add(drop.condition());
            }
            if(n!=null&&n.partial())add("部分资料未能展示。");
        }else if(panel==3){
            add("§江湖小传");add(canon(r)?extra.storyOr(e.story()):data(r,5));
            if(!data(r,8).isBlank()){add("§卷外短篇 · 创作");add(data(r,8));}
            if(journal.size()==1)add("暂无小传，先从寻踪页认识它。");
            if(!data(r,4).isBlank())add("资料来源  Minecraft.net");
        }else{
            add("§缘分  /  点名字翻阅");
            for(var link:connections(r)){
                var dest=menu.row(link.id());if(dest==null)continue;
                if(!dest.unlocked())continue;
                links.put(journal.size(),dest);add("› "+title(dest));add(mask(link.text()));
            }
            if(links.isEmpty())add("暂未记载关联，可从目录继续寻访。");
        }
        lines(g);
    }
    private void lines(GuiGraphics g){
        scroll=Math.clamp(scroll,0,Math.max(0,journal.size()-14));
        for(int j=0;j<14 && scroll+j<journal.size();j++){
            int line=scroll+j,y=51+13*j;String s=journal.get(line);
            if(s.startsWith("§")){bar(g,242,y-1,2,10,GOLD);text(g,s.substring(1),249,y,RED);}
            else if(links.containsKey(line)){
                Row destination=links.get(line);
                zones.add(new Zone(242,y-1,170,12,()->visit(destination)));
                text(g,s,243,y,hover(242,y-1,170,12)?RED:GREEN);
            }else if(icons.containsKey(line)){
                g.pose().pushPose();g.pose().translate(242,y-2,0);g.pose().scale(.76f,.76f,1);g.renderItem(icons.get(line),0,0);g.pose().popPose();
                text(g,s,258,y,GREEN);
            }else text(g,s,242,y,INK);
        }
        if(journal.size()>14){bar(g,416,50,2,182,0x3354392f);bar(g,416,50+scroll*182/journal.size(),2,14*182/journal.size(),RED);}
        button(g,242,233,35,"上翻",false,()->scroll=Math.max(0,scroll-10));
        button(g,382,233,35,"下翻",false,()->scroll+=10);
        center(g,(scroll+1)+"–"+Math.min(journal.size(),scroll+14)+" / "+journal.size(),328,236,MUTE);
    }

    private List<Link> connections(Row r){
        var out=new ArrayList<Link>();
        if(canon(r)){
            if(r.id().contains("ma_sanniang"))out.add(new Link("qixia_hero_shali","曾冒名顶替的紫云剑主。"));
            if(r.id().contains("shali"))out.add(new Link("qixia_cast_ma_sanniang","冒充紫云剑主的魔教卧底。"));
            if(r.id().contains("heart_tiger"))out.add(new Link("qixia_hei_xiaohu","黑心虎之子。"));
            if(r.id().contains("hei_xiaohu"))out.add(new Link("qixia_heart_tiger","魔教教主，黑小虎之父。"));
            if(kind(r).equals("七侠"))out.add(new Link("qixia_qilin","七剑合璧，共护麒麟。"));
            if(!r.id().equals("qixia_hero_hongmao"))out.add(new Link("qixia_hero_hongmao","长虹剑主，七侠之首。"));
            if(!r.id().equals("qixia_heart_tiger"))out.add(new Link("qixia_heart_tiger","为麒麟而来的魔教教主。"));
        }else for(String part:data(r,6).split(";")){
            String[] pair=part.split(":",2);
            if(pair.length==2)out.add(new Link("minecraft:"+pair[0],pair[1]));
        }
        return out;
    }
    private String where(BestiaryDetails.Spawn s){
        String key=(s.structure()?"structure.":"biome.")+s.id().replace(':','.');
        return (s.structure()?"结构 · ":s.inWorld()?"":"仅注册 · ")+(I18n.exists(key)?I18n.get(key):s.id().split(":")[1]);
    }
    private String number(float x){return x<0?"—":String.format(Locale.ROOT,x%1==0?"%.0f":"%.1f",x);}
    private void add(String line){
        if(line==null||line.isBlank())return;
        if(selected!=null && selected.unlocked())line=mask(line);
        if(line.startsWith("§")){journal.add("§"+font.plainSubstrByWidth(line.substring(1),160));return;}
        while(!line.isBlank()){
            var cut=font.plainSubstrByWidth(line,170);
            if(cut.isEmpty())break;
            journal.add(cut);line=line.substring(cut.length()).stripLeading();
        }
    }
    private void item(String id,String prefix){
        var key=ResourceLocation.tryParse(id);
        if(key==null||!BuiltInRegistries.ITEM.containsKey(key))return;
        var stack=new ItemStack(BuiltInRegistries.ITEM.get(key));
        var entry=FieldIndex.byItem(stack.getItem());
        if(entry!=null && (menu.row(entry.id())==null || !menu.row(entry.id()).unlocked())){
            add(prefix.isBlank()?"未录物品":prefix+" · 未录物品");
            return;
        }
        icons.put(journal.size(),stack);
        journal.add(font.plainSubstrByWidth(prefix+" "+stack.getHoverName().getString(),150));
    }
    private void play(SoundEvent sound){minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound,1f,.65f));}
    private boolean hasVoice(){
        var id=ResourceLocation.tryParse(data(selected,1));
        return id!=null && !id.getPath().isEmpty() && BuiltInRegistries.SOUND_EVENT.containsKey(id);
    }
    private void listen(){
        String key=data(selected,1);
        if(!key.isBlank()){
            var id=ResourceLocation.tryParse(key);
            if(id!=null && BuiltInRegistries.SOUND_EVENT.containsKey(id)){play(BuiltInRegistries.SOUND_EVENT.get(id));return;}
        }
        play(SoundEvents.AMETHYST_BLOCK_CHIME);
    }
    @Override public boolean mouseClicked(double x,double y,int b){
        if(tome){
            if(x<=53&&y<=19){back();return true;}
            return super.mouseClicked(x,y,b);
        }
        double px=(x-ox)/scale,py=(y-oy)/scale;
        if(selected!=null && selected.unlocked() && !isItem(selected) && px>=32&&px<=206&&py>=46&&py<=163){
            if(b==1)focus=1-focus;else drag=true;
            return true;
        }
        if(b==1){back();return true;}
        if(b==0)for(var zone:zones)if(zone.at(px,py)){zone.action().run();play(SoundEvents.BOOK_PAGE_TURN);return true;}
        typing=false;return true;
    }
    @Override public boolean mouseReleased(double x,double y,int b){drag=false;return tome?super.mouseReleased(x,y,b):true;}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){
        if(tome)return super.mouseDragged(x,y,b,dx,dy);
        if(drag){angle+=dx*1.45/scale;tilt=Math.clamp(tilt+(float)dy*.018f/scale,-1f,1f);}return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(tome)return super.mouseScrolled(x,y,dx,dy);
        if(selected==null)turn(dy<0?1:-1);
        else if(selected.unlocked() && !isItem(selected) && (x-ox)/scale<220)zoom=Math.clamp(zoom+(float)dy*.14f,.55f,2.4f);
        else scroll=Math.max(0,scroll+(dy<0?3:-3));
        return true;
    }
    @Override public boolean charTyped(char c,int mods){
        if(typing&&!tome&&selected==null){if(c==47 && search.isEmpty())return true;if(!Character.isISOControl(c)&&search.length()<36){search+=c;filter();}return true;}
        return super.charTyped(c,mods);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(typing){
            if(key==259&&!search.isEmpty()){search=search.substring(0,search.length()-1);filter();}
            if(key==256||key==257)typing=false;
            return true;
        }
        if((key==256||key==259)&&(tome||selected!=null)){back();return true;}
        if(!tome){
            if(key==263||key==262){
                int d=key==263?-1:1;
                if(selected==null)turn(d);else if(selected.unlocked()&&!isItem(selected)){panel=Math.floorMod(panel+d,TABS.length);scroll=0;}
                return true;
            }
            if(key==47&&selected==null){typing=true;return true;}
        }
        return super.keyPressed(key,scan,mods);
    }
}
