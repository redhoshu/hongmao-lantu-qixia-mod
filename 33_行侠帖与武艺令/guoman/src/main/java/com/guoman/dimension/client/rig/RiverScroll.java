package com.guoman.dimension.client.rig;

import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Objects;

/** A timecode, not a video player. All times are absolute, zero based, right edge excluded.
 * Pose holds, camera motion and lighting are separate so a held cel can still flash. */
public final class RiverScroll {
    private RiverScroll(){}
    public static final int LENGTH=7250,SEVEN=6249;
    public static final float WIDE=960f/544;
    public static final int[] PART={0,95,1318,2504,4290,5726,SEVEN,LENGTH};
    public static final String[] ACT={"六阵序","双剑合璧","三剑合璧","四剑合璧","五剑合璧","六剑合璧","七剑合璧"};
    public static final String[] HINT={"合璧全卷","金鞭溪客栈","六奇阁","奔雷山庄","天悬白练","十里画廊","七剑决战"};
    public static final int[] CUT;
    public static final String[] NAME;
    private static final int[] POSE=new int[LENGTH],MATCH=new int[LENGTH];
    private static final float[][] DATA=new float[LENGTH][51];
    private static final float[][] FINISH=new float[LENGTH][8];
    private static final boolean loaded;
    static {
        var times=new ArrayList<Integer>();var labels=new ArrayList<String>();boolean ok=false;
        try(var stream=new DataInputStream(new BufferedInputStream(file("scroll.bin")));
            var reader=new BufferedReader(new InputStreamReader(file("scroll.csv"),StandardCharsets.UTF_8))){
            if(stream.readInt()!=0x51585331||stream.readInt()!=LENGTH||stream.readInt()!=30)
                throw new IOException("incorrect timing header");
            int count=stream.readInt();String row;
            while((row=reader.readLine())!=null){
                int comma=row.indexOf(',');
                int t=Integer.parseInt(row.substring(0,comma));
                if(t<0||t>=LENGTH||(!times.isEmpty()&&t<=times.getLast()))throw new IOException("unordered cue "+t);
                times.add(t);labels.add(row.substring(comma+1));
            }
            if(times.size()!=count||!times.containsAll(java.util.List.of(0,95,1318,2504,4290,5726,SEVEN)))
                throw new IOException("inconsistent chapter count");
            times.add(LENGTH);
            int j=0;
            for(int i=0;i<LENGTH;i++){
                if(times.get(j+1)==i)j++;
                int seq=stream.readShort(),pose=stream.readShort(),cue=stream.readShort(),match=stream.readShort();
                if(seq!=i||cue!=times.get(j)||pose>i||pose<cue||(i<SEVEN?match!=-1:match<0||
                    match>=UnionScore.END||match<MATCH[i-1]))throw new IOException("bad frame "+i);
                POSE[i]=pose;MATCH[i]=match;
                for(int col=0;col<DATA[i].length;col++){
                    float v=stream.readFloat();
                    if(!Float.isFinite(v))throw new IOException("invalid exposure "+i);
                    DATA[i][col]=v;
                }
            }
            if(stream.read()!=-1)throw new IOException("trailing data");
            ok=true;
        }catch(Exception ex){
            times.clear();labels.clear();
            for(int v:PART)times.add(v);
            java.util.Collections.addAll(labels,ACT);
            LogUtils.getLogger().error("Union scroll: invalid cue sheet",ex);
        }
        loaded=ok;CUT=times.stream().mapToInt(i->i).toArray();NAME=labels.toArray(String[]::new);
        for(float[] row:FINISH){row[0]=.25f;row[1]=.5f;row[2]=.75f;row[3]=row[7]=1;}
        try(var data=RiverScroll.class.getResourceAsStream("/guoman/union/scroll_grade.bin")){
            if(data!=null)try(var in=new DataInputStream(new BufferedInputStream(data))){
                if(in.readInt()!=LENGTH)throw new IOException("grade length");
                for(var row:FINISH)for(int c=0;c<8;c++){
                    float v=in.readFloat();
                    if(!Float.isFinite(v)||Math.abs(v)>2||c>0&&c<4&&v<=row[c-1])throw new IOException("bad grade");
                    row[c]=v;
                }
            }
        }catch(IOException ex){LogUtils.getLogger().warn("Union scroll: using ungraded lighting",ex);}
    }
    private static InputStream file(String f){
        return Objects.requireNonNull(RiverScroll.class.getResourceAsStream("/guoman/union/"+f));
    }
    public static boolean ready(){return loaded&&UnionFilm.scrollReady();}
    public static int cut(int i){return at(CUT,i);}
    public static int part(int i){return at(PART,i);}
    private static int at(int[] array,int i){
        int ix=java.util.Arrays.binarySearch(array,i);
        return Mth.clamp(ix<0?-ix-2:ix,0,array.length-2);
    }
    public static int pose(int i){return POSE[i];}
    public static int seven(int i){return MATCH[i];}
    static float trace(int i,int k){return DATA[i][k];}
    // Coordinate window, x,y,width,height in the older 4:3 scene.
    static float[] window(int f){
        return f<6603?new float[]{.03125f,.208333f,.791667f,.598148f}
                :new float[]{.104167f,.25f,.75f,.566667f};
    }
    static String caption(int f,boolean other){
        if(f<95)return "";
        if(f>=111&&f<157)return "双剑合璧！";
        if(f>=184&&f<208)return "好的！";
        if(f>=1318&&f<1457)return "三剑合璧！";
        if(f>=2587&&f<2678)return "快，四剑合璧！";
        if(f>=4291&&f<4344)return "五剑合璧！";
        if(f>=4569&&f<4626)return "啊啊啊！";
        if(f>=4864&&f<4944)return "啊，金木水火土，出来！";
        if(f>=4962&&f<4986)return "来了！";
        if(f>=5258&&f<5348)return "天魔乱舞！";
        if(f>=5734&&f<5770)return "六剑合璧！";
        if(f>=6652&&f<6774&&!other)return "马三娘，你竟敢背叛我啊！";
        return "";
    }
    private static void four(ShaderInstance s,String key,float[] v,int off){
        s.safeGetUniform(key).set(v[off],v[off+1],v[off+2],v[off+3]);
    }
    static void light(ShaderInstance s,int frame){
        float[] a=DATA[frame];
        four(s,"Exposure",a,0);
        four(s,"Motion",a,4);
        four(s,"White",a,8);
        four(s,"Gold",a,12);
        four(s,"Violet",a,16);
        four(s,"Cyan",a,20);
        for(int k=0;k<9;k++){
            int j=24+3*k;
            s.safeGetUniform("Lamp"+k).set(a[j],a[j+1],a[j+2]);
        }
    }
    static void grade(ShaderInstance s,int f){
        four(s,"ScrollStops",FINISH[f],0);
        four(s,"ScrollBalance",FINISH[f],4);
    }
}
