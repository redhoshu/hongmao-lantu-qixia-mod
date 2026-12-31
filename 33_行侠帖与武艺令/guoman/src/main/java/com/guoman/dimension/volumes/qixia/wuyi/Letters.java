package com.guoman.dimension.volumes.qixia.wuyi;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtGates;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class Letters {
    private Letters(){}
    public static final int OPEN=0,TEACH=1,WEAR=2,REMOVE=3,BIND=4,CLEAR=5,PICK=6,LESSON=7,CURSOR_IN=8,CURSOR_OUT=9;
    private static final String DIRTY="guoman:wuyi_dirty";
    public record Intent(int op,int art,int slot) implements CustomPacketPayload {
        static final Type<Intent> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","wuyi_action"));
        public Type<Intent> type(){return TYPE;}
        static final StreamCodec<RegistryFriendlyByteBuf,Intent> CODEC=StreamCodec.of(
            (b,k)->{b.writeByte(k.op);b.writeVarInt(k.art);b.writeByte(k.slot);},
            b->new Intent(b.readByte(),b.readVarInt(),b.readByte()));
    }
    public record Page(boolean open,boolean worn,boolean present,String teacher,String message,
                       int chosen,int levels,int qi,int cap,int layers,int identity,int renown,long now,
                       BitSet learned,int[] slots,int[] cds,byte[] skill) implements CustomPacketPayload{
        static final Type<Page> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","wuyi_page"));
        public Type<Page> type(){return TYPE;}
        public boolean knows(Art a){return a!=null && learned.get(Art.ALL.indexOf(a));}
        public Art get(int i){return Manual.slot(i)?Art.at(slots[i]):null;}
        public int training(Art a){return skill.length==0?0:skill[Art.ALL.indexOf(a)]&255;}
        public boolean nativeHand(Art a){return a.classic()==null||a.classic().identity().ordinal()==identity;}
        public int cost(Art a){return Math.round(a.qi()*(nativeHand(a)?1:1.2F));}
        public float power(Art a){
            return a.power()*QixiaProficiency.damageFactor(training(a))*(nativeHand(a)?1:.6f)*
                    (a.classic()==null?1:1+renown*.02f);
        }
        static final StreamCodec<RegistryFriendlyByteBuf,Page> CODEC=new StreamCodec<>(){
            public void encode(RegistryFriendlyByteBuf b,Page v){
                b.writeBoolean(v.open);b.writeBoolean(v.worn);b.writeBoolean(v.present);
                b.writeUtf(v.teacher);b.writeUtf(v.message);b.writeByte(v.chosen);
                b.writeVarInt(v.levels);b.writeVarInt(v.qi);b.writeVarInt(v.cap);b.writeByte(v.layers);
                b.writeByte(v.identity);b.writeVarInt(v.renown);b.writeLong(v.now);
                b.writeByteArray(v.learned.toByteArray());
                for(int i=0;i<Manual.SIZE;i++){b.writeVarInt(v.slots[i]+1);b.writeVarInt(v.cds[i]);}
                b.writeByteArray(v.skill);
            }
            public Page decode(RegistryFriendlyByteBuf b){
                boolean open=b.readBoolean(),worn=b.readBoolean(),present=b.readBoolean();
                String teacher=b.readUtf(64),message=b.readUtf(256);
                int pick=b.readByte(),xp=b.readVarInt(),qi=b.readVarInt(),cap=b.readVarInt(),layers=b.readByte();
                int identity=b.readByte(),rep=b.readVarInt();long tick=b.readLong();
                BitSet known=BitSet.valueOf(b.readByteArray(64));
                int[] slots=new int[Manual.SIZE],cd=new int[Manual.SIZE];
                for(int i=0;i<Manual.SIZE;i++){slots[i]=b.readVarInt()-1;cd[i]=b.readVarInt();}
                byte[] skill=b.readByteArray(512);
                if(skill.length!=0&&skill.length!=Art.ALL.size())throw new IllegalArgumentException("武艺令招式表版本不符");
                return new Page(open,worn,present,teacher,message,pick,xp,qi,cap,layers,identity,rep,tick,known,slots,cd,skill);
            }
        };
    }
    static Page page(ServerPlayer p,boolean open,Mob teacher,String message,boolean full){
        int[] slots=new int[Manual.SIZE],cd=new int[Manual.SIZE];
        BitSet known=new BitSet();
        byte[] skill=new byte[full?Art.ALL.size():0];
        for(int i=0;i<skill.length;i++){
            Art a=Art.at(i);
            if(!Manual.knows(p,a.id()))continue;
            known.set(i);
            skill[i]=(byte)QixiaProficiency.get(p,a.classic()!=null&&a.classic().tier()==QixiaTechnique.Tier.CORE?
                    a.classic().identity().id():a.id());
        }
        for(int i=0;i<Manual.SIZE;i++){
            Art a=Manual.get(p,i);
            slots[i]=a==null?-1:Art.ALL.indexOf(a);
            cd[i]=a==null?0:a.left(p);
        }
        var who=QixiaPlayerData.identity(p);
        return new Page(open,Manual.worn(p),Manual.present(p),Mentors.name(teacher),message,Manual.selected(p),
                p.experienceLevel,QixiaQi.get(p),QixiaQi.max(p),QixiaArtGates.huowuLayers(p),who==null?-1:who.ordinal(),
                QixiaReputation.level(p),p.level().getGameTime(),known,slots,cd,skill);
    }
    private static void send(ServerPlayer p,Page page){
        if(p.connection!=null&&!(p instanceof FakePlayer))PacketDistributor.sendToPlayer(p,page);
    }
    static void open(ServerPlayer p,Mob teacher){
        if(!Manual.present(p)){p.displayClientMessage(Component.literal("请先合成一枚武艺令。"),true);return;}
        if(!Manual.editable(p)){p.displayClientMessage(Component.literal("请在收招或伤愈后再打开武艺令。"),true);return;}
        send(p,page(p,true,teacher,"",true));
    }
    static String perform(ServerPlayer p,Intent req){
        Art art=Art.at(req.art);
        return switch(req.op){
            case WEAR,CURSOR_IN,REMOVE,CURSOR_OUT -> Manual.equip(p,req.op==WEAR||req.op==CURSOR_IN,req.op==CURSOR_IN||req.op==CURSOR_OUT);
            case CLEAR -> Manual.bind(p,null,req.slot);
            case BIND -> art==null?"无此武艺。":Manual.bind(p,art,req.slot);
            case PICK -> Manual.select(p,req.slot);
            case TEACH -> {
                Mob mentor=Mentors.near(p);
                yield mentor==null?Mentors.unavailable(p):Manual.learn(p,Mentors.name(mentor),art);
            }
            default -> "";
        };
    }
    private static void handle(ServerPlayer p,Intent req){
        if(req.op<OPEN||req.op>CURSOR_OUT)return;
        if(req.op==OPEN||req.op==LESSON){
            Mob m=req.op==LESSON?Mentors.near(p):null;
            if(m==null&&req.op==LESSON){p.displayClientMessage(Component.literal(Mentors.unavailable(p)),true);return;}
            open(p,m);return;
        }
        String msg=perform(p,req);
        send(p,page(p,false,Mentors.near(p),msg,true));
    }
    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent e){
        var r=e.registrar("1");
        r.playToServer(Intent.TYPE,Intent.CODEC,(v,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)handle(p,v);}));
        r.playToClient(Page.TYPE,Page.CODEC,(v,c)->c.enqueueWork(()->{
            if(net.neoforged.fml.loading.FMLEnvironment.dist.isClient())com.guoman.dimension.client.wuyi.ManualClient.receive(v);
        }));
    }
    public static void changed(ServerPlayer p){p.getPersistentData().putBoolean(DIRTY,true);}
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p instanceof FakePlayer)return;
        if(p.getPersistentData().getBoolean(DIRTY)){
            p.getPersistentData().remove(DIRTY);
            send(p,page(p,false,null,"",false));
        }else if(p.tickCount%40==0 && Manual.worn(p))send(p,page(p,false,null,"",false));
    }
    private static void init(PlayerEvent event){if(event.getEntity() instanceof ServerPlayer p)send(p,page(p,false,null,"",true));}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){init(e);}
    @SubscribeEvent public static void clone(PlayerEvent.PlayerRespawnEvent e){init(e);}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){init(e);}
}
