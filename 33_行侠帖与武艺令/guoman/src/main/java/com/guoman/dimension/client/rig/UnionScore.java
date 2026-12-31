package com.guoman.dimension.client.rig;

import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;

/** Time is the original zero-based 30 Hz exposure number, never a world tick. */
public final class UnionScore {
    private UnionScore() {}
    public static final int FPS=30, END=1410;
    public static final int[] CUES={0,3,59,106,114,123,150,171,191,221,255,271,304,335,353,388,419,442,450,
        501,546,568,599,637,671,710,728,777,787,788,821,861,894,914,923,951,1009,1041,1079,1122,1177,1209,
        1232,1246,1262,1283,1321,1363,1380,END};
    public static final String[] NAMES={"定场","尘中归阵","黑心虎邀战","甩袖","转场掷剑","长虹回掌",
        "虹猫起势","逐人纵起","落步成列","黑心虎长笑","翻身","虎爪撼地","长虹雨花","冰魄旋风","紫云青光奔雷",
        "提剑","踏步","踏尘","环拍亮剑","俯瞰震环","仰视升阵","空中收阵","奔雷紫云","青光旋风","冰魄雨花",
        "七刃交点","光柱贯空","横光过曝","破空","虹光俯冲","黑心虎运功","凝气","气球脱掌","迎击","相撞",
        "剑阵回旋","推向石壁","裂石","电贯绝峰","虹猫旋身","迎风挥剑","俯视旋涡","贯地","山腰迸光","崩山",
        "余震飞岩","倒飞","落地","烟尘渐散"};
    public static final int[] CHAPTER={0,59,123,221,304,388,450,501,599,637,671,710,788,821,914,1009,1122,1209,1246,1321,END};
    public static final String[] TITLE={"风起","邀战","长虹","虎啸","七剑出鞘","踏阵","回锋","升空","奔雷紫云","青光旋风",
        "冰魄雨花","合刃","破空","虎魄","交锋","裂山","虹舞","贯地","崩峰","尘定"};
    public static int segment(float frame){return locate(frame,CUES);}
    public static int chapter(float frame){return locate(frame,CHAPTER);}
    public static int locate(float frame,int[] cuts){
        int i=0;
        while(i<cuts.length-2&&frame>=cuts[i+1])++i;
        return i;
    }
    static String subtitle(int f,boolean shali){
        if(f>=31&&f<114)return "你们七剑都在，合璧吧！";
        if(f>=132&&f<249)return "七剑　合璧！";
        if(f>=249&&f<304)return "七剑合璧，来吧！";
        if(f>=304&&f<335)return "长虹剑　雨花剑";
        if(f>=335&&f<353)return "冰魄剑　旋风剑";
        if(f>=353&&f<419)return "紫云剑　青光剑　奔雷剑";
        if(f>=448&&f<546)return "七剑合璧！";
        if(!shali&&f>=832&&f<914)return "马三娘，你竟敢背叛我！";
        return "";
    }
    private static float[][] load(){
        float[][] map=new float[END][25];
        try(var reader=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                UnionScore.class.getResourceAsStream("/guoman/union/rhythm.csv")),StandardCharsets.UTF_8))){
            for(int i=0;i<END;++i){
                var cells=reader.readLine().split(",");
                if(cells.length!=25||Integer.parseInt(cells[0])!=i||Integer.parseInt(cells[2])!=CUES[segment(i)])
                    throw new IllegalArgumentException("out of sequence at "+i);
                for(int j=0;j<25;++j)map[i][j]=Float.parseFloat(cells[j]);
            }
        }catch(Exception ex){
            LogUtils.getLogger().warn("Seven swords: no exposure data, using linear time",ex);
            for(int i=0;i<END;i++){map[i][1]=i;map[i][3]=map[i][4]=map[i][5]=.28f;map[i][9]=map[i][10]=.5f;}
        }
        return map;
    }
    private static final float[][] RHYTHM=load();
    static int cel(float frame){return(int)RHYTHM[Mth.clamp((int)frame,0,END-1)][1];}
    static float trace(int i,int key){return RHYTHM[Mth.clamp(i,0,END-1)][key];}
    /** Luminance stops and colour balance from the ungraded render. Neutral on malformed or missing data. */
    private static final float[] NEUTRAL={.25f,.5f,.75f,1,0,0,0,1};
    private static float[][] loadGrade(){
        if(Boolean.getBoolean("guoman.unionQA")&&System.getenv().getOrDefault("GUOMAN_UNION","").startsWith("cleanbase"))return null;
        try(var reader=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                UnionScore.class.getResourceAsStream("/guoman/union/grade.csv")),StandardCharsets.UTF_8))){
            var rows=new float[END][8];
            for(int i=0;i<END;i++){
                String[] values=reader.readLine().split(",");
                if(values.length!=9||Integer.parseInt(values[0])!=i)throw new IllegalArgumentException("row "+i);
                for(int j=0;j<8;j++){
                    float v=Float.parseFloat(values[j+1]);
                    if(!Float.isFinite(v)||Math.abs(v)>2||j>0&&j<4&&v<=rows[i][j-1])throw new IllegalArgumentException("curve "+i);
                    rows[i][j]=v;
                }
            }
            return rows;
        }catch(Exception e){
            LogUtils.getLogger().warn("Seven swords: using neutral grade",e);
            return null;
        }
    }
    private static final float[][] GRADE=loadGrade();
    static void light(ShaderInstance shader,int index){
        float[] stops=GRADE==null?NEUTRAL:GRADE[Mth.clamp(index,0,END-1)];
        shader.safeGetUniform("Stops").set(stops[0],stops[1],stops[2],stops[3]);
        shader.safeGetUniform("Balance").set(stops[4],stops[5],stops[6],stops[7]);
        float[] x=RHYTHM[Mth.clamp(index,0,END-1)];
        shader.safeGetUniform("Exposure").set(x[3],x[4],x[5],x[6]);
        shader.safeGetUniform("Motion").set(x[7],x[8]);
        shader.safeGetUniform("White").set(x[9],x[10],x[11],x[12]);
        shader.safeGetUniform("Gold").set(x[13],x[14],x[15],x[16]);
        shader.safeGetUniform("Violet").set(x[17],x[18],x[19],x[20]);
    }
    static float linear(float f,float a,float b){return Mth.clamp((f-a)/(b-a),0,1);}
    static float ease(float f,float a,float b){float t=linear(f,a,b);return t*t*(3-2*t);}
    static float k(float f,float... keys){
        if(f<=keys[0])return keys[1];
        for(int i=2;i<keys.length;i+=2)if(f<keys[i])
            return Mth.lerp(linear(f,keys[i-2],keys[i]),keys[i-1],keys[i+1]);
        return keys[keys.length-1];
    }
}
