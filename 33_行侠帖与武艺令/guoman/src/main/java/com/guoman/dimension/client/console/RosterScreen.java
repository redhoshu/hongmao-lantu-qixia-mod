package com.guoman.dimension.client.console;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.fx.InkPath;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.mount.QixiaQilinSystem;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Three views of one detached entity. Uses its live renderer, never spawns or edits an NPC. */
public final class RosterScreen extends Screen {
    private record Entry(String title,String rig,EntityType<? extends Mob> type,QixiaIdentity owner,String geometry){
        Entry(String title,String rig,EntityType<? extends Mob> type,QixiaIdentity owner){
            this(title,rig,type,owner,rig);
        }
    }
    private final Screen parent;
    private final List<Entry> cast=new ArrayList<>();
    private Mob sample;
    private RigProfile profile;
    private int current,mood,action;
    private float yaw;
    private boolean large;
    private int page;
    private RigModel.Clip motion;
    private boolean playing,steady;
    private float fraction;
    private long lastFrame;
    private boolean draws;
    private static final int CELLS=5;
    private String actualPose;
    private Vector3f[] extent,eye;
    private static final float PI=(float)Math.PI;
    private static final String[] MOOD={"平静","说话","亲近","惊讶","警觉","交战","受伤","防守","疲惫","倒下","运功","闭目"};
    private static final String[] POSE={"静立","行走","出招","受击","兵器","收势"};
    private static final int GOLD=0xffffd78f,JADE=0xff82e1c6,TEXT=0xffe5eddf;
    public RosterScreen(Screen parent,String start){
        super(Component.literal("群侠谱"));
        this.parent=parent;
        for(var i:QixiaIdentity.values())cast.add(new Entry(i.cn(),i.id(),QixiaHeroEntities.type(i),i));
        cast.add(new Entry("白猫","bai_mao",QixiaElder.TYPE.get(),null));
        cast.add(new Entry("黑心虎","hei_xinhu",HeartTigerEntities.type(),null));
        for(var i:QixiaCastRole.values())cast.add(new Entry(i.cn(),i.rig(),QixiaCastEntities.type(i),null));
        for(var i:QixiaFoeVariant.values())cast.add(new Entry(i.cn(),i.rig(),QixiaFoeEntities.type(i),null,i.tex()));
        cast.add(new Entry("麒麟","qi_lin",QixiaQilinSystem.TYPE.get(),null));
        for(int i=0;i<cast.size();i++)if(cast.get(i).rig.equals(start)){current=i;break;}
    }
    @Override protected void init(){load();}
    public int count(){return cast.size();}
    public String subject(){return cast.get(current).title;}
    public int drawn(){return page;}
    public void select(int index,int expression,int motion,float turn,boolean zoom){
        current=Math.floorMod(index,cast.size());
        mood=Math.floorMod(expression,MOOD.length);
        action=Math.floorMod(motion,POSE.length);
        yaw=turn;large=zoom;load();
    }
    private void drop(){
        if(sample==null)return;
        CastPreview.show(sample,null,0);BowPose.preview(sample,-1);Mood.override(sample,null);sample=null;
    }
    @Override public void removed(){drop();}
    private void load(){
        drop();
        actualPose=POSE[action];extent=eye=null;motion=null;draws=false;lastFrame=0;steady=playing;
        if(minecraft==null||minecraft.level==null)return;
        var pick=cast.get(current);
        profile=RigProfiles.of(pick.rig);
        if(profile==null)return;
        sample=pick.type.create(minecraft.level);
        if(sample==null)return;
        sample.tickCount=40;sample.setOnGround(true);sample.setCustomNameVisible(false);
        if(action==4||action==5){
            if(pick.owner!=null)sample.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(pick.owner).get()));
            else if(pick.rig.equals("bai_mao"))sample.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.ELDER_SWORD.get()));
            else if(sample instanceof QixiaFoeEntity foe) QixiaFoeGear.equip(foe);
            else if(pick.rig.equals("ma_sanniang"))sample.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(QixiaIdentity.SHALI).get()));
            else if(pick.rig.equals("heihu_guard")||pick.rig.equals("mo_jiao_xiaobing"))
                sample.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.MO_DAO.get()));
            if(action==4&&sample.getMainHandItem().isEmpty())actualPose="招式";
        }else{
            sample.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            sample.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        }
        var rig=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+pick.geometry+".json"));
        if(rig==null){drop();return;}
        String anim=switch(action){case 1->profile.walk();case 2,4->profile.attack();case 3->profile.hurt();default->profile.idle();};
        if(anim==null || !rig.has(anim)){
            if(action==3&&rig.has("hurt"))anim="hurt";
            if((action==2||action==4)&&rig.has("attack"))anim="attack";
        }
        if(action==4&&sample.getMainHandItem().isEmpty()&&profile.special()!=null&&rig.has(profile.special()))anim=profile.special();
        if(anim==null||!rig.has(anim)){
            if(action==2&&profile.special()!=null&&rig.has(profile.special())){anim=profile.special();actualPose="招式";}
            else {anim=profile.idle();actualPose=POSE[0];}
        }
        motion=anim==null?null:rig.clip(anim);
        draws=action==4&&!sample.getMainHandItem().isEmpty();
        float t=action==0?.08f:action==1?.22f:action==4&&pick.rig.equals("daben")?.42f:.51f;
        fraction=playing?0:draws?t*.64f+.18f:t;
        stage();
        if(action==5){
            if(!sample.getMainHandItem().isEmpty()){
                CastPreview.reach(sample,0);
                actualPose="收起";
            }else actualPose="静立";
        }
        Mood.override(sample,Mood.values()[mood]);
        String center=switch(pick.rig){case "ju_mang"->"skull";case "qi_cai_zhu"->"face_shell";case "qi_lin"->"face";default->null;};
        if(center!=null){
            extent=CastPreview.corners(sample,rig,null);
            eye=CastPreview.corners(sample,rig,center);
        }
    }
    public boolean available(){return sample!=null&&motion!=null;}
    private void stage(){
        if(sample==null||motion==null)return;
        float t=draws?Math.clamp((fraction-.18f)/.64f,0,1):fraction;
        boolean shooting=draws&&cast.get(current).rig.equals("gong_shou");
        float grip=draws?Math.clamp(Math.min(fraction,1-fraction)/.18f,0,1):action==5?0:-1;
        sample.tickCount=40+(int)(fraction*motion.length*20);
        CastPreview.show(sample,motion.name,motion.length*Math.min(.9999f,t),draws&&grip>=.999f);
        if(grip>=0)CastPreview.reach(sample,grip);
        if(draws&&grip>=.999f){
            InkPath school=switch(SevenBlade.slot(sample.getMainHandItem())){
                case 0->InkPath.FIRE; case 1->InkPath.ICE; case 2->InkPath.PURPLE;
                case 3->InkPath.RAIN; case 4->InkPath.THUNDER; case 5->InkPath.FLASH;
                case 6->InkPath.WIND; default->null;
            };
            if(school!=null)CastPreview.form(sample,school,t);
        }
        if(shooting)BowPose.preview(sample,grip>=.999f?Math.clamp(t*1.27451f,0,1):-1);
    }
    private void toggle(){
        playing=!playing;steady=true;
        lastFrame=0;
    }
    private void advance(){
        if(!playing||sample==null||motion==null)return;
        long now=net.minecraft.Util.getMillis();
        float dt=lastFrame==0?0:Math.clamp((now-lastFrame)/1000f,0,.1f);
        lastFrame=now;
        fraction=(fraction+dt*(draws?.64f:1f)/Math.max(.25f,motion.length))%1f;
        stage();
    }
    private void step(int d){
        if(sample==null||motion==null)return;
        seek((1+fraction+d*(draws?.64f:1f)/Math.max(8,30*motion.length))%1f);
    }
    /** Keep the same camera on the last displayed frame when pausing or stepping. */
    public void seek(float point){
        if(!Float.isFinite(point))return;
        playing=false;steady=true;lastFrame=0;
        fraction=Math.clamp(point,0f,1f);
        stage();
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(minecraft.player==null||!minecraft.player.isCreative()||!minecraft.player.isAlive())minecraft.setScreen(null);
    }
    private void view(GuiGraphics g,int j,int top,int bot){
        var pick=cast.get(current);
        int left=j*width/3+6,right=(j+1)*width/3-6;
        int mid=(left+right)/2,h=bot-top;
        float turn=yaw+switch(j){case 1->87;case 2->-11;default->172;};
        g.fillGradient(left,top,right,bot,0xff15313b,0xff325056);
        g.fill(left,top,right,top+1,0xff82765b);
        g.fill(left,bot-1,right,bot,0xff678c88);
        if(sample==null){g.drawCenteredString(font,"未载入",mid,(top+bot)/2,0xffff9285);return;}
        float size=profile.targetHeight()>0?profile.targetHeight():sample.getBbHeight();
        float zoom=large?1.78f:1;
        float object=switch(pick.rig){case "ju_mang"->2.68f;case "qi_cai_zhu"->3.09f;case "qi_lin"->1.71f;default->action==4?1.22f:1.08f;};
        float scale=Math.min(h*.901f,(right-left)*1.274f/object)*zoom/size;
        if(large)scale=h*.82f*zoom/size;
        float floor=top+(h+scale*size)/2;
        if(large)floor=top+scale*size+h*.06f;
        Vector3f[] points=large?eye:extent;
        if(points!=null && points.length>0){
            float c=(float)Math.cos(PI*turn/180),s=(float)Math.sin(PI*turn/180);
            float loX=Float.MAX_VALUE,hiX=-Float.MAX_VALUE,loY=Float.MAX_VALUE,hiY=-Float.MAX_VALUE;
            for(var v:points){
                float x=c*v.x-s*v.z;
                loX=Math.min(loX,x);hiX=Math.max(hiX,x);
                loY=Math.min(loY,v.y);hiY=Math.max(hiY,v.y);
            }
            float w=right-left-4;
            if(large){
                float span=switch(pick.rig){case "ju_mang"->.53f;case "qi_cai_zhu"->.68f;default->.67f;};
                scale=Math.min(w/span,h*1.65f)/size;
            }else scale=Math.min(w*.9f/Math.max(.1f,hiX-loX),h*.85f/Math.max(.1f,hiY-loY))/size;
            mid-=Math.round(scale*size*(loX+hiX)*.5f);
            floor=top+h*.5f+scale*size*(loY+hiY)*.5f;
        }
        if(action==4&&!large&&steady&&SevenBlade.slot(sample.getMainHandItem())>=0){
            // Leave room at both ends of the stroke; chasing the point every frame makes the camera pump.
            float room=right-left-6;
            scale=Math.min(room*.49f,h*.62f)/size;
            // Reserve forward reach without translating the camera on every action key.
            mid-=Math.round(Math.sin(PI*turn/180)*room*.145f);
            floor=top+h*.5f+scale*size*.60f;
        }else if(action==4&&!large&&CastPreview.swordEnds(sample)!=null){
            float c=(float)Math.cos(PI*turn/180),s=(float)Math.sin(PI*turn/180);
            float xl=-.355f,xr=.355f,yl=-.048f,yr=1.064f;
            for(var v:CastPreview.swordEnds(sample)){
                float x=c*v.x-s*v.z;
                xl=Math.min(xl,x-.087f);xr=Math.max(xr,x+.087f);
                yl=Math.min(yl,v.y-.07f);yr=Math.max(yr,v.y+.087f);
            }
            float room=right-left-6;
            scale=Math.min(scale,Math.min(room/(xr-xl),h/(yr-yl))/size);
            float side=scale*size;
            mid+=Math.round(Math.max(-room/2-xl*side,Math.min(0,room/2-xr*side)));
            floor=Math.max(top+yr*side,Math.min(top+(h+side)/2,bot+yl*side));
        }
        int shadow=(int)(scale*size*.258);
        if(!large)for(int k=0;k<3;k++){
            int r=shadow*(k+1)/3;g.fill(Math.max(left,mid-r),(int)floor-3+k,Math.min(right,mid+r),(int)floor+3-k,0x34091419);
        }
        sample.setYRot(turn);sample.yRotO=sample.yBodyRot=sample.yBodyRotO=sample.yHeadRot=sample.yHeadRotO=turn;
        g.enableScissor(left,top,right,bot);
        try{
            InventoryScreen.renderEntityInInventory(g,mid,floor,scale,new Vector3f(),
                    new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),sample);
        }finally{g.disableScissor();}
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float dt){
        advance();
        g.fillGradient(0,0,width,height,0xff071923,0xff11272a);
        int top=height>=250?33:23,bot=height-top-4;
        g.drawCenteredString(font,"群侠谱   /   "+subject()+"    "+(current+1)+" · "+cast.size(),width/2,(top-9)/2,GOLD);
        if(width>=508)g.drawString(font,"拖动旋转 · R 复位",66,(top-9)/2,0xff7aa99f);
        if(width>=508)g.drawString(font,"滚轮换人",width-101,(top-9)/2,0xff7aa99f);
        g.drawString(font,"‹ 上一位",10,(top-9)/2,TEXT);g.drawString(font,"下一位 ›",width-49,(top-9)/2,TEXT);
        for(int j=0;j<3;j++)view(g,j,top,bot);
        String[] tabs={"E "+MOOD[mood],"A "+actualPose,"Z "+(large?"全身":"特写"),(width<420?"":"空格 ")+(playing?"暂停":"播放"),"返回"};
        int len=(int)((width-14)*fraction);
        g.fill(7,bot,7+len,bot+1,GOLD);
        for(int i=0;i<CELLS;i++){
            int start=i*width/CELLS,end=(i+1)*width/CELLS;
            boolean over=mouseY>=bot&&mouseX>=start&&mouseX<end;
            if(over)g.fill(start+6,bot+4,end-6,height-5,0xff30535a);
            g.drawCenteredString(font,tabs[i],(start+end)/2,bot+((height-bot)-8)/2,over?GOLD:JADE);
        }
        page++;
    }
    private void turn(int by){select(current+by,mood,action,yaw,large);}
    private void pose(int d){select(current,mood,action+d,yaw,large);}
    private void emote(int d){select(current,mood+d,action,yaw,large);}
    @Override public boolean mouseClicked(double x,double y,int b){
        if(b==1){onClose();return true;}
        if(b!=0)return false;
        int top=height>=250?33:23;
        if(y<top){if(x<60||x>width-60)turn(x<width/2?-1:1);}
        else if(y>=height-top-4)switch((int)x*CELLS/width){
            case 0->emote(1);case 1->pose(1);case 2->large=!large;case 3->toggle();default->onClose();
        }
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double a,double b){if(b!=0)turn(b<0?1:-1);return true;}
    @Override public boolean mouseDragged(double x,double y,int k,double dx,double dy){
        if(k!=0)return false;
        yaw+=(float)(dx*360/Math.max(90,width*.53));return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        int d=hasShiftDown()?-1:1;
        switch(key){
            case GLFW.GLFW_KEY_LEFT -> turn(-1);
            case GLFW.GLFW_KEY_RIGHT -> turn(1);
            case GLFW.GLFW_KEY_R -> yaw=0;
            case GLFW.GLFW_KEY_E -> emote(d);
            case GLFW.GLFW_KEY_A -> pose(d);
            case GLFW.GLFW_KEY_Z -> large=!large;
            case GLFW.GLFW_KEY_SPACE -> toggle();
            case GLFW.GLFW_KEY_LEFT_BRACKET -> step(-1);
            case GLFW.GLFW_KEY_RIGHT_BRACKET -> step(1);
            default -> {return super.keyPressed(key,scan,mods);}
        }
        return true;
    }
}
