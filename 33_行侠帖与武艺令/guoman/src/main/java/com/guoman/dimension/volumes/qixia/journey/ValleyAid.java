package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaQi;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.chord.Gathering;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.joml.Vector3f;
import java.util.List;

/** The three defenses belong to the round, not the encounter. Pulling out of a wave does not
 * let a player change that choice or collect a second heal. No extra fighter can steal the kill. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class ValleyAid {
    private ValleyAid(){}
    static final String KEY="valley_aid";
    public static final List<String> HELP=List.of("独自迎战","对本阵敌手伤害提高 15%","本阵敌手减速 8 秒",
            "本阵弓手和飞矢伤害减半","本阵敌手对你的伤害降低 15%","疾行与跳跃提升 10 秒","立即回复 3 颗心","立即恢复 45 真气");
    public static int choice(int packed,int leg){return leg>=0&&leg<3?(packed>>>(leg*3))&7:0;}
    public static boolean used(int packed,int n){
        return n>0&&(choice(packed,0)==n||choice(packed,1)==n||choice(packed,2)==n);
    }
    static String check(ServerPlayer p,int n){
        var d=Journey.data(p);
        if(d.getInt("seals")!=LettersRoad.ALL||n<0||n>7||Journey.leg(p)<0||Journey.leg(p)>=3)return "信印未齐。";
        int packed=d.getInt(KEY);
        if(n==0)return "";
        if(choice(packed,Journey.leg(p))!=0)return "这一阵已经请过人了。";
        if(used(packed,n))return "这位侠客本轮已经出过手。";
        if(n==7&&Gathering.wound(p)>0)return "重伤时无法回气，请换一道信印。";
        if(n==7&&QixiaQi.get(p)>=QixiaQi.max(p))return "真气已满，留给下一阵吧。";
        if(n==6&&p.getHealth()>=p.getMaxHealth())return "气血已满，留给下一阵吧。";
        return "";
    }
    static void apply(ServerPlayer p,int n){
        if(n==0)return;
        var d=Journey.data(p);
        d.putInt(KEY,d.getInt(KEY)|(n<<(3*Journey.leg(p))));
        switch(n){
            case 2 -> RoadBattle.chill(p);
            case 5 -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,200,1));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP,200,0));
            }
            case 6 -> p.heal(6f);
            case 7 -> QixiaQi.restore(p,45);
        }
        var l=p.serverLevel();
        int rgb=Journey.COLORS[n-1];
        var ink=new DustParticleOptions(new Vector3f((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f),1.45f);
        for(int i=0;i<22;i++){
            double t=i*Math.PI/11;
            l.sendParticles(ink,p.getX()+1.18*Math.cos(t),p.getY()+.34+i*.052,p.getZ()+1.18*Math.sin(t),2,.06,.1,.06,0);
        }
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE,p.getSoundSource(),.8f,.69f+n*.09f);
        Journey.tell(p,LettersRoad.BOOK.get(n-1).from()+"助阵  ·  "+HELP.get(n));
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void damage(LivingDamageEvent.Pre e){
        if(e.getNewDamage()<=0)return;
        if(e.getEntity() instanceof QixiaFoeEntity foe&&e.getSource().getEntity() instanceof ServerPlayer owner){
            if(RoadBattle.aid(owner,foe)==1)e.setNewDamage(e.getNewDamage()*1.15f);
        }else if(e.getEntity() instanceof ServerPlayer owner&&e.getSource().getEntity() instanceof QixiaFoeEntity foe){
            int n=RoadBattle.aid(owner,foe);
            if(n==4)e.setNewDamage(e.getNewDamage()*.85f);
            else if(n==3&&(foe.variant()==QixiaFoeVariant.GONG_SHOU||e.getSource().is(DamageTypeTags.IS_PROJECTILE)))
                e.setNewDamage(e.getNewDamage()*.5f);
        }
    }
}
