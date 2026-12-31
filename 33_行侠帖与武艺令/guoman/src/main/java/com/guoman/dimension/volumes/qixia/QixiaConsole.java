package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import java.util.*;

/** Every world-changing button is a bounded selection, addressed only to the sender. */
public final class QixiaConsole {
    private QixiaConsole(){}
    public enum Action { STATUS, REHEARSE, DISMISS, RECOVER, RESET, SWORD, PROP, ATLAS, GUIDE, OUTFIT }
    public enum Prop {
        DUMMY, INCITE, ELDER, BAMBOO, STAFF, METEOR, QIN, FAN, PARASOL, JADE, MIRROR, SNAKE;
        public Item item(){
            return switch(this){
                case DUMMY->QixiaItems.TRAINING_DUMMY.get();case INCITE->QixiaItems.INCITE_TOKEN.get();
                case ELDER->QixiaItems.ELDER_SWORD.get();case BAMBOO->QixiaItems.BAMBOO.get();
                case STAFF->QixiaWeaponGrades.staff(QixiaWeaponGrades.Grade.TRUE).get();
                case METEOR->QixiaItems.METEOR.get();case QIN->QixiaItems.QIN.get();case FAN->QixiaItems.FAN.get();
                case PARASOL->QixiaItems.PARASOL.get();case JADE->QixiaItems.JADE.get();
                case MIRROR->QixiaItems.MIRROR.get();case SNAKE->QixiaItems.SHEXING_SWORD.get();
            };
        }
    }
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    // Original school swords and crafted TRUE variants have different registries and attributes.
    public static final int ORIGINAL=QixiaWeaponGrades.Grade.values().length;
    public static final int GRADES=ORIGINAL+1;
    public static String material(int slot){
        return slot==ORIGINAL?"本命":QixiaWeaponGrades.Grade.values()[slot].cn();
    }
    public static Item blade(QixiaIdentity who,int slot){
        return slot==ORIGINAL?QixiaItems.sword(who).get():
            QixiaWeaponGrades.swordOf(who,QixiaWeaponGrades.Grade.values()[slot]).get();
    }
    public static boolean holds(Player p){
        return p!=null&&p.isCreative()&&!p.isSpectator()&&p.isAlive()&&!p.isRemoved()&&
            (p.getMainHandItem().is(QixiaItems.CONSOLE.get())||p.getOffhandItem().is(QixiaItems.CONSOLE.get()));
    }
    public record Request(int operation,int selection) implements CustomPacketPayload {
        public Request(Action op,int arg){this(op.ordinal(),arg);}
        public static final Type<Request> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","console_control"));
        public Type<Request> type(){return TYPE;}
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=new StreamCodec<>(){
            public void encode(RegistryFriendlyByteBuf b,Request r){b.writeVarInt(r.operation);b.writeVarInt(r.selection);}
            public Request decode(RegistryFriendlyByteBuf b){return new Request(b.readVarInt(),b.readVarInt());}
        };
    }
    public record Snapshot(boolean open,int qi,int capacity,int stamina,int rank,int seals,int cd,
                           String place,String message) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","console_status"));
        public Type<Snapshot> type(){return TYPE;}
        public static final StreamCodec<RegistryFriendlyByteBuf,Snapshot> CODEC=new StreamCodec<>(){
            public void encode(RegistryFriendlyByteBuf b,Snapshot r){
                b.writeBoolean(r.open);b.writeVarInt(r.qi);b.writeVarInt(r.capacity);b.writeVarInt(r.stamina);
                b.writeVarInt(r.rank);b.writeVarInt(r.seals);b.writeVarInt(r.cd);
                b.writeUtf(r.place,32);b.writeUtf(r.message,112);
            }
            public Snapshot decode(RegistryFriendlyByteBuf b){
                return new Snapshot(b.readBoolean(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),
                    b.readVarInt(),b.readVarInt(),b.readUtf(32),b.readUtf(112));
            }
        };
    }
    public static void open(ServerPlayer p){
        if(holds(p)&&p.containerMenu==p.inventoryMenu)report(p,true,"选择一项，按回车执行");
    }
    private static void report(ServerPlayer p,boolean open,String text){
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        int stamina=patch==null||patch.getMaxStamina()<=0?0:Math.round(100*patch.getStamina()/patch.getMaxStamina());
        String key=QixiaUltimatePerformance.locationFor(p);
        var msg=new Snapshot(open,QixiaQi.get(p),QixiaQi.max(p),stamina,QixiaReputation.level(p),
            QixiaPlayerData.xinyinCount(p),QixiaUltimate.remainingSeconds(p),
            QixiaUltimatePerformance.locations().getOrDefault(key,"自由场地"),text);
        PacketDistributor.sendToPlayer(p,msg);
    }
    private static String give(ServerPlayer p,Item item){
        ItemStack stack=new ItemStack(item);
        if(p.getInventory().getFreeSlot()<0)return "背包已满，请腾出一格";
        String name=stack.getHoverName().getString();
        // Each reward is a single stack and has no slot replacement or world-drop path.
        if(!p.getInventory().add(stack))return "背包已满";
        p.inventoryMenu.broadcastChanges();
        return "已领取 · "+name;
    }
    public static boolean handle(ServerPlayer p,Request req){
        if(!holds(p)||p.containerMenu!=p.inventoryMenu||req.operation<0||req.operation>=Action.values().length)return false;
        Action action=Action.values()[req.operation];int i=req.selection;
        if(!switch(action){
            case REHEARSE->i>=2&&i<=7;case PROP->i>=0&&i<Prop.values().length;
            case SWORD->i>=0&&i<GRADES*QixiaIdentity.values().length;
            case OUTFIT->i>=0&&i<QixiaIdentity.values().length;
            default->i==0;
        })return false;
        long tick=p.serverLevel().getGameTime();
        Long prev=LAST.get(p);
        if(prev!=null&&tick>=prev&&tick-prev<3&&action!=Action.DISMISS)return false;
        LAST.put(p,tick);
        String msg;
        switch(action){
            case STATUS->msg="状态已更新";
            case REHEARSE->{
                if(QixiaUltimatePerformance.start(p,i,QixiaUltimatePerformance.locationFor(p),true))return true;
                p.displayClientMessage(Component.literal("实战合璧中，请等到收势再演示"),true);
                return false;
            }
            case DISMISS->{
                boolean stopped=QixiaUltimatePerformance.previewing(p);
                QixiaUltimatePerformance.stopForCommand(p);
                msg=stopped?"已收起演示剑阵":"演示已停止";
            }
            case RECOVER->{
                QixiaQi.set(p,QixiaQi.max(p));QixiaQi.syncBar(p);
                var patch=EpicFightCapabilities.getServerPlayerPatch(p);
                if(patch!=null)patch.setStamina(patch.getMaxStamina());
                msg="已调息 · 补满真气与耐力";
            }
            case RESET->{
                if(CombatStroke.winding(p)||QixiaUltimatePerformance.active(p)){
                    report(p,false,"请先收势再重置");return false;
                }
                for(var art:QixiaArts.Art.values())QixiaArts.clearCooldown(p,art);
                var data=p.getPersistentData();
                for(var tech:QixiaTechnique.Tech.values())data.remove("qixia:techcd:"+tech.id());
                for(var def:QixiaArtBook.all())data.remove("qixia:artcd:"+def.id());
                data.remove(QixiaUltimate.COOLDOWN_KEY);
                msg="已重置本人的招式与合璧冷却";
            }
            case PROP->msg=give(p,Prop.values()[i].item());
            case SWORD->{
                var owner=QixiaIdentity.values()[i/GRADES];
                msg=give(p,blade(owner,i%GRADES));
            }
            case OUTFIT->msg=give(p,QixiaItems.raiment(QixiaIdentity.values()[i]).get());
            case ATLAS->{QixiaAtlasMenu.open(p);return true;}
            case GUIDE->{QixiaBestiaryMenu.open(p);return true;}
            default->{return false;}
        }
        report(p,false,msg);
        return true;
    }
}
