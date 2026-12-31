package com.guoman.dimension.volumes.qixia.wuyi;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.epic.PlayerAscents;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.*;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.wuyi.Letters.*;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class UnionWuyiTests {
    static ServerPlayer person(GameTestHelper h){
        ServerPlayer p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"WuyiTest"));
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1,12,1))));
        p.experienceLevel=100;
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.WUYI.get()));
        return p;
    }
    static String req(ServerPlayer p,int op,Art a,int slot){
        return Letters.perform(p,new Intent(op,Art.ALL.indexOf(a),slot));
    }
    static void ready(GameTestHelper h,ServerPlayer p,String... ids){
        if(!Manual.worn(p))Manual.equip(p,true,false);
        h.assertTrue(Manual.worn(p),"token");
        int i=0;
        for(String id:ids){
            var a=Art.get(id);
            h.assertTrue(a!=null,"missing "+id);
            Manual.learn(p,a.teacher(),a);
            Manual.bind(p,a,i++);
            h.assertTrue(Manual.active(p,id),"slot "+id);
        }
    }
    @GameTest(template="native_arena",batch="wuyi")
    public static void wuyi_teachers_and_forms(GameTestHelper h){
        var p=person(h);var l=h.getLevel();var names=new HashSet<String>();int count=0,passive=0;
        List<Mob> teachers=new ArrayList<>();
        for(var hero:QixiaIdentity.values())teachers.add(QixiaHeroEntities.type(hero).create(l));
        teachers.add(HeartTigerEntities.type().create(l));
        for(var id:List.of(QixiaFoeVariant.HEI_XIAOHU,QixiaFoeVariant.ZHU_WUJIE,QixiaFoeVariant.NIU_XUANFENG))
            teachers.add(QixiaFoeEntities.type(id).create(l));
        teachers.add(QixiaCastEntities.type(QixiaCastRole.MA_SANNIANG).create(l));
        for(Mob teacher:teachers){
            var name=Mentors.name(teacher);
            h.assertTrue(names.add(name)&&Art.TEACHERS.contains(name),"teacher "+name);
            teacher.setPos(p.position().add(0,0,2.45));teacher.setNoAi(true);
            l.addFreshEntity(teacher);
            if(teacher instanceof QixiaFoeEntity||teacher instanceof HeartTigerEntity){
                h.assertTrue(Mentors.approaching(teacher,p),"cannot visit "+name);
                teacher.setTarget(p);h.assertTrue(teacher.getTarget()==null,"attacked token "+name);
                teacher.getPersistentData().putLong("guoman:cp_hate_until",l.getGameTime()+300);
                h.assertTrue(!Mentors.approaching(teacher,p),"revenge cleared "+name);
                h.assertTrue(!Mentors.available(p,teacher),"cannot study in revenge "+name);
                teacher.getPersistentData().remove("guoman:cp_hate_until");
            }
            Mentors.met(p,teacher);
            h.assertTrue(Mentors.near(p)==teacher,"cannot approach "+name);
            p.experienceLevel=150;
            int start=count;
            for(var a:Art.ALL)if(a.teacher().equals(name)){
                String row=String.join("\t",a.id(),a.name(),a.teacher(),a.description().replaceAll("[\\t\\r\\n]"," "),
                    Integer.toString(a.rank()),Integer.toString(a.qi()),Integer.toString(a.recovery()),Float.toString(a.power()),
                    a.weapon(),a.passive()?"心法":a.charge()?"蓄力":"即发",Integer.toString(a.tuition()),
                    a.classic()==null?a.id():CombatStroke.id(a.classic().identity(),a.id()));
                System.out.println("[ArtsTable] "+java.util.Base64.getEncoder().encodeToString(row.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                count++;
                int xp=p.experienceLevel;
                var outcome=req(p,TEACH,a,-1);
                h.assertTrue(Manual.knows(p,a.id()),"no lesson "+a.id()+" "+outcome);
                req(p,TEACH,a,-1);
                h.assertTrue(p.experienceLevel==xp-a.tuition(),"tuition "+a.id());
                h.assertTrue(!a.id().startsWith("combo."),"ritual as solo");
                if(a.passive()){passive++;continue;}
                String id=a.classic()==null?a.id():CombatStroke.id(a.classic().identity(),a.id());
                h.assertTrue(PlayerAscents.hasAnimation(id),"no animation "+id);
                int lead=PlayerAscents.timing(id,QixiaMotion.of(0)).contactTick();
                h.assertTrue(lead>=6&&lead<=160&&a.recovery()>0&&Float.isFinite(a.power()),"invalid "+id);
            }
            h.assertTrue(count>start,"empty teacher "+name);
            teacher.discard();
        }
        h.assertTrue(count==135&&passive==16&&names.size()==12,"catalog "+count+" passives "+passive);
        System.out.println("[WuyiQA] 12 mentors, 119 lead-ins, 16 passives, no duplicate charges");
        h.succeed();
    }
    @GameTest(template="native_arena",batch="wuyi")
    public static void wuyi_validate_visit(GameTestHelper h){
        var p=person(h);var l=h.getLevel();
        var teacher=QixiaHeroEntities.type(QixiaIdentity.LANTU).create(l);
        var ice=Art.get("lantu_core");var wrong=Art.get("hongmao_core");
        teacher.setNoAi(true);teacher.setPos(p.position().add(0,0,3));
        l.addFreshEntity(teacher);
        req(p,TEACH,ice,-1);h.assertTrue(!Manual.knows(p,ice.id()),"uninvited");
        Mentors.met(p,teacher);
        req(p,TEACH,wrong,-1);h.assertTrue(!Manual.knows(p,wrong.id()),"wrong teacher");
        var at=p.blockPosition().offset(0,1,1);l.setBlockAndUpdate(at,Blocks.STONE.defaultBlockState());
        req(p,TEACH,ice,-1);h.assertTrue(!Manual.knows(p,ice.id()),"through wall");
        l.setBlockAndUpdate(at,Blocks.AIR.defaultBlockState());
        teacher.setPos(p.position().add(0,0,9));
        req(p,TEACH,ice,-1);h.assertTrue(!Manual.knows(p,ice.id()),"out of range");
        teacher.setPos(p.position().add(0,0,3));p.experienceLevel=0;
        req(p,TEACH,Art.get("heart.hanxin"),-1);h.assertTrue(!Manual.knows(p,"heart.hanxin"),"free passive");
        teacher.setTarget(p);
        req(p,TEACH,ice,-1);h.assertTrue(!Manual.knows(p,ice.id()),"during fight");
        teacher.setTarget(null);teacher.discard();
        req(p,TEACH,ice,-1);h.assertTrue(!Manual.knows(p,ice.id()),"stale teacher");
        h.succeed();
    }
    @GameTest(template="native_arena",batch="wuyi")
    public static void wuyi_equip_and_limits(GameTestHelper h){
        var p=person(h);
        var token=p.getMainHandItem();
        token.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("令甲"));
        var inv=p.getInventory();
        Manual.equip(p,true,false);Manual.equip(p,true,false);
        h.assertTrue(p.getMainHandItem().isEmpty()&&Manual.worn(p),"dup equip");
        for(int i=0;i<36;i++)inv.setItem(i,new ItemStack(Items.DIRT));
        Manual.equip(p,false,false);h.assertTrue(Manual.worn(p),"loss on full inventory");
        var menu=p.inventoryMenu;
        menu.setCarried(new ItemStack(Items.GOLD_INGOT));
        Manual.equip(p,false,true);h.assertTrue(Manual.worn(p)&&menu.getCarried().is(Items.GOLD_INGOT),"cursor lost");
        menu.setCarried(ItemStack.EMPTY);Manual.equip(p,false,true);
        h.assertTrue(!Manual.worn(p)&&ItemStack.isSameItemSameComponents(token,menu.getCarried()),"nbt loss");
        Manual.equip(p,true,true);h.assertTrue(menu.getCarried().isEmpty()&&Manual.worn(p),"cursor dup");
        inv.clearContent();
        var a=Art.get("hongmao_core");
        req(p,BIND,a,0);h.assertTrue(Manual.get(p,0)==null,"unlearned inserted");
        for(int i=0;i<8;i++){
            Art move=Art.at(i);Manual.learn(p,move.teacher(),move);req(p,BIND,move,i);
        }
        h.assertTrue(Manual.get(p,7)==null&&!Manual.active(p,Art.at(7).id()),"8th slot");
        Letters.perform(p,new Intent(BIND,7777,0));req(p,BIND,a,-1);req(p,BIND,a,300);
        h.assertTrue(Manual.get(p,0)==a,"invalid packet changed slot");
        req(p,PICK,a,0);req(p,BIND,a,4);
        h.assertTrue(Manual.current(p)==a&&Manual.get(p,4)==a&&Manual.get(p,0)==Art.at(4),"swap");
        var other=person(h);h.assertTrue(!Manual.knows(other,a.id())&&!Manual.worn(other),"cross player");
        other.getInventory().clearContent();
        NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(other,p,true));
        h.assertTrue(Manual.worn(other)&&Manual.current(other)==a&&Manual.knows(other,Art.at(7).id()),"clone stale");
        Manual.equip(other,false,false);
        h.assertTrue(!Manual.active(other,a.id())&&Manual.current(other)==a,"unequip");
        h.assertTrue(Manual.active(p,a.id()),"mutated source");
        h.succeed();
    }
    static float damage(LivingEntity target,net.minecraft.world.damagesource.DamageSource source,float amount){
        var e=new LivingDamageEvent.Pre(target,new DamageContainer(source,amount));
        Heart.damage(e);return e.getNewDamage();
    }
    @GameTest(template="native_arena",batch="wuyi")
    public static void wuyi_heart_defence(GameTestHelper h){
        var p=person(h);
        var mob=EntityType.ZOMBIE.create(h.getLevel());mob.setPos(p.position().add(0,0,1.5));
        var source=mob.damageSources().mobAttack(mob);
        ready(h,p,"heart.hanxin","heart.gangjin","heart.xuanming","heart.chan","heart.songtao","heart.tanyun","heart.huichun");
        h.assertTrue(QixiaQi.max(p)==120,"capacity");QixiaQi.fill(p);
        h.assertTrue(Math.abs(damage(p,source,12)-4.2f)<.001f,"guard cap");
        h.assertTrue(QixiaQi.get(p)==112&&mob.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"counter");
        h.assertTrue(damage(p,source,12)==12,"passive did not cool");
        h.assertTrue(damage(p,p.damageSources().fall(),8)==2,"fall");
        p.setHealth(4);Heart.sustain(new PlayerTickEvent.Post(p));
        h.assertTrue(p.getHealth()==8,"auto heal");
        Heart.sustain(new PlayerTickEvent.Post(p));h.assertTrue(p.getHealth()==8,"repeat heal");
        Manual.bind(p,null,4);h.assertTrue(QixiaQi.get(p)==100&&QixiaQi.max(p)==100,"overcap");
        mob.discard();h.succeed();
    }
    @GameTest(template="native_arena",batch="wuyi")
    public static void wuyi_heart_strike(GameTestHelper h){
        var p=person(h);var mob=EntityType.PIG.create(h.getLevel());mob.setPos(p.position().add(0,0,1));
        ready(h,p,"heart.danxin","heart.zuoshou","qingguang.shuangshoujian","mojiao.heixinshazhang",
                "heart.sheqi","heart.pochen","heart.qinggu");
        var source=p.damageSources().playerAttack(p);
        QixiaQi.set(p,10);Heart.issued(p,"changhong.hongmao_core");Heart.issued(p,"changhong.hongmao_core");
        h.assertTrue(QixiaQi.get(p)==14,"recovery cooldown");
        h.assertTrue(damage(mob,source,10)==12,"bare hand");
        h.assertTrue(QixiaQi.get(p)==20&&mob.hasEffect(MobEffects.POISON),"drain/venom");
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND_SWORD));
        h.assertTrue(damage(mob,source,10)==11,"single");
        p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.IRON_SWORD));
        h.assertTrue(damage(mob,source,10)==11.5f,"dual");
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.NIU_AXE.get()));
        h.assertTrue(damage(mob,source,10)==13,"axe");
        ready(h,p,"huowu.xinfa","yuhua.duyao");
        for(int i=0;i<19;i++)Heart.issued(p,"hongmao_core");
        h.assertTrue(QixiaArtGates.huowuLayers(p)==9,"early gate");
        Heart.issued(p,"hongmao_core");h.assertTrue(QixiaArtGates.huowuLayers(p)==10,"late gate");
        p.setHealth(6);p.addEffect(new MobEffectInstance(MobEffects.POISON,60,0));
        Heart.sustain(new PlayerTickEvent.Post(p));
        h.assertTrue(!p.hasEffect(MobEffects.POISON)&&p.getHealth()==8,"antidote");
        mob.discard();h.succeed();
    }

    @GameTest(template="native_arena",batch="wuyi")
    public static void wuyi_routes(GameTestHelper h){
        var p=person(h);
        int moves=0,tumbles=0,relays=0;
        var shapes=EnumSet.noneOf(BladePath.Approach.class);
        for(Art a:Art.ALL){
            if(a.passive())continue;
            var id=a.classic()!=null?CombatStroke.id(a.classic().identity(),a.id()):a.id();
            var path=BladePath.of(id);
            h.assertTrue(path!=null,"missing footwork "+id);
            shapes.add(path.style());
            if(!path.moving())continue;
            if(path.relay())relays++;
            if(path.overturn())tumbles++;
            moves++;
            var origin=p.position();
            var signal=new com.guoman.dimension.volumes.qixia.fx.RiseSignal(p.level().dimension().location(),1,p.getId(),id,origin,
                new Vec3(0,0,-1),(float)path.peak(),24,List.of(
                  new com.guoman.dimension.volumes.qixia.fx.RiseSignal.Mark(-1,origin.add(0,0,-5)),
                  new com.guoman.dimension.volumes.qixia.fx.RiseSignal.Mark(-1,origin.add(2,0,-6))));
            var last=origin;
            for(int i=0;i<=24+path.tail()+3;i++){
                var point=path.point(signal,p,i);
                h.assertTrue(Double.isFinite(point.distanceTo(origin))&&point.distanceTo(origin)<14,"bounds "+id);
                h.assertTrue(i!=0||point.distanceTo(origin)<.01,"start "+id);
                h.assertTrue(point.distanceTo(last)<2.5,"jump cut "+id+" "+i);
                last=point;
            }
        }
        h.assertTrue(moves==111&&relays==10&&tumbles>40,"footwork counts");
        System.out.println("[WuyiQA] movement="+moves+" shapes="+shapes.size()+" tumbles="+tumbles+" relay="+relays);
        h.succeed();
    }
    @GameTest(template="native_arena",batch="wuyi")
    public static void wuyi_candidates(GameTestHelper h){
        var p=person(h);var l=h.getLevel();p.setYRot(180);p.setXRot(6);var look=new Vec3(0,0,-1);
        Vec3 home=p.position();
        var path=BladePath.of("changhong.yizhaosanshi");
        var batch=new ArrayList<Mob>();
        for(Vec3 offset:List.of(new Vec3(.18,0,-4.55),new Vec3(2.74,0,-5.85),new Vec3(-2.12,0,-7.45),
                new Vec3(0,0,2.2),new Vec3(-.27,0,-1.74))){
            Mob foe=EntityType.HUSK.create(l);foe.setNoAi(true);foe.setPos(home.add(offset));l.addFreshEntity(foe);
            batch.add(foe);
        }
        batch.getLast().setInvulnerable(true);
        var marks=Footwork.select(p,path,10,look);
        h.assertTrue(marks.size()==3,"incomplete follow-through "+marks);
        for(int i=0;i<3;i++)h.assertTrue(marks.get(i).id()==batch.get(i).getId(),"order "+i);
        var at=p.blockPosition().north(1);
        for(int dx=-1;dx<=1;dx++)for(int dy=0;dy<4;dy++)l.setBlockAndUpdate(at.offset(dx,dy,0),Blocks.STONE.defaultBlockState());
        h.assertTrue(!Footwork.safe(p,look.scale(1.26)),"crossed solid block");
        h.assertTrue(Footwork.select(p,path,10,look).getFirst().id()<0,"target behind wall");
        for(int dx=-1;dx<=1;dx++)for(int dy=0;dy<4;dy++)l.setBlockAndUpdate(at.offset(dx,dy,0),Blocks.AIR.defaultBlockState());
        for(Mob foe:batch)foe.discard();
        h.succeed();
    }
}
