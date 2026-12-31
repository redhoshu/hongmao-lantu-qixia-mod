package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.volumes.qixia.QixiaDimension;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Uses the same scale as the playable seven-string qin. No target scans or combat damage. */
public final class Echo {
    private Echo(){}
    public static final int[] KEYS={0,1,2,4,5};
    public static final String NAMES="宫商角徵羽";
    private static final int[] SEMITONES={0,2,4,7,9};
    private static final ResourceLocation NOTE=ResourceLocation.fromNamespaceAndPath("guoman","qin.pluck");
    static void begin(ServerPlayer p){
        var d=Journey.data(p);
        int len=4+Math.min(2,d.getInt("round"));
        StringBuilder pattern=new StringBuilder();
        int n=p.getRandom().nextInt(5);
        for(int i=0;i<len;i++){
            pattern.append(NAMES.charAt(n));
            n=(n+1+p.getRandom().nextInt(4))%5;
        }
        d.putString("tune",pattern.toString());
        d.putInt("listen",len*9+7);
        d.remove("answer");d.remove("wrong");
    }
    private static void pluck(ServerPlayer p,int n){
        p.playNotifySound(BuiltInRegistries.SOUND_EVENT.get(NOTE),p.getSoundSource(),.85f,
            (float)Math.pow(2,SEMITONES[n]/12.0));
    }
    static void tick(ServerPlayer p){
        var d=Journey.data(p);
        int time=d.getInt("listen");if(time<=0)return;
        var tune=d.getString("tune");
        d.putInt("listen",--time);
        if(time%9==8&&time/9<tune.length()){
            int index=tune.length()-1-time/9;
            int key=NAMES.indexOf(tune.charAt(index));
            if(key>=0)pluck(p,key);
        }
        if(time==0)Journey.dirty(p);
    }
    public static void realKey(ServerPlayer p,int key){
        if(!p.getPersistentData().contains(Journey.KEY)||!Journey.data(p).contains("tune"))return;
        for(int n=0;n<KEYS.length;n++)if(KEYS[n]==key){
            var msg=reply(p,n,false);
            if(!msg.isEmpty())Journey.tell(p,msg);
            return;
        }
    }
    static String reply(ServerPlayer p,int n,boolean sound){
        var d=Journey.data(p);
        if(Journey.active(p)!=6||!d.contains("tune")||!QixiaDimension.inDimension(p)||
            !Journey.near(p,net.minecraft.core.BlockPos.of(d.getLong("base")),37))return "请先到百草谷听琴。";
        if(d.getInt("listen")>0)return "先听完这段曲子。";
        var tune=d.getString("tune");
        if(n==-1){
            d.putInt("listen",tune.length()*9+7);d.remove("answer");Journey.dirty(p);return "达达再次拨弦。";
        }
        if(n<0||n>=5)return "五音之外。";
        if(sound)pluck(p,n);
        int index=d.getInt("answer");
        if(tune.charAt(index)!=NAMES.charAt(n)){
            d.remove("answer");d.putInt("wrong",d.getInt("wrong")+1);Journey.dirty(p);
            return "音错了，从头再弹。"+(d.getInt("wrong")>=2?"跟着谱子试试。":"可再听一遍。");
        }
        if(index+1==tune.length()){
            Journey.advance(p);
            return "曲终，竹林中有了回音。";
        }
        d.putInt("answer",index+1);
        if(sound)Journey.dirty(p);
        return "";
    }
}
