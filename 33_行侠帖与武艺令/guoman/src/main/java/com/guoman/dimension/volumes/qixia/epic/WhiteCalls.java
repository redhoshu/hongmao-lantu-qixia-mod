package com.guoman.dimension.volumes.qixia.epic;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Time-compressed battle, never the original movie clock. The server and both
 * mouths read the same five cuts. One amplitude sample per 1/60 s. */
public final class WhiteCalls {
    private WhiteCalls(){}
    private record Call(String id, int tick, boolean tiger, float[] lip) {}
    private static final Call[] score;
    static {
        try(var file=Objects.requireNonNull(WhiteCalls.class.getResourceAsStream("/guoman/white_calls.json"));
                var reader=new InputStreamReader(file,StandardCharsets.UTF_8)){
            score=new Gson().fromJson(reader,Call[].class);
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        int next=0;
        if(score.length!=5)throw new IllegalStateException("Missing live voice");
        for(Call c:score){
            if(c.tick<next||c.id==null||!c.id.startsWith("live_")||c.lip.length==0)
                throw new IllegalStateException("Invalid White Cat dialogue at "+c.tick);
            next=c.tick+(c.lip.length+2)/3;
            if(next>FireDuel.END)throw new IllegalStateException("Late dialogue "+c.id);
            for(float v:c.lip)if(!(v>=0&&v<=1))throw new IllegalStateException("Invalid amplitude "+c.id);
        }
    }
    public static String at(int tick,boolean tiger){
        for(Call c:score)if(c.tick==tick&&c.tiger==tiger)return c.id;
        return null;
    }
    public static float mouth(float age,boolean tiger){
        for(Call c:score){
            if(c.tiger!=tiger)continue;
            float phase=(age-c.tick)*3;
            if(!(phase>=0&&phase<c.lip.length))continue;
            int i=(int)phase;
            float next=i+1<c.lip.length?c.lip[i+1]:0;
            return c.lip[i]+(next-c.lip[i])*(phase-i);
        }
        return 0;
    }
}
