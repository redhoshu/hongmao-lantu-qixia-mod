package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.maid.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.entity.ai.goal.AnimatedAttackGoal;
import yesman.epicfight.skill.SkillSlots;
import java.util.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class NativeProbe {
    private static final boolean ON=!"1".equals(System.getenv("GUOMAN_SCHOOLS")) && "NativeTest".equals(System.getProperty("guoman.nativePreview"));
    private static int time=-366,wait;
    private static volatile int frame,heroId,foeId;
    private static volatile boolean end,ui,taskPage;
    private static int hits,poses,playerHits,received;
    private static float largest;
    private static LivingEntity trainingTarget;
    private static String initialJob;
    private static QixiaHeroEntity hero;
    private static QixiaFoeEntity foe;
    private static EntityMaid maid,second;
    private static void report(String msg){System.out.println("[NativeProbe] "+msg);}
    private static void check(boolean ok,String msg){report((ok?"PASS ":"FAIL ")+msg);}
    @SubscribeEvent public static void damage(LivingDamageEvent.Post e){
        if(!ON)return;
        if(e.getEntity()==trainingTarget)report("training hit "+e.getSource().getClass()+" by "+e.getSource().getDirectEntity());
        if(e.getEntity()==trainingTarget && e.getSource().getDirectEntity() instanceof ServerPlayer &&
                e.getSource() instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource){
            playerHits++;report("player hit "+e.getNewDamage()+" tick="+time);
        }
        if(time>=420 && e.getEntity() instanceof ServerPlayer && e.getSource().getEntity()==hero && e.getNewDamage()>0){
            ++received;largest=Math.max(largest,e.getNewDamage());
            report("sparring t="+time+" amount="+e.getNewDamage()+" "+e.getSource().getClass().getSimpleName());
        }
        if(hero==null||foe==null)return;
        if((e.getEntity()==hero || e.getEntity()==foe) && e.getNewDamage()>0 &&
            (e.getSource().getEntity()==foe || e.getSource().getEntity()==hero)){
            hits++;
            if(hits<=6)report("impact tick="+time+" "+e.getSource().getClass().getName()+" amount="+e.getNewDamage());
        }
    }
    private static ItemStack item(String path){
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("guoman",path)));
    }
    private static EntityMaid recruit(ServerPlayer player,QixiaCastRole role){
        ServerLevel l=player.serverLevel();
        var actor=QixiaCastEntities.type(role).create(l);
        actor.moveTo(.5,204,-1.55,0,0);
        actor.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.MO_DAO.get()));
        l.addFreshEntity(actor);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaMaidItems.CAKE.get()));
        var result=actor.interact(player,InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var found=l.getEntitiesOfClass(EntityMaid.class,actor.getBoundingBox().inflate(2),
            m->m.isOwnedBy(player)&&m!=maid&&m.getPersistentData().getBoolean("qixia:recruited"));
        check(found.size()==1&&actor.isRemoved(),"recruit "+role+" "+result+" count="+found.size());
        if(found.isEmpty())return null;
        EntityMaid m=found.getFirst();
        check(m.getMainHandItem().is(QixiaFoeGear.MO_DAO.get()),"equipment retained "+role);
        check(m.getModelId().startsWith("guoman_qixia:"),"model="+m.getModelId());
        return m;
    }
    @SubscribeEvent public static void server(ServerTickEvent.Post event){
        if(!ON||end||event.getServer().getPlayerList().getPlayers().isEmpty())return;
        if(!event.getServer().getWorldPath(LevelResource.ROOT).normalize().endsWith("NativeTest"))return;
        var p=event.getServer().getPlayerList().getPlayers().getFirst();
        if(p.tickCount<18)return;
        ServerLevel l=p.serverLevel();
        try {
            time++;
            if(time==-365){
                report("begin "+l.dimension().location());
                p.setGameMode(GameType.CREATIVE);
                for(int x=-10;x<=10;x++)for(int z=-13;z<=7;z++)
                    l.setBlockAndUpdate(new BlockPos(x,203,z),((x+z)%5==0?Blocks.POLISHED_ANDESITE:Blocks.STONE_BRICKS).defaultBlockState());
                l.setDayTime(5000);
                l.setWeatherParameters(10000,0,false,false);
                p.teleportTo(l,.5,204,.55,180,8);
                p.getPersistentData().remove("guoman:epic_training_25");
                p.setItemInHand(InteractionHand.MAIN_HAND,item("qixia_changhong_sword"));
            }
            if(time==-345) p.teleportTo(l,.5,204,.55,180,8);
            if(time==-304) {
                p.teleportTo(l,.5,204,.55,180,8);
                p.setGameMode(GameType.SURVIVAL);
                p.getAbilities().flying=false;
                p.onUpdateAbilities();
                p.setHealth(p.getMaxHealth());
                var target=QixiaFoeEntities.type(QixiaFoeVariant.LOU_LUO).create(l);
                target.setNoAi(true);target.moveTo(.5,204,-1.3,0,0);l.addFreshEntity(target);
                trainingTarget=target;
            }
            if(time==-286) {
                var patch=EpicFightCapabilities.getServerPlayerPatch(p);
                check(patch.getSkill(SkillSlots.GUARD).requestHold(patch,new net.minecraft.nbt.CompoundTag()),"guard activation");
            }
            if(time==-286) {
                var patch=EpicFightCapabilities.getServerPlayerPatch(p);
                float before=p.getHealth(),stamina=patch.getStamina();
                report("holding="+patch.isHoldingAny()+" activated="+patch.getSkill(SkillSlots.GUARD).isActivated()+" yaw="+p.getYRot()+" origin="+p.position()+" target="+trainingTarget.position());
                p.hurt(p.damageSources().mobAttack(trainingTarget),4);
                check(p.getHealth()==before && patch.getStamina()<stamina,"guard hit hp="+p.getHealth()+" stamina="+stamina+" to "+patch.getStamina());
            }
            if(time==-281)EpicFightCapabilities.getServerPlayerPatch(p).resetHolding();
            if(time==-268) {
                p.teleportTo(l,.5,204,.55,180,8);
                trainingTarget.moveTo(.5,204,-1,0,0);
                trainingTarget.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            }
            if(time==-256) {
                var patch=EpicFightCapabilities.getServerPlayerPatch(p);
                report("player at "+p.position()+" vs "+trainingTarget.position()+" hand="+p.getMainHandItem()+" mode="+patch.isEpicFightMode()+" health="+trainingTarget.getHealth());
                check(patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch,new net.minecraft.nbt.CompoundTag()),"survival combo cast");
            }
            if(time==-218) {
                report("target health after="+trainingTarget.getHealth()+" dist="+trainingTarget.distanceTo(p));
                check(playerHits==1,"one hit per first swing count="+playerHits);
                if(trainingTarget!=null)trainingTarget.discard();
                var patch=EpicFightCapabilities.getServerPlayerPatch(p);
                var args=new net.minecraft.nbt.CompoundTag();args.putInt("direction",1);
                float stamina=patch.getStamina();
                boolean cast=patch.getSkill(SkillSlots.DODGE).requestCasting(patch,args);
                check(cast&&patch.getStamina()<stamina,"dodge stamina "+stamina+" to "+patch.getStamina());
            }
            if(time==-181){
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(l,.5,204,.55,180,8);
            }
            if(time==-144)p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
            if(time==-90)p.setItemInHand(InteractionHand.MAIN_HAND,item("qixia_changhong_sword"));
            if(time==-120 || time==-43 || time==21 || time==55){
                var patch=EpicFightCapabilities.getServerPlayerPatch(p);
                check(patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch,new net.minecraft.nbt.CompoundTag()),"player swing "+time);
            }
            if(time==25){
                var patch=EpicFightCapabilities.getServerPlayerPatch(p);
                check(patch!=null&&patch.isEpicFightMode(),"player battle mode");
                for(var slot:List.of(SkillSlots.DODGE,SkillSlots.GUARD))
                    check(!patch.getPlayerSkills().getSkillContainerFor(slot).isEmpty(),"skill "+slot);
                int count=0;int mapped=0;
                Set<String> schools=new TreeSet<>();
                Map<String,Integer> stats=new TreeMap<>();
                for(var i:BuiltInRegistries.ITEM){
                    var st=new ItemStack(i);
                    if(!EpicWeapons.handles(st))continue;
                    var cap=EpicFightCapabilities.getItemStackCapability(st);
                    String cat=cap.getWeaponCategory().toString();
                    stats.merge(cat,1,Integer::sum);count++;
                    if(!i.equals(QixiaFoeGear.FOE_BOW.get())){
                        var moves=cap.getAutoAttackMotion(patch);
                        if(moves==null || moves.size()!=5 || moves.stream().anyMatch(m->!m.registryName().getNamespace().equals("guoman"))){
                            report("FAIL player chain "+st+" "+(moves==null?"null":moves.stream().map(m->m.registryName().toString()).toList()));
                        }else {
                            schools.add(moves.getFirst().registryName().getPath().split("/")[1]);
                            mapped++;
                        }
                    }
                    if(BuiltInRegistries.ITEM.getKey(i).getPath().contains("_staff"))
                        check(cap.getStyle(patch).toString().equalsIgnoreCase("two_hand"),"two hands "+st+" "+cap.getStyle(patch));
                }
                check(mapped==77 && schools.size()==13,"melee="+mapped+" chains="+schools.size()+" "+schools);
                check(count>=70 && !stats.containsKey("NOT_WEAPON"),"weapons="+count+" "+stats);
            }
            if(time==47)p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
            if(time==74)maid=recruit(p,QixiaCastRole.MA_SANNIANG);
            if(time==87&&maid!=null){
                maid.moveTo(.5,204,-1.5,0,0);
                initialJob=maid.getTask().getUid().toString();
                var result=maid.interact(p,InteractionHand.MAIN_HAND);
                report("open "+result+" "+p.containerMenu.getClass().getName());
            }
            if(time==159){
                if(maid!=null)check(!maid.getTask().getUid().toString().equals(initialJob),"native task "+initialJob+" -> "+maid.getTask().getUid());
                p.closeContainer();
                if(maid!=null)maid.discard();
            }
            if(time==169)second=recruit(p,QixiaCastRole.MO_JIAO_XIAOBING);
            if(time==195){
                if(second!=null)second.discard();
                p.teleportTo(l,.5,204,-.35,180,10);
                hero=QixiaHeroEntities.type(QixiaIdentity.HONGMAO).create(l);
                foe=QixiaFoeEntities.type(QixiaFoeVariant.HEI_XIAOHU).create(l);
                hero.moveTo(-.95,204,-4.25,-90,0);foe.moveTo(1.95,204,-4.25,90,0);
                QixiaNpcLoadout.initial(hero);QixiaFoeGear.equip(foe);
                hero.setItemSlot(EquipmentSlot.MAINHAND,item("qixia_changhong_sword"));
                foe.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.MO_DAO.get()));
                l.addFreshEntity(hero);l.addFreshEntity(foe);
                heroId=hero.getId();foeId=foe.getId();
                for(Mob m:List.of(hero,foe)){
                    m.setPersistenceRequired();
                    var patch=EpicFightCapabilities.getEntityPatch(m,EpicNpcPatches.Patch.class);
                    check(patch!=null,"patch "+m.getType()+" "+m.getMainHandItem());
                }
                hero.setTarget(foe);foe.setTarget(hero);
            }
            if(time==209){
                for(Mob m:List.of(hero,foe)){
                    long n=m.goalSelector.getAvailableGoals().stream().filter(g->g.getGoal() instanceof AnimatedAttackGoal).count();
                    check(n==1,"animated attacks "+m.getType()+" goals="+n+" target="+m.getTarget());
                }
            }
            if(time>195 && time<416){
                var patch=EpicFightCapabilities.getEntityPatch(hero,EpicNpcPatches.Patch.class);
                if(patch!=null&&patch.getEntityState().inaction())poses++;
            }
            if(time==416){
                check(ui,"TLM client screen");
                check(poses>0,"server inaction frames="+poses);
                check(hits>0,"native duel hits="+hits);
                hero.discard();foe.discard();
            }
            if(time==420){
                p.setGameMode(GameType.SURVIVAL);p.setHealth(p.getMaxHealth());
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.teleportTo(l,.5,204,.55,180,8);
                hero=QixiaHeroEntities.type(QixiaIdentity.HONGMAO).create(l);
                hero.moveTo(.5,204,-1.01,0,0);
                hero.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(100);
                QixiaNpcLoadout.initial(hero);l.addFreshEntity(hero);
            }
            if(time>=420&&time<543){
                hero.goalSelector.removeAllGoals(g->true);hero.targetSelector.removeAllGoals(g->true);
                if(time==430||time==490){
                    hero.moveTo(.5,204,-1.01,0,0);hero.yHeadRot=hero.yBodyRot=0;
                    p.teleportTo(l,.5,204,.55,180,8);hero.setTarget(p);
                    var patch=EpicFightCapabilities.getEntityPatch(hero,EpicNpcPatches.Patch.class);
                    var strike=SwordSchools.strikes(hero).getLast();
                    patch.playAnimationSynchronized(strike.animation(),0);
                }
                if(time==466){
                    float fraction=switch(l.getDifficulty()){
                        case PEACEFUL -> 0f; case EASY -> .76f; case NORMAL -> 1f; case HARD -> 1.21f;
                    };
                    float cap=Math.min(24,p.getMaxHealth())*.39f*fraction;
                    check(received==1 && largest>0 && largest<=cap+.01f && p.isAlive(),
                            "unguarded finisher count="+received+" damage="+largest+" cap="+cap+" difficulty="+l.getDifficulty());
                }
                if(time==503)p.teleportTo(l,4.9,204,-1.0,90,8);
            }
            if(time==543){
                check(received==1,"leaving the blade path evades follow-up count="+received);
                hero.discard();p.setGameMode(GameType.CREATIVE);
                p.teleportTo(l,.5,204,-.35,180,10);p.setHealth(p.getMaxHealth());
                end=true;
            }
            frame=time;
        }catch(Throwable e){report("FAIL server "+e);e.printStackTrace();end=true;}
    }
    private static void shot(Minecraft mc,String label){
        Screenshot.grab(mc.gameDirectory,"native_"+label+".png",mc.getMainRenderTarget(),message->report("shot "+label));
    }
    private static int last=-370;
    private static String screen="";
    private static boolean selected;
    @SubscribeEvent public static void client(ClientTickEvent.Post event) {
        if(!ON)return;
        Minecraft mc=Minecraft.getInstance();
        try{
            String type=mc.screen==null?"none":mc.screen.getClass().getName();
            if(!screen.equals(type)){report("screen "+type+" "+(mc.screen==null?"":mc.screen.getTitle().getString()));screen=type;}
            if(mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen warning && frame==0){
                for(var child:warning.children())if(child instanceof net.minecraft.client.gui.components.Button btn&&btn.active&&btn.getMessage().getString().contains("创建备份")){
                    btn.onPress();return;
                }
            }
            int t=frame;
            if(end||++wait>2700){
                report("stop at "+frame);mc.stop();return;
            }
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(type.startsWith("com.github.tartaricacid.touhoulittlemaid."))ui=true;
            if(t==last)return;
            if(t>=110 && t<132 && ui && !taskPage && mc.screen!=null){
                taskPage=mc.screen.mouseClicked(mc.screen.width*.5-88,mc.screen.height*.5+48,0);
                report("clicked task panel="+taskPage);
            }
            if(t>=143&&t<152&&taskPage&&mc.screen!=null&&!selected){
                selected=mc.screen.mouseClicked(mc.screen.width*.5-177,mc.screen.height*.5-77,0);
                report("task switch clicked="+selected);
            }
            if(t>=-325 && t<0)mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            if(t>=0 && t<75)mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            if(t>=46 && t<75)mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            if(t>=75)mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            if(t>200 && t<306 && (t%6==0)){
                var mob=mc.level.getEntity(heroId);
                var ep=EpicFightCapabilities.getEntityPatch(mob,EpicNpcPatches.Patch.class);
                if(ep!=null){
                    var a=ep.getArmature();
                    var pose=ep.getAnimator().getPose(1f);
                    var tr=a.getPoseAsTransformMatrix(pose,false);
                    var text=new StringBuilder("rig "+t+" "+ep.getAnimator().getPlayerFor(null).getRealAnimation()+" ");
                    for(var j:List.of(a.chest,a.armR,a.toolR,a.toolL,a.thighR,a.legR)){
                        var m=tr[j.getId()];
                        text.append(String.format(Locale.ROOT,"%s(%+.2f,%+.2f,%+.2f) ",j.getName(),m.m30,m.m31,m.m32));
                        if(j==a.toolR)text.append(String.format(Locale.ROOT,"axis(%+.2f,%+.2f,%+.2f) ",-m.m20,-m.m21,-m.m22));
                    }
                    report(text.toString());
                }
            }
            for(int k:new int[]{-288,-251,-246,-212,-160,-130,-115,-109,-103,-56,-39,-35,-31,15,28,40,52,60,67,84,100,140,155,189,212,229,241,256,278,300,325,352,382,440,446,450,509})
                if(last<k&&t>=k)shot(mc,""+k);
            last=t;
        }catch(Throwable e){report("FAIL client "+e);e.printStackTrace();mc.stop();}
    }
}
