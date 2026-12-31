package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import static com.guoman.dimension.volumes.qixia.QixiaIdentity.*;

/** Voluntary local memories. The illuminated clue is a place to revisit the chapter,
 * not necessarily the battlefield where the swords met. No claims, buffs or damage. */
public final class QixiaUnionMemory {
    private QixiaUnionMemory(){}
    // The acquisition order of the blades is not QixiaIdentity.ordinal().
    private static final QixiaIdentity[] EDGE={HONGMAO,LANTU,SHALI,DOUDOU,DABEN,TIAOTIAO,DADA};
    private static final Map<String,Integer> SITES=Map.of(
        "qixia_yuchan_palace",2,"qixia_jinbianxi_kezhan",2,"qixia_liuqi_ge",3,
        "qixia_benlei_fort",4,"qixia_bamboo_shrine",5,"qixia_longquan_pubu",5,
        "qixia_shili_gallery",6,"qixia_seven_sword_valley",7);
    private static final String[] NAME={"","","双剑","三剑","四剑","五剑","六剑","七剑"};
    private static final String[] SITE={"","","玉蟾宫或金鞭溪客栈","六奇阁","奔雷谷","青光林或龙泉瀑布","十里画廊","七剑山谷"};

    public static int at(BlockPos pos){
        int pick=0;
        double near=Double.POSITIVE_INFINITY;
        for(var ref:QixiaScenery.refs()){
            int n=SITES.getOrDefault(ref.path(),0);
            if(n==0)continue;
            double d=ref.center().distSqr(pos);
            double reach=n==7?44:64;
            if(d<=reach*reach&&d<near){near=d;pick=n;}
        }
        return pick;
    }
    public static String hint(QixiaIdentity owner){
        for(int i=0;i<EDGE.length;i++)if(owner==EDGE[i]){
            int n=Math.max(2,i+1);
            return NAME[n]+"留影 · "+SITE[n];
        }
        return "";
    }
    public static QixiaIdentity missing(ServerPlayer player,int n){
        for(int i=0;i<n;i++)if(!QixiaPlayerData.hasToken(player,EDGE[i].tokenItemId(QixiaItems.KIND_XINYIN)))return EDGE[i];
        return null;
    }
    public static void use(ServerPlayer player,InteractionHand hand){
        if(player.isRemoved()||player.isSpectator()||!player.isAlive())return;
        var stack=player.getItemInHand(hand);
        if(!(stack.getItem() instanceof QixiaItems.QixiaTokenItem token)
            ||!QixiaItems.KIND_XINYIN.equals(token.kind())||player.getCooldowns().isOnCooldown(token))return;
        if(CombatStroke.winding(player)||QixiaUltimatePerformance.active(player)||player.hurtTime>0){
            player.displayClientMessage(Component.literal("待战势平息，再看心印留影。"),true);return;
        }
        int n=player.level().dimension()==QixiaDimension.DIMENSION?at(player.blockPosition()):0;
        if(n==0){player.displayClientMessage(Component.literal("前往七侠世界 · "+hint(token.owner())),true);return;}
        var next=missing(player,n);
        if(next!=null){
            player.displayClientMessage(Component.literal(NAME[n]+"合璧 · 尚缺"+next.swordCn()+"心印"),true);return;
        }
        boolean local=player.isShiftKeyDown();
        player.getCooldowns().addCooldown(token,local?124:10);
        PacketDistributor.sendToPlayer(player,new Cue(n,local));
    }

    /** Server to the requesting player only. Never accepted from a client. */
    public record Cue(int swords,boolean field) implements CustomPacketPayload {
        public static final Type<Cue> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","union_memory"));
        @Override public Type<Cue> type(){return TYPE;}
        public static final StreamCodec<RegistryFriendlyByteBuf,Cue> CODEC=new StreamCodec<>(){
            public void encode(RegistryFriendlyByteBuf b,Cue c){b.writeVarInt(c.swords);b.writeBoolean(c.field);}
            public Cue decode(RegistryFriendlyByteBuf b){return new Cue(b.readVarInt(),b.readBoolean());}
        };
    }
}
