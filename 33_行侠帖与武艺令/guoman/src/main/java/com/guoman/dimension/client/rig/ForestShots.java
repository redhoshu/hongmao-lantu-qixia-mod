package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.guoman.dimension.volumes.qixia.epic.WhiteTiming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import static com.guoman.dimension.client.rig.FirePose.*;
import static java.lang.Math.*;

/**
 * Blocking notes use the source gate (896 x 720), X/Y measured from its top left.
 * A wider client sees the set continue at the sides. Exposure numbers start at 0.
 * Each model is positioned in camera space, then articulated and depth tested in 3D.
 */
class ForestShots {
    static final float FOV=(float)toRadians(18);
    private static final double ANGLE=2*tan(.5*FOV), ASPECT=896./720.;
    private static final int FULL=15728880;
    protected final FireTheatre scene;
    protected final MultiBufferSource.BufferSource buf;
    protected final PoseStack ps=new PoseStack();
    protected final float f;
    protected boolean main;
    ForestShots(FireTheatre play,float frame,MultiBufferSource.BufferSource buffers){
        scene=play;f=WhiteTiming.cel(frame);buf=buffers;
    }
    // Linear travel for fast passes; ease hand and head motion in the skeletal keys.
    protected double line(double a,double b){return max(0,min(1,(f-a)/(b-a)));}
    protected double k(double... xy){
        if(f<=xy[0])return xy[1];
        for(int i=2;i<xy.length;i+=2)if(f<xy[i])
            return xy[i-1]+(xy[i+1]-xy[i-1])*line(xy[i-2],xy[i]);
        return xy[xy.length-1];
    }
    protected void place(double x,double y,double d,double h,double roll,double pitch,double yaw){
        ps.pushPose();
        double unit=d*ANGLE;
        ps.translate((x-.5)*unit*ASPECT,(.5-y)*unit,-d);
        ps.mulPose(Axis.ZP.rotationDegrees((float)roll));
        ps.mulPose(Axis.XP.rotationDegrees((float)pitch));
        ps.mulPose(Axis.YP.rotationDegrees((float)yaw));
        float s=(float)(h*unit);
        ps.scale(s,s,s);
    }
    protected void person(int i,double x,double y,double height,double yaw,double pitch,double roll,double z){
        person(i,x,y,height,yaw,pitch,roll,z,f);
    }
    protected void person(int i,double x,double y,double height,double yaw,double pitch,double roll,double z,float sample){
        if(height<.009||abs(x-.5)>1.53+height || abs(y-.5)>.61+height)return;
        var mob=scene.cast[i];
        double body=i==CAT?1.95:i==TIGER?2.50:mob.getBbHeight();
        if(i==CAT){
            // Hands conduct the fire itself in the close-up. The steel reappears
            // on the central figure when the four doubles separate.
            scene.gear(mob,EquipmentSlot.MAINHAND,WhiteChapters.armed(scene,f,main));
            scene.gear(mob,EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        }else if((i==BULL||i==PIG)&&f>=1556||i==16){
            scene.gear(mob,EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            scene.gear(mob,EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        }else if(i==BULL||i==PIG){
            scene.gear(mob,EquipmentSlot.MAINHAND,scene.originalHand[i]);
            scene.gear(mob,EquipmentSlot.OFFHAND,scene.originalOff[i]);
        }else if(i>=GUARD){
            scene.gear(mob,EquipmentSlot.MAINHAND,f<668?scene.dao:ItemStack.EMPTY);
        }
        // Translate the hip pivot after rotating the mass about its center of gravity.
        place(x,y,z,height/body,roll,pitch,0);
        ps.translate(0,-body*.5,0);
        scene.model(i,sample,(float)yaw,ps,buf);
        ps.popPose();
    }
    protected void cat(double x,double y,double h,double yaw,double pitch,double roll){
        person(CAT,x,y,h,yaw,pitch,roll,6);
    }
    protected void tiger(double x,double y,double h,double yaw,double pitch,double roll){
        person(TIGER,x,y,h,yaw,pitch,roll,6);
    }
    protected void guard(int i,double x,double y,double h,double yaw,double tilt,double angle,double z){
        person(GUARD+(i%12),x,y,h,yaw,tilt,angle,z);
    }
    protected void chunk(double x,double y,double height,double width,double z,double roll,double pitch,double spin,boolean wood){
        if(abs(x-.5)>1.4+height||abs(y-.5)>.65+height||height<.006)return;
        place(x,y,z,height,roll,pitch,spin);
        ps.scale((float)width,1,(float)width);
        ps.translate(-.5,-.5,-.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
            (wood?Blocks.SPRUCE_LOG:Blocks.ANDESITE).defaultBlockState(),ps,buf,FULL,OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
    protected void item(double x,double y,double h,double yaw,double roll,double z,ItemStack stack){
        place(x,y,z,h,roll,0,yaw);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.NONE,FULL,
                OverlayTexture.NO_OVERLAY,ps,buf,scene.cast[0].level(),0);
        ps.popPose();
    }
    // Deliberate holds in the original animation. Keep arm and flame on one cel.
    static final int[] SLASH={950,952,955,956,958,960,962,964,967,969,970,973,975,976,978,980,982,984};
    static int cel(float f){
        int i=0;
        while(i+1<SLASH.length && f>=SLASH[i+1])i++;
        return i;
    }
    static float exposure(float f){
        return f>=950 && f<985?SLASH[cel(f)]:f;
    }
    void draw(boolean hero){
        main=hero;
        try{
            if(f<668)formation();
            else if(f<985)flip();
            else if(f<1082)echoes();
            else if(f>=1520&&f<1556)skyFight();
            else if(f>=1902&&main)tiger(.502,.597,.683,k(1902,0,1917,-4,1922,-25,1926,-51,
                    1932,-26,1936,0,1940,15,1945,-13,1949,-44,1954,-14,1958,2,1961,0),4+4*cos(f*.22),3*sin(f*.18));
        }finally{buf.endBatch();}
    }
    private void formation(){
        if(main){
            double x=k(578,.492,583,.50,586,.505,592,.472,597,.42,601,.484,604,.612,610,.624,
                615,.548,621,.454,626,.335,630,.396,635,.446,640,.596,647,.621,654,.554,661,.497,667,.498);
            double y=k(578,.805,583,.746,586,.658,591,.672,597,.795,604,.846,612,.818,
                621,.896,627,.784,633,.747,640,.731,649,.82,655,.832,662,.885,665,.871,667,.782);
            cat(x,y,.799,k(578,0,591,0,597,23,607,-72,612,-64,621,3,626,31,634,4,640,-17,
                648,-31,657,10,663,0,667,17),k(578,8,583,2,586,-18,591,-17,601,7,611,4,624,3,
                634,-17,640,-14,647,6,661,17,667,-12),k(578,1,591,0,597,18,605,-6,616,-4,
                622,9,627,18,634,6,640,-16,646,-11,653,6,663,1,667,2));
        }else{
            for(int i=0;i<11;i++){
                double a=i*.571+f*.006;
                guard(i,.5+.63*cos(a),.729+.033*sin(a),.22+.046*sin(a),
                        83*cos(a),0,-8*sin(a),10-1.9*sin(a));
            }
            for(int i=0;i<5;i++){
                double a=f*.077+i*PI*.4;
                item(.5+.51*cos(a),.703+.043*sin(a),.239,28*sin(a),76+64*sin(2*a),7.9-.47*sin(a),scene.dao);
            }
        }
    }
    private void flip(){
        if(!main)return;
        cat(k(950,.553,952,.523,955,.505,958,.475,962,.46,967,.496,970,.489,973,.505,975,.487,980,.451,984,.482),
            k(950,.546,955,.583,960,.619,966,.596,970,.565,973,.558,975,.539,978,.477,980,.474,984,.501),
            k(950,.686,955,.631,964,.568,969,.596,973,.603,975,.641,979,.558,984,.508),
            k(950,-48,952,28,955,57,958,40,960,21,964,-58,967,-43,969,-34,970,49,973,-41,
              975,-44,976,-129,978,-15,980,15,982,34,984,7),
            k(950,-2,955,14,958,12,962,4,967,-4,970,7,973,-6,975,-7,978,14,982,19,984,22),
            k(950,8,956,10,962,-15,967,-10,969,-19,970,17,973,33,975,43,976,144,978,168,980,202,982,282,984,354));
    }
    private static final float[] ORBIT={-9,-9,-41,-41,17,5,4,-17,-17,-34,27,14,14,-2,-18,
                                        17,17,-16,-16,18,18,18,18,-14,-14,43,17,-26,-26};
    static float phase(float f){
        float t=Math.clamp(f-1053,0f,(float)ORBIT.length-1);
        int i=(int)t;
        float delta=ORBIT[min(i+1,ORBIT.length-1)]-ORBIT[i];
        // The reference tracks one of four indistinguishable echoes, modulo 90 degrees.
        return (float)toRadians(ORBIT[i]+(t-i)*(delta-90*round(delta/90)));
    }
    private void echoes(){
        // Fourfold angular phase. The recorded positions include holds and abrupt
        // reversals, which disappear with a fixed angular velocity.
        double a=toRadians(ORBIT[max(0,min(ORBIT.length-1,(int)f-1053))]);
        if(main)cat(.526,.548,.364,k(1053,171,1056,179,1062,183,1069,182,1079,181),48,44);
        else for(int j=0;j<4;j++){
            double b=a+j*PI/2;
            person(CAT,.5+.213*cos(b),.5+.266*sin(b),.249,-27+21*sin(2.*a),31+10*sin(f*.42),-88-toDegrees(b),9,(float)(959+4*cos(f*.37)));
        }
    }
    // Different sizes and directions per exposure. Independent foreground passes
    // keep the small central silhouette readable as the hot ring races outwards.
    private void skyFight(){
        if(main){
            cat(.521,.779,.074,13*f,0,0);
            return;
        }
        double phase=(f-1520)*.31;
        for(int i=0;i<3;i++){
            double a=phase+i*2.09;
            chunk(.529+cos(a)*.442,.753+.103*sin(2*a),.105+.052*sin(a),
                    .483,8,a*63,44*sin(a),36+i*45,true);
        }
        if(f<1528){
            guard(1,k(1520,.27,1523,.39,1525,.53,1527,.568),k(1520,.281,1523,.301,1525,.495,1527,.748),
                k(1520,.296,1522,.133,1525,.064,1527,.213),163+47*phase,-25,72-86*phase,8);
            guard(2,.454+.126*line(1520,1527),.235+.55*line(1520,1527),.085,235+phase*5,33,143-49*phase,8);
        }
        if(f<1526){
            guard(4,k(1520,.79,1521,.78,1522,.86,1523,.86,1524,.762,1525,.626,1526,.593),
                k(1520,.542,1522,.702,1525,.702),k(1520,.868,1521,.858,1522,.48,1524,.324,1525,.128,1526,.065),
                8,4,k(1520,161,1522,126,1524,79,1526,-33),3.47);
            chunk(k(1520,.34,1522,.304,1524,.414,1526,.466),k(1520,.531,1522,.533,1524,.979,1526,1.19),
                  k(1520,.438,1523,.443,1524,.668,1526,.511),.521,4.13,k(1520,93,1522,22,1523,19,1524,5),k(1520,13,1523,5,1524,64),2,true);
            chunk(.922+.227*cos(phase*2.45),.34-.47*sin(phase*2.31),.755,.423,4.5,47+phase*43,52,7,true);
        }
        if(f>=1525){
            double a=(f-1525)*.214;
            guard(6,.544+.046*cos(a),.719-.05*sin(a*1.34),k(1525,.07,1528,.198,1532,.092,1540,.037,1555,.062),
                39+72*a,44*cos(a),35+78*a,5.4);
        }
        if(f>=1526&&f<1539){
            chunk(k(1526,.517,1528,.507,1529,.394,1531,.533,1536,.178,1538,.41,1539,.666),
                k(1526,1.09,1528,1.164,1529,1.052,1533,.968,1535,.945,1536,.548,1537,.562,1538,.502),
                k(1526,.465,1528,.48,1529,1.074,1533,.51,1535,.342,1536,.898,1537,.898,1538,.617),
                .397,4.3,k(1526,7,1529,79,1532,95,1536,-22,1538,-11),k(1526,65,1529,5,1532,49,1536,-62,1538,15),13,true);
        }
        if(f>=1539){
            if(f<1548){
                chunk(k(1539,.628,1540,.683,1542,.68,1543,.215,1544,.199,1546,-.25),
                      k(1539,.563,1541,.54,1542,.541,1543,.467,1547,.586),.408,.546,4.1,k(1539,84,1541,91,1542,146,1543,118),17,6,true);
                guard(7,k(1539,1.19,1540,.828,1541,.83,1542,.844,1543,.794,1544,.79,1546,.854,1548,.634),
                    k(1539,.638,1542,.74,1543,.469,1544,.465,1545,.32,1547,.326),
                    k(1539,.872,1541,.791,1542,.345,1543,.784,1544,.786,1546,.434,1547,.303,1548,.081),22,4,
                    k(1539,-181,1541,-172,1542,-99,1543,16,1545,-28,1547,-54),3.6);
            }
            chunk(k(1539,-.33,1543,.45,1547,.619,1550,.466,1555,.446),
                k(1539,1.31,1543,1.026,1544,1.031,1547,1.039,1549,1.064,1553,1.013,1555,1.081),
                k(1539,.04,1543,.764,1547,.319,1549,1.158,1551,.497,1555,.756),
                .48,4.2,k(1539,17,1544,8,1549,93,1551,112,1555,73),k(1539,5,1543,76,1547,73,1549,4,1551,47,1555,-9),8,true);
        }
        if(f>=1545){
            guard(9,k(1545,1.175,1548,.578,1551,.548,1554,.496,1555,.537),.245+.046*cos(phase*2),.145,146,-13,55+phase*67,8);
            guard(10,k(1545,-.736,1551,-.394,1552,.131,1554,.122,1555,.561),.34+.021*cos(phase),
                k(1545,.12,1551,.323,1552,.485,1554,.465,1555,.57),33,-7,9+27*sin(phase*4),4.2);
        }
    }
}
