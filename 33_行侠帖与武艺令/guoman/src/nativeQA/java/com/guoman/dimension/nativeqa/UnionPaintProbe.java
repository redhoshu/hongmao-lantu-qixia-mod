package com.guoman.dimension.nativeqa;

import static com.guoman.dimension.nativeqa.UnionProbe.*;
import com.guoman.dimension.client.fx.*;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.fx.StrokePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

final class UnionPaintProbe {
    static final boolean ALL=mode.startsWith("paint"),CUES=mode.startsWith("cues"),REAL=mode.startsWith("live"),BASIC=mode.startsWith("swing");
    static final boolean ENABLED=ALL||CUES||REAL||BASIC,FIRST=mode.contains("first");
    static final String[] arts={"changhong.caihongmantian","bingpo.bingtianxuedi","ziyun.ziqidonglai","benlei.leitingwanjun",
        "qingguang.qinglongjiangmo","yuhua.dayufenfei","xuanfeng.tianxuandizhuan"};
    static final QixiaIdentity[] cast={QixiaIdentity.HONGMAO,QixiaIdentity.LANTU,QixiaIdentity.SHALI,QixiaIdentity.DABEN,
        QixiaIdentity.TIAOTIAO,QixiaIdentity.DOUDOU,QixiaIdentity.DADA};
    static volatile int tick=-30,index,request=-1;
    static volatile String failure;
    static int step,phase,draws,rows,miss;
    static boolean waiting;
    static void require(boolean ok,String note){
        if(!ok&&failure==null){failure=note;log("failure "+failure);}
    }
    static void server(ServerPlayer p){
        if(!started)return;
        int t=++tick;
        if(t==-29){
            p.teleportTo(p.serverLevel(),144.5,226,-10.4,0,0);
            p.serverLevel().setWeatherParameters(10000,0,false,false);
            p.serverLevel().setDayTime(1000);
            p.removeAllEffects();
            if(CUES)QixiaPlayerData.clearIdentity(p);
            p.setItemSlot(EquipmentSlot.MAINHAND,CUES?ItemStack.EMPTY:new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()));
        }
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if(t==-20&&!patch.isEpicFightMode())patch.toEpicFightMode(true);
        if(!REAL&&!BASIC)return;
        if(request<0)return;
        int i=request;
        var form=cast[i%7];
        if(t==0){
            p.teleportTo(p.serverLevel(),144.5,226,-10.4,0,0);
            QixiaPlayerData.setIdentity(p,form);
            QixiaPlayerData.setReputation(p,QixiaReputation.MAX);
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(form).get()));
            QixiaQi.set(p,QixiaQi.max(p));
            p.getPersistentData().remove("qixia:artcd:"+arts[i%7]);
            patch.setStamina(patch.getMaxStamina());
        }
        if(t==10){
            if(REAL){
                boolean accepted=QixiaArtCast.cast(p,arts[i%7],1);
                require(accepted,"server refused "+arts[i%7]+" qi="+QixiaQi.get(p));
                log("real "+arts[i%7]+" accepted="+accepted+" wind="+CombatStroke.winding(p));
            }else{
                var chain=SwordSchools.player(form.id());
                require(chain!=null,"no chain "+form.id());
                if(chain!=null)patch.playAnimationSynchronized(chain.get(i/7),0);
            }
        }
    }
    static void client(Minecraft mc){
        if(failure!=null||age>18000){
            UnionFieldProbe.reset(mc);end(mc,false,"idx="+num+" "+failure);return;
        }
        mc.options.hideGui=!FIRST;
        if(!FIRST&&tick>=-17)UnionFieldProbe.camera(mc,6.31,.52,2.34,1.44);
        if(REAL||BASIC){
            if(request<0&&tick>=0){tick=-2;request=takes[num];return;}
            if(request<0)return;
            if(tick>9&&PlayerPaint.move(mc.player).equals(arts[request%7]))draws++;
            if(tick>=(REAL?98:38)&&step>=10||tick>150){
                if(REAL)require(draws>0,"no real packet "+arts[request%7]);
                log("test "+request+" samples="+draws);
                step=0;draws=0;
                if(++num==takes.length){
                    UnionFieldProbe.reset(mc);
                    end(mc,failure==null,rows+" samples "+num+" actual abilities "+failure);
                    return;
                }
                tick=-2;request=takes[num];
            }
            return;
        }
        if(tick<0||waiting)return;
        int i=takes[num];
        var p=mc.player;
        if(CUES){
            var cue=PlayerFolio.cues().get(i);
            if(step==0)require(PlayerPaint.preview(null,cue,-1),cue.id());
            int time=cue.whole()?93:47;
            if(step==time/5||step==time/2||step==4*time/5)waiting=true;
            if(step==time+1){PlayerPaint.stop();advance(mc);}
        }else{
            var act=PlayerFolio.acts().get(i);
            var goal=p.pick(5,1,false).getLocation();
            if(step==0||step==7){
                // Drive the production packet receiver. No damage request is generated here.
                InkTrail.receive(new StrokePayload(p.getId(),act.id(),0,step==0?1:i%2==0?.85f:-.85f,step==0?7:0,goal));
                require(PlayerPaint.move(p).equals(act.id()),"unmapped "+act.id());
            }
            if(step==4||step==11||step==16)waiting=true;
            if(step==18){
                InkTrail.receive(new StrokePayload(p.getId(),act.id(),-1,1,-1,goal));
                require(!PlayerPaint.active(p),"didn't cancel "+act.id());
                advance(mc);
            }
        }
        step++;
    }
    static void advance(Minecraft mc){
        step=-1;phase=0;
        if(++num%20==0)log("checked "+num);
        if(num>=takes.length){
            UnionFieldProbe.reset(mc);
            end(mc,failure==null&&rows==takes.length*3,rows+" samples "+num+" "+failure);
        }
    }
    static String iName(){return PlayerFolio.cues().get(takes[num]).id();}
    static void frame(Minecraft mc){
        if(REAL||BASIC){
            if(request>=0){
                int[] times=REAL?new int[]{12,17,23,29,36,42,49,57,67,77}:new int[]{12,14,16,18,20,22,24,26,28,31};
                if(step<times.length&&tick>=times[step]){
                    shot(mc,request*10+step++);rows++;
                }
            }
            return;
        }
        if(!waiting)return;
        if(CUES)require(PlayerPaint.testing(),"preview disappeared "+iName()+" step="+step+" skill="+PlayerPaint.move(mc.player));
        shot(mc,takes[num]*10+phase++);rows++;
        waiting=false;
    }
}