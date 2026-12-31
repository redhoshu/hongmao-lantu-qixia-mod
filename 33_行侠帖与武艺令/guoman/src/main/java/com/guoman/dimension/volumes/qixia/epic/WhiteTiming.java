package com.guoman.dimension.volumes.qixia.epic;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Times are zero-based exposures. Sound and subtitles always use continuous time. */
public final class WhiteTiming {
    private WhiteTiming(){}
    public static final int COUNT=2584,FPS=30;
    private record Data(int[] cel,float[] mouth,float[][] light){}
    private static final Data data;
    private static final float[][] grade=loadGrade();
    private static float[][] loadGrade(){
        try(var file=WhiteTiming.class.getResourceAsStream("/guoman/white_grade.json")){
            // The first calibration render has no grade yet.
            if(file==null)return new float[COUNT][3];
            try(var reader=new InputStreamReader(file,StandardCharsets.UTF_8)){
                float[][] result=new Gson().fromJson(reader,float[][].class);
                if(result==null||result.length!=COUNT)throw new IllegalStateException("White Cat: grade length");
                for(float[] triplet:result){
                    if(triplet==null||triplet.length!=3)throw new IllegalStateException("White Cat: grade triplet");
                    for(float v:triplet)if(!(Math.abs(v)<=.163f))throw new IllegalStateException("White Cat: grade limit");
                }
                return result;
            }
        }catch(IOException e){ throw new UncheckedIOException(e); }
    }
    public static float grade(int frame,int channel){return grade[frame][channel];}
    static {
        try(var file=Objects.requireNonNull(WhiteTiming.class.getResourceAsStream("/guoman/white_light.json"));
                var r=new InputStreamReader(file,StandardCharsets.UTF_8)){
            data=new Gson().fromJson(r,Data.class);
        }catch(IOException e){throw new UncheckedIOException(e);}
        if(data.cel.length!=COUNT||data.light.length!=COUNT||data.mouth.length!=COUNT)
            throw new IllegalStateException("White Cat: exposure count");
        for(int i=0;i<COUNT;i++)
            if(data.cel[i]>i||data.cel[i]<0||i>0&&data.cel[i]<data.cel[i-1]||data.light[i].length!=4||
               !(data.mouth[i]>=0&&data.mouth[i]<=1))throw new IllegalStateException("White Cat: exposure "+i);
    }
    public static int index(float f){return Math.clamp((int)f,0,COUNT-1);}
    public static float cel(float f){return data.cel[index(f)];}
    public static float mouth(float f){return data.mouth[index(f)];}
    public static float light(int i,int band){return data.light[i][band];}
}
