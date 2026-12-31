package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.journey.LettersRoad.*;

/** Server owns all progress, targets, rewards and note validation. No client-supplied positions or entities. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class RoadMail {
    private RoadMail(){}
    public static final int OPEN=0,ACCEPT=1,DEPART=2,STUDY=3,SUPPLY=4,QUIT=5,PLAY=6,LISTEN=7,PIN=8,RETRACE=9,ATLAS=10,SCHOOL=11,REDEEM=12,IN_BATTLE=13,HOMECOMING=14;
    public static final int IDLE=0,WAVE=1,MARK=2,MUSIC=3,REWARD=4;
    public record Intent(int op,int value,int rev) implements CustomPacketPayload {
        public static final Type<Intent> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","trip_intent"));
        public Type<Intent> type(){return TYPE;}
        public static final StreamCodec<RegistryFriendlyByteBuf,Intent> CODEC=StreamCodec.of(
            (b,v)->{b.writeByte(v.op);b.writeByte(v.value);b.writeVarInt(v.rev);},
            b->new Intent(b.readUnsignedByte(),b.readByte(),b.readVarInt()));
    }
    public record Page(int rev,int id,int leg,int phase,int chapter,int round,int seals,int first,
                       boolean enrolled,boolean pinned,boolean near,BlockPos pos,String name,String place,String objective,
                       String hint,String button,String notes,int beat,int time,int reply,String message,String approach,int keepsakes,int known,int aids,boolean returned,String letterHome) implements CustomPacketPayload{
        public static final Type<Page> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","trip_page"));
        public Type<Page> type(){return TYPE;}
        public boolean guided(){return id>=0||pinned;}
        public boolean hasLetter(){return id>=0&&id<MAIN;}
        public static final StreamCodec<RegistryFriendlyByteBuf,Page> CODEC=StreamCodec.of(
            (b,v)->{
                b.writeVarInt(v.rev);b.writeByte(v.id);b.writeByte(v.leg);b.writeByte(v.phase);b.writeByte(v.chapter);
                b.writeVarInt(v.round);b.writeByte(v.seals);b.writeByte(v.first);b.writeBoolean(v.enrolled);
                b.writeBoolean(v.pinned);b.writeBoolean(v.near);b.writeBlockPos(v.pos);
                b.writeUtf(v.name);b.writeUtf(v.place);b.writeUtf(v.objective);b.writeUtf(v.hint);
                b.writeUtf(v.button);b.writeUtf(v.notes);b.writeByte(v.beat);b.writeVarInt(v.time);b.writeByte(v.reply);b.writeUtf(v.message);b.writeUtf(v.approach);
                b.writeVarInt(v.keepsakes);b.writeByte(v.known);b.writeShort(v.aids);b.writeBoolean(v.returned);b.writeUtf(v.letterHome);
            },b->new Page(b.readVarInt(),b.readByte(),b.readByte(),b.readByte(),b.readByte(),b.readVarInt(),
                b.readUnsignedByte(),b.readUnsignedByte(),b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readBlockPos(),
                b.readUtf(64),b.readUtf(64),b.readUtf(160),b.readUtf(256),b.readUtf(48),b.readUtf(16),
                b.readByte(),b.readVarInt(),b.readByte(),b.readUtf(256),b.readUtf(256),b.readVarInt(),b.readUnsignedByte(),b.readUnsignedShort(),b.readBoolean(),b.readUtf(150)));
    }
    public static Page read(ServerPlayer p,int reply,String message){
        var d=Journey.data(p);int id=Journey.active(p),leg=Journey.leg(p),ch=QixiaPlayerData.chapterIndex(p);
        String name,place,objective,hint,button="",notes="";
        BlockPos pos;int phase=IDLE,beat=0,time=0;
        if(id>=0&&id<MAIN){
            var l=BOOK.get(id);name=l.title();place=l.place();pos=l.point();hint=l.story();
            var part=Journey.part(p);
            if(part==null){
                phase=REWARD;objective="带回信印，选一份谢礼";
                hint="回到"+place+"的地标附近交信。修习或补给只能选一种。";
            }else{
                objective=part.name();
                if(d.contains("mark")){
                    phase=MARK;pos=BlockPos.of(d.getLong("mark"));
                    if(part.kind()==Task.PICK){
                        objective+=" · 蹲下 "+d.getInt("held")+"/10";
                        hint="到光圈里按住潜行半秒，完成后会标出下一处。";
                    }else if(part.kind()==Task.TRACE){
                        time=(d.getInt("trace")+19)/20;
                        hint="沿青光依次穿行，限时十五秒。错过密信可以重试。";
                    }else hint="护住酒坛，走进下一处金色光圈。";
                }else if(d.contains("tune")){
                    phase=MUSIC;pos=BlockPos.of(d.getLong("base"));int left=d.getInt("listen");
                    var tune=d.getString("tune");
                    beat=d.getInt("answer");
                    int n=left>0?Math.max(0,tune.length()-left/9):0;
                    notes=tune.substring(0,Math.max(n,d.getInt("wrong")>=2?tune.length():beat));
                    notes+="·".repeat(tune.length()-notes.length());
                    time=left;hint="听过曲子后依次点下五音。手持琴时也可用演奏键。";
                }else button=part.kind()==Task.FIGHT?"迎战":part.kind()==Task.TUNE?"听曲":"循迹";
            }
        }else{
            var guide=main(p);name=guide.title();place=guide.place();pos=guide.stand();hint=guide.clue();
            objective=guide.challenge()==null?(guide.left()==0?"查看江湖志":"前往"+place):guide.challenge().name()+" · 余 "+guide.left();
            if(guide.left()>0){
                if(guide.challenge()!=null)button="迎战";
                else if(ch==7)button="唤战";
                else if(!guide.missingKind().isEmpty())button="寻回信物";
            }
        }
        boolean at=Journey.near(p,pos,Journey.ARRIVE);
        if(RoadBattle.active(p)){
            phase=WAVE;button="";var live=RoadBattle.nearest(p);if(live!=null)pos=live;
            objective="击退敌手 · 余 "+RoadBattle.remaining(p);
            if(id==FINALE){
                int helper=ValleyAid.choice(d.getInt(ValleyAid.KEY),leg);
                if(helper>0)objective=BOOK.get(helper-1).from()+"助阵 · 余 "+RoadBattle.remaining(p);
            }
            hint="亲手打出最后一击。离开战场五十八格会收阵，未完成的部分可以补战。";
        }
        return new Page(Journey.revision(p),id,leg,phase,ch,d.getInt("round"),d.getInt("seals"),d.getInt("first"),
                QixiaPlayerData.hasIdentity(p),d.getBoolean("pin"),at,pos,name,place,objective,hint,button,notes,beat,time,reply,message,Trailhead.approach(p),Keepsakes.collected(p),Keepsakes.known(p),
                d.getInt(ValleyAid.KEY),d.getBoolean("returned"),Journey.homeGuide(p));
    }
    static void home(ServerPlayer p){
        var v=read(p,HOMECOMING,"");
        last.put(p,v);
        PacketDistributor.sendToPlayer(p,v);
    }
    private static final Map<ServerPlayer,Page> last=new WeakHashMap<>();
    private record Rate(int tick,int count){}
    private static final Map<ServerPlayer,Rate> sent=new WeakHashMap<>();
    static void forget(ServerPlayer p){last.remove(p);sent.remove(p);}
    static void push(ServerPlayer p){
        int id=Journey.active(p);
        var previous=last.get(p);
        if(id<0&&!Journey.data(p).getBoolean("pin")&&(previous==null||!previous.guided()))return;
        var v=read(p,-1,"");
        if(!v.equals(last.put(p,v))&&p.connection!=null)PacketDistributor.sendToPlayer(p,v);
    }
    static void handle(ServerPlayer p,Intent a){
        if(p.isRemoved()||p instanceof FakePlayer||a.op()>REDEEM)return;
        // Lag can coalesce an open and the following click. Each choice still has to match
        // the current revision. Bound request work without dropping that second click.
        var prior=sent.get(p);
        int count=prior==null||prior.tick!=p.tickCount?1:prior.count+1;
        if(count>3)return;
        sent.put(p,new Rate(p.tickCount,count));
        boolean summon=a.op()==DEPART&&Journey.active(p)<0&&QixiaPlayerData.chapterIndex(p)==7;
        int before=Journey.revision(p);
        String msg=switch(a.op()){
            case OPEN->"";
            case ATLAS,SCHOOL->Trailhead.open(p,a.op());
            default->Journey.act(p,a);
        };
        var v=read(p,summon&&Journey.revision(p)!=before?IN_BATTLE:a.op(),msg);
        last.put(p,v);
        PacketDistributor.sendToPlayer(p,v);
    }
    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent e){
        var r=e.registrar("1");
        r.playToServer(Intent.TYPE,Intent.CODEC,(v,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)handle(p,v);}));
        r.playToClient(Page.TYPE,Page.CODEC,(v,c)->c.enqueueWork(()->{
            if(net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
                com.guoman.dimension.client.journey.Doves.receive(v);
        }));
    }
}
