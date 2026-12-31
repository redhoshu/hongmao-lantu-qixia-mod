package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class QixiaJournal {
    private QixiaJournal() {}
    public record Goal(String label,int now,int need) {
        public boolean done(){return now>=need;}
    }
    public record Page(String identity,int chapter,String title,String brief,List<Goal> goals,
                       int reputation,int friends,String speaker,String speech)
            implements CustomPacketPayload {
        public static final Type<Page> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","journal_page"));
        public Type<Page> type(){return TYPE;}
        public static final StreamCodec<RegistryFriendlyByteBuf,Page> CODEC=new StreamCodec<>() {
            public void encode(RegistryFriendlyByteBuf b,Page p) {
                b.writeUtf(p.identity); b.writeVarInt(p.chapter); b.writeUtf(p.title); b.writeUtf(p.brief);
                b.writeVarInt(p.goals.size());
                for (Goal g:p.goals) { b.writeUtf(g.label); b.writeVarInt(g.now); b.writeVarInt(g.need); }
                b.writeVarInt(p.reputation); b.writeVarInt(p.friends);
                b.writeUtf(p.speaker); b.writeUtf(p.speech);
            }
            public Page decode(RegistryFriendlyByteBuf b) {
                String id=b.readUtf();
                int ch=b.readVarInt();
                String title=b.readUtf(), brief=b.readUtf();
                int n=b.readVarInt();
                if(n<0 || n>32) throw new IllegalArgumentException("goal count");
                var goals=new ArrayList<Goal>(n);
                for(int i=0;i<n;i++)goals.add(new Goal(b.readUtf(),b.readVarInt(),b.readVarInt()));
                return new Page(id,ch,title,brief,List.copyOf(goals),b.readVarInt(),b.readVarInt(),b.readUtf(),b.readUtf());
            }
        };
    }
    public record Request(int refresh) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","journal_request"));
        public Type<Request> type(){return TYPE;}
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.composite(
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT,Request::refresh,Request::new);
    }
    private static final Map<ServerPlayer,Page> SENT=new WeakHashMap<>();
    public static Page snapshot(ServerPlayer p,String speaker,String speech,String reply) {
        var who=QixiaPlayerData.identity(p);
        int index=QixiaPlayerData.chapterIndex(p);
        String title="初入江湖", brief=who==null?com.guoman.dimension.volumes.qixia.journey.Trailhead.lesson(p):"";
        List<Goal> goals=new ArrayList<>();
        if (who!=null) {
            var chapters=QixiaChapters.of(who);
            if (index<chapters.size()) {
                var ch=chapters.get(index);
                title=ch.title(); brief=ch.brief();
                String way=com.guoman.dimension.volumes.qixia.journey.Trailhead.approach(p);
                if(!way.isEmpty())brief=way+" "+brief;
                for(int i=0;i<ch.goals().size();i++) {
                    var g=ch.goals().get(i);
                    int now=QixiaChapters.progress(p,ch.id(),i,g);
                    goals.add(new Goal(g.desc(), Math.clamp(now,0,g.count()),g.count()));
                }
            } else {title="七剑同心";brief="七剑齐聚，麒麟平安。打开行侠帖，集七道信印，守住七剑山谷。";}
        }
        int friends=0;
        for(var h:QixiaIdentity.values()) if(QixiaPlayerData.flag(p,"qixia:met_"+h.id()))friends|=1<<h.ordinal();
        var world=p.serverLevel().getServer().getLevel(QixiaDimension.DIMENSION);
        if(world!=null)friends|=JianghuRoster.visits(world)<<8;
        return new Page(who==null?"":who.id(),index,title,brief,List.copyOf(goals),
                QixiaPlayerData.reputation(p),friends,speaker,speech);
    }
    public static void talk(ServerPlayer p,QixiaIdentity who,String speech) {
        if (!(p instanceof FakePlayer)) PacketDistributor.sendToPlayer(p,snapshot(p,who.id(),speech,""));
    }
    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent e) {
        var r=e.registrar("1");
        r.playToClient(Page.TYPE,Page.CODEC,(page,ctx)->ctx.enqueueWork(()->{
            if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
                com.guoman.dimension.client.JournalClient.receive(page);
        }));
        r.playToServer(Request.TYPE,Request.CODEC,(req,ctx)->ctx.enqueueWork(()->{
            if (!(ctx.player() instanceof ServerPlayer p) || p.isRemoved()) return;
            if(req.refresh==0)PacketDistributor.sendToPlayer(p,snapshot(p,"","",""));
        }));
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount%20!=0) return;
        var page=snapshot(p,"","","");
        if (!page.equals(SENT.put(p,page))) PacketDistributor.sendToPlayer(p,page);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {SENT.remove(e.getEntity());}
}
