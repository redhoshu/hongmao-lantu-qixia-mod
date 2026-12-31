package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import static java.lang.Math.*;
import static com.guoman.dimension.client.rig.FirePose.*;

/** Cut-specific 3D blocking in the 896 by 720 gate. Nothing here spawns a live entity.
 * Long shots have real perspective and their own depth. X/Y refer to the mass centre. */
final class WhiteChapters extends ForestShots {
    WhiteChapters(FireTheatre s,float frame,MultiBufferSource.BufferSource buffers){super(s,frame,buffers);}
    static boolean five(float f){
        return f>=578&&f<668||f>=950&&f<985||f>=1053&&f<1082||f>=1442&&f<1556||f>=1902&&f<1962;
    }
    static ItemStack armed(FireTheatre s,float f,boolean lead){
        if(f<132||f>=155&&f<310||f>=782&&f<806||f>=1015&&f<1082&&lead||f>=1262&&f<1342)
            return s.sword;
        if(f>=325&&f<392||f>=408&&f<430||f>=448&&f<492||WhiteCrescent.shown(f))return s.sword;
        return ItemStack.EMPTY;
    }
    @Override void draw(boolean hero){
        if(five(f)){super.draw(hero);return;}
        main=hero;
        try{
            if(f<132)pursuit();
            else if(f<293)spring();
            else if(f<495)lineBattle();
            else if(f<578)ring();
            else if(f<1082)gust();
            else if(f<1262)defiance();
            else if(f<1442)ten();
            else if(f<1848)suction();
            else if(f<2025)encircle();
            else if(f<2209)descent();
            else if(f<2352)breakThrough();
            else aftershock();
        }finally{buf.endBatch();}
    }
    private void bull(double x,double y,double h,double yaw,double pitch,double turn){
        person(BULL,x,y,h,yaw,pitch,turn,7.4);
    }
    private void trunk(double x,double y,double length,double width,double z,double roll,double pitch){
        chunk(x,y,length,width/length,z,roll,pitch,0,true);
    }
    private void pursuit(){
        if(f<58){
            if(!main){
                double roll=k(0,89,2,90,5,90,9,95,14,103,17,86,23,89,57,92);
                double pitch=k(0,34,2,86,4,9,7,-12,11,-62,14,-81,17,-89,19,-2,36,0);
                double thick=k(0,1.55,2,1.46,5,.89,7,.46,13,.371,14,.49,16,1.62,17,1.69,21,.78,24,.41,32,.318,43,.314,57,.338);
                double x=k(0,-.16,2,.46,5,.61,8,.61,12,.65,14,.55,16,.42,19,1.16,24,.88,33,1.08,39,1.24,57,1.24);
                double d=thick/(1+.53*abs(sin(toRadians(pitch)))*thick);
                trunk(x,k(0,.62,4,.72,7,.72,16,.64,24,.564,36,.53,56,.54),min(4.83*d,3.47),d,6,roll,pitch);
            }else if(f>=39){
                cat(k(39,-.149,43,-.083,46,-.026,48,.161,51,.161,54,.365,56,.383,57,.412),
                    k(39,.541,45,.521,48,.543,52,.56,57,.595),.412,-66,4,-64);
            }
        }else if(f<75){
            if(!main){
                if(f<65){
                    double d=k(58,.81,59,.694,62,.409,64,.321);
                    trunk(.5,.605,2.23*d,.77*d,6.8,0,90);
                }else for(int j:new int[]{-1,1}){
                    double u=line(65,72);
                    trunk(.5+j*(.115+u*.52),.615+.273*u,.93,.169,7.5,43*j*u,87-u*48);
                }
                for(int i=0;f>=63&&i<16;i++){
                    double u=line(62,70),a=6.283*i/16;
                    chunk(.5+.6*u*cos(a),.59+.52*u*sin(a)+.071*u*u,.033+.027*cos(i*1.44),.51,5.4,
                            50*i+u*270,176*u,14*i,true);
                }
            }else if(f>=63){
                cat(k(63,.5,67,.512,69,.526,71,.539,72,.547,73,.551,74,.553),
                    k(63,.75,65,.762,69,.829,71,.946,72,1.334,73,1.649,74,1.66),
                    k(63,.24,65,.392,67,.617,69,.956,70,1.53,71,1.74,72,2.75,74,4.7),0,8,0);
            }
        }else if(f<95){
            if(main)cat(k(75,-.338,78,-.273,80,-.061,84,.028,89,.068,92,.139,94,.263),
                k(75,1.009,82,.917,88,.816,94,.84),k(75,2.32,78,2.23,80,1.72,89,1.43,94,1.64),-73,2,2);
            else bull(k(75,.671,82,.702,89,.694,92,.78,94,1.01),k(75,.73,85,.78,89,.84,92,.49,94,.31),
                    k(75,1.638,81,1.26,89,1.39,94,1.94),56,3,k(75,-9,85,-13,94,-20));
        }else if(f<110){
            if(main)cat(k(95,.431,99,.466,103,.461,107,.508,109,.528),
                    k(95,.637,101,.531,104,.643,105,.715,108,.545,109,.403),
                    k(95,1.292,101,1.21,105,1.132,109,1.046),k(95,-37,98,-15,100,-27,103,-29,105,-45,107,-68,109,-76),6,
                    k(95,-5,100,-18,104,-21,107,-32,109,-54));
            else if(f<98)bull(.956,.04,.80,109,20,100);
        }else{
            if(!main&&f<126)bull(k(110,.496,115,.661,120,.846,122,1.137,125,1.386),
                k(110,.475,115,.392,120,.421,125,.383),k(110,.294,115,.413,121,.569,125,.714),
                k(110,-79,114,28,119,49,125,120),-9,k(110,87,114,-15,118,-177,121,-269,125,-309));
            if(main)cat(k(110,.316,116,.38,121,.48,125,.531,131,.671),k(110,.582,117,.519,121,.53,125,.51,131,.555),
                    k(110,.176,116,.165,122,.193,131,.251),-73,3,k(110,-24,117,-36,121,-66,124,-85,131,-77));
        }
    }
    // The close-up bends a solid silver blade around its planted tip. Quads form two
    // bevels each side of a ridge. The guard travels with the hand, never the ground.
    private static final ResourceLocation METAL=ResourceLocation.fromNamespaceAndPath("guoman","textures/huowu/steel.png");
    private void v(VertexConsumer mesh,double x,double y,double z,int color){
        mesh.addVertex(ps.last().pose(),(float)x*1.24444444f,(float)-y,(float)z).setColor(0xff000000|color)
           .setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(0,1,0);
    }
    private void steel(){
        double x=k(132,.061,135,.091,139,.188,143,.304,148,.463,151,.799,155,1.361);
        double y=k(132,.193,135,.149,139,.057,143,.058,148,.313,151,.01,155,-.11);
        double ex=k(132,.576,135,.625,137,.653,148,.661,150,.688,152,.814,155,1.21);
        double ey=k(132,.761,136,.807,148,.819,150,.677,155,.351);
        double flex=k(132,0,136,.025,141,.124,146,.144,148,.206,149,.106,151,.007,154,0);
        place(0,0,6.0,1,0,0,0);
        var mesh=buf.getBuffer(RenderType.entityCutoutNoCull(METAL));
        for(int j=0;j<16;j++){
            double a=j/16.,b=(j+1)/16.;
            double ax=x+(ex-x)*a+flex*sin(a*PI),ay=y+(ey-y)*a;
            double bx=x+(ex-x)*b+flex*sin(b*PI),by=y+(ey-y)*b;
            double q=atan2(by-ay,(bx-ax)*1.24444),ux=sin(q)/1.24444,uy=-cos(q);
            double ra=.022*(1-.41*a)*(1-max(0,a-.875)*8),rb=.022*(1-.41*b)*(1-max(0,b-.875)*8);
            for(int side:new int[]{-1,1}){
                int shade=side<0?0x718ac5:0xe5f4ff;
                v(mesh,ax,ay,.01,0xd9eaff);v(mesh,bx,by,.01,0xd9eaff);
                v(mesh,bx+side*ux*rb,by+side*uy*rb,0,shade);v(mesh,ax+side*ux*ra,ay+side*uy*ra,0,shade);
            }
        }
        ps.popPose();
        double a=toDegrees(atan2(y-ey,(ex-x+flex*PI)*1.24444));
        piece(x,y,.052,.19,a,0xa76736,5.82);
        piece(x-.044*cos(toRadians(a)),y+.057*sin(toRadians(a)),.159,.099,a,0xefe8db,5.68);
        piece(x-.131*cos(toRadians(a)),y+.16*sin(toRadians(a)),.166,.141,a,0x807d84,5.59);
    }
    private void piece(double x,double y,double width,double height,double roll,int color,double z){
        place(x,y,z,1,roll,0,0);
        var mesh=buf.getBuffer(RenderType.entityCutoutNoCull(METAL));
        double w=width*.4,h=height*.5;
        for(int i=0;i<4;i++){
            double y0=(i-2)*.5*h,y1=y0+.5*h;
            int col=i==0?0xfff6d6:i==3?(color>>1)&0x7f7f7f:color;
            v(mesh,-w,y0,0,col);v(mesh,w,y0,0,col);v(mesh,w,y1,0,col);v(mesh,-w,y1,0,col);
        }
        ps.popPose();
    }
    private void spring(){
        if(f<155){
            if(main)steel();
            else for(int i=0;i<9;i++){
                double a=line(136+i,157+i),k=i%2==0?-1:1;
                if(a>0)chunk(.665+k*a*.33*(1+.5*cos(i)),.814-a*.47*sin(i*7)-.152*a+.15*a*a,.027,.88,6.3,
                        a*631+i*7,177*a,11,false);
            }
        }else if(f<184||f>=200&&f<220){
            if(main){
                double x=k(155,.005,158,.11,160,.39,165,.484,174,.364,183,.375,200,.36,218,.395);
                double y=k(155,.239,160,.38,164,.51,174,.551,179,.62,183,.552,200,.544,218,.568);
                cat(x,y,.55,-72,-3,k(155,62,160,48,164,53,172,60,178,57,184,59,204,56,210,60,218,58));
            }else if(f>=158){
                bull(k(158,1.07,162,.877,167,.719,171,.625,176,.646,183,.651,200,.624,213,.668,219,.69),
                    k(158,.56,169,.498,178,.548,206,.529,216,.495),.598,48,-6,7-9*hit(new Cue(BULL,0,f,true)));
            }
        }else if(f<266){
            double u=line(234,254);
            if(!main){
                bull(k(184,.641,190,.69,199,.713,220,.68,234,.72,248,.89,254,.98,255,.783,258,.892,261,.943,265,1.31),
                    .677-.041*u+line(255,265)*.068,1.476,33,-6,3+6*u-8*hit(new Cue(BULL,0,f,true)));
            }else if(f<237||f>=252){
                double x=k(184,-.147,188,-.258,190,-.098,192,-.062,194,-.154,196,-.048,199,-.084,220,-.126,224,-.048,227,-.118,230,-.078,234,-.159,237,-.64,252,-.915,255,-.038,263,.11,265,-.142);
                double impact=hit(new Cue(BULL,0,f,true));
                cat(x-(f<253?.121*(1-impact):0),.587+.074*sin(.95*f)-.041*impact,1.64,-84,-1,66);
            }
        }else if(!main){
            // Enter from frame left. Tip forward onto the back, tuck the knees, then
            // extend the arms as the ground slides away into the clearing.
            bull(k(266,-.373,267,-.147,269,.036,272,.154,275,.223,277,.341,278,.25,281,.31,283,.396,284,.389,286,.483,292,.503),
                k(266,.14,267,.284,269,.255,273,.394,275,.54,277,.471,278,.843,281,.829,283,.528,284,.554,286,.509,292,.513),
                k(266,1.048,269,1.23,273,1.11,275,.929,278,.912,281,.779,283,.736,284,.536,292,.434),
                k(266,-21,268,35,272,114,275,12,277,-7,280,8,283,164,284,31,292,24),
                k(266,3,269,11,275,6,277,-9,278,-63,279,-101,281,-129,283,9,284,5),
                k(266,14,267,-35,269,-98,272,-106,275,-17,276,-7,278,1,281,8,283,-6,284,-11,292,-6));
        }
    }
    private void soldier(double x,double y,double h,int i,double bank){
        if(i%3==0){
            guard(i,x,y-.06,h*.71,-48+44*cos(i*.81),34+22*sin(f*.45+i),-bank,8+(i%4)*.633);
        }else guard(i,x,y,h,52+28*sin(i*1.4),-12+27*sin(f*.19+i),bank,8+(i%4)*.633);
    }
    private void lineBattle(){
        if(f<310){
            if(!main)for(int i=0;i<13;i++){
                double t=fract28((f-293)*.047+i*.112);
                double h=.29+.87*t*t;
                guard(i,.5+(.58+.52*t)*sin(i*2.4),.67-.81*t+.052*cos(i+f*.22),h,
                    17*sin(i*2.2),16,10*cos(i),10-4*t);
            }
            if(main)guard(7,k(293,.14,298,.76,302,.97,306,.36,309,.11),
                k(293,.026,300,.042,302,-.73,305,.075,309,.148),1.507,18,2,25,5.5);
        }else if(f<325){
            if(main){
                double h=k(310,2.412,312,2.525,315,2.741,321,2.983,324,3.02);
                cat(.5,.488+.247*h,h,0,6,0);
            }
        }else if(f<354||f>=372&&f<392||f>=408&&f<430||f>=458){
            double t=f<354?f-325:f<392?f-372:f<430?f-408:f-458;
            if(main){
                double x=k(325,.468,331,.51,338,.592,342,.389,351,.51,354,.5,372,.524,380,.42,388,.716,391,.831,
                    408,.501,411,.591,417,.395,421,.514,427,.656,429,.531,458,.693,461,.669,466,.746,
                    471,.539,475,.581,479,.54,484,.572,490,.412,494,.578);
                double y=k(325,.612,333,.589,336,.364,341,.397,345,.657,353,.673,372,.425,380,.617,384,.637,388,.46,392,.32,
                    408,.378,413,.518,419,.672,422,.546,426,.343,429,.414,458,.353,461,.389,468,.413,475,.402,479,.55,
                    485,.635,494,.634);
                double roll=k(325,9,334,-6,339,-24,344,-7,350,9,372,-62,378,-35,382,45,387,74,391,41,
                        408,58,414,20,418,-6,424,14,427,-40,429,-76,458,-49,464,-85,471,-68,476,-105,480,-206,
                        484,-318,487,-354,494,-363);
                cat(x,y,.342+.045*sin(t*.27),k(325,-92,329,28,334,146,340,314,349,329,353,299,
                    372,15,380,-142,387,-261,391,-274,408,-65,412,-162,419,-274,425,-372,429,-419,
                    458,92,465,161,472,251,476,359,481,434,489,531,494,476),8,roll);
                if(f>=448&&f<492){
                    for(int i=0;i<3;i++){
                        double u=fract28(t*.048+i/3.);
                        item(.66-.94*u,.227+.58*u,.181,-8,723*u,5.4,scene.dao);
                    }
                }
            }else{
                for(int i=0;i<7;i++){
                    double u=fract28((t+17*i)*.034);
                    double v=pow(u,.85),x=1.27-1.74*v;
                    double launch=max(0,sin(PI*(v-.34)*1.5));
                    double y=.618-.376*launch+.111*sin(i);
                    soldier(x,y,.283+.136*cos(i*2.6)+.234*launch,i,(-17-227*v)*launch);
                    if(launch>.37&&i%4==0)item(x-.081,y-.115,.224,18,737*u,7.97,scene.dao);
                }
            }
        }else if(f<372){
            if(main)cat(k(354,-.832,356,-.464,358,-.157,359,.06,362,.238,365,.449,371,.575),
                    k(354,1.08,357,1.092,362,.96,366,.919,371,.846),
                    k(354,2.077,361,1.86,366,1.595,371,1.357),k(354,-68,362,-72,365,-12,369,31,371,77),4,0);
            else guard(3,k(354,.812,359,.839,362,1.472,366,2.8),.487,2.09,63,-6,-9,7.4);
        }else if(f<408){
            if(main)cat(k(392,-1.14,395,-.494,396,-.09,397,-.076,400,.044,404,.074,407,.012),
                    k(392,.022,396,.064,399,.05,405,-.117,407,-.359),
                    1.922,-76,-3,k(392,42,396,50,402,68,407,88));
            else guard(1,k(392,.682,396,.565,400,.802,404,1.067,407,1.32),.978,1.569,50,12,
                    k(392,-6,395,-3,397,-23,401,-39,407,-65),7.8);
        }else if(f<442){
            if(main)cat(k(430,1.79,432,1.147,435,1.109,439,.86,441,.766),
                    k(430,.829,435,.228,441,.078),1.88,88,12,-52);
            else person(PIG,k(430,.555,433,.572,437,.436,441,-.69),.862,1.445,-32,-2,
                    k(430,15,435,26,441,67),7);
        }else{
            if(main)cat(k(442,.341,449,.358,452,.553,457,.689),
                k(442,.71,450,.672,453,.415,457,-.02),1.65,-25,1,k(442,7,449,-7,457,7));
            else guard(2,k(442,.655,444,.676,445,.882,450,1.702,457,2.7),.905,1.69,64,-12,-13-line(443,449)*28,8);
        }
    }
    private static double fract28(double a){return a-floor(a);}
    private void ring(){
        if(f<548){
            double t=line(495,547),r=.151+.081*t;
            if(main)cat(.51,.504,.056+.012*t,193+614*t,62,0);
            else for(int j=0;j<2;j++){
                int count=j==0?14:23;
                for(int i=0;i<count;i++){
                    double a=PI*2*i/count+.21*j+.5*t*(j==0?1:-1);
                    double rad=(r+j*.074)*(1-.229*t)+.013*sin(a*6+.24*f);
                    guard(i,.5+cos(a)*rad,.5+.84*sin(a)*rad,.043+.009*j,90*cos(a),63,
                            toDegrees(a)+86,7.4+j*.25);
                }
            }
        }else{
            if(main)cat(.51,.663,.193,16-line(548,560)*412+line(560,577)*396,4,-6*sin(.26*f));
            else for(int i=0;i<15;i++){
                double a=PI*2*i/15+.174;
                guard(i,.49+.389*cos(a),.698+.048*sin(a),.178+.029*sin(a),82*cos(a),0,-5*sin(a),9.7-2.4*sin(a));
            }
        }
    }
    private void gust(){
        if(f<689){
            if(main&&f<686)cat(.51,k(668,-.661,672,-.616,674,-.548,678,-.717,685,-.637),2.47,7,-4,1);
            if(!main&&f>=673){
                for(int i=0;i<37;i++){
                    double u=max(0,(f-672-i%4)/13),x=i*.381966%1.31-.113;
                    double h=.026+.19*pow(sin(i*14.323),6)+.17*max(0,.65-u);
                    double y=1.016-u*(1.1+.442*sin(i*18.6))-.49*sin(PI*u);
                    chunk(x+.096*u*cos(i*i),y,h*(i%5==0?1.39:.78),.63+.34*sin(i*1.23),i%5==0?3.46:5.1+.15*i,26*i+u*306,u*119,19*i,false);
                }
            }
        }else if(f<722){
            if(main&&f>=699&&f<719)cat(k(699,.51,708,.509,712,.467,716,.45,718,.535),
                    k(699,.52,708,.617,711,.58,715,.521,718,1.04),
                    k(699,.014,704,.042,707,.173,710,.419,712,.617,715,1.11,717,2.47,718,4.32),0,80,(f-699)*-44);
        }else if(f<750){
            if(main){
                cat(.509,.763,.098,f*17,11,0);
                if(f<726)guard(0,k(722,.18,724,-.125,726,-.48),.571,1.41,137,-7,-8,4.3);
                if(f>=729&&f<737||f>=743)guard(1,k(729,-.043,731,.109,733,.51,736,1.551,743,-.16,747,.21,749,.867),
                    .517,k(729,.743,731,1.11,733,2.13,736,2.86,743,.63,747,.96,749,1.79),177,7,k(730,31,734,-15,746,24,749,-7),4.6);
            }else for(int i=0;i<10;i++){
                double a=i*.629+f*.081,v=sin(a);
                guard(i,.5+.263*cos(a),.732+.063*v,.116+.027*v,72*cos(a),18,26*v,9.85+v);
            }
        }else if(f<782){
            if(main){
                // A single fractured trunk under tension, then three airborne splinters.
                double x=k(750,.256,755,.328,760,.492,766,.594,772,.634,778,.659,781,1.34);
                double y=k(750,.941,763,.927,768,.909,777,.832,781,.467);
                double roll=k(750,75,760,95,767,116,777,126,781,129);
                trunk(x,y,.971,.207,5.1,roll,13);
                for(int i=0;i<6;i++){
                    double t=line(754+i*2,779+i);
                    trunk(x-.272+.111*i,y-.056+(.22-.092*i)*t,.21+.12*(1-t),.059+i*.006,4.83,
                           roll+i*8-29,22+61*t);
                }
            }else for(int i=0;i<3;i++){
                double u=line(757+i*10,763+i*10);
                if(u<=0||u>=1)continue;
                trunk(.202+.524*u-.094*i,.874-.937*u,.64-.189*u,.086-.011*i,6,36+31*u+19*i,14);
            }
        }else if(f<818){
            if(main&&f<804)cat(k(782,.363,786,.606,793,.306,800,.43,803,.34),
                k(782,.563,789,.493,795,.546,803,.603),
                k(782,.767,789,.591,794,.398,803,.058),-42+46*sin(f*.5),10,2);
            if(!main)for(int i=0;i<5;i++){
                double a=(f-782)*.34+i*1.2566;
                chunk(.38+.472*sin(a),.62-.332*line(782,818)-.21*sin(a*.71),.047+.038*cos(a),.82,6.2+i,72*i+a*42,12,26,false);
            }
        }else if(f<925){
            if(main){
                double x=k(818,.55,824,.514,833,.492,842,.485,853,.61,861,.641,872,.514,
                    879,.393,884,.264,891,.285,899,.377,905,.441,912,.476,923,.372,924,-.646);
                person(PIG,x,k(818,.546,830,.613,837,.447,843,.453,851,.484,866,.554,
                      880,.569,896,.533,903,.58,909,.638,917,.704,924,.665),
                      .492+.105*line(894,919),k(818,168,824,136,831,36,835,196,843,277,851,246,862,357,875,421,902,436),
                      9-12*line(893,916),k(818,0,831,13,837,11,847,-4,863,-8,873,-17,882,-6,902,-8,916,73,924,87),6.3);
                if(f<866)for(int i=0;i<2;i++){
                    double s=i==0?1:-1;
                    guard(i+2,.52+s*(.141+.062*cos(f*.29)+.072*line(824,854)),.63+.012*sin(f*.445+i),.449,156+34*s,11,6*s,5.1-i*.4);
                }
            }else if(f<890){
                for(int i=0;i<10;i++){
                    double t=(f-869-i*.4)*.076;
                    double run=t<=0?0:1.367*t;
                    double x=.457+.209*sin(i*2.04+.058*f)+run;
                    guard(i,x,.509+.063*cos(i*7.36)+.026*sin(f*.63+i*.41),.378+.126*cos(i),
                        f<852?166+31*cos(i*47.6):-93+87*cos(i*.071+f*.31),14,15*sin(i+t*7),7.66+.2*i);
                }
            }
        }else if(f<950){
            if(main)tiger(.504,k(925,.532,930,.502,934,.597,937,.548,946,.564),.783,
                k(925,13,929,0,933,9,936,-3,944,0),k(925,4,929,-3,933,17,936,3),0);
        }else if(f<1005){
            if(main)tiger(k(985,.589,990,.473,995,.51,1004,.48),.528,.823,
                    k(985,28,988,41,996,13,1000,-3,1004,-7),k(985,19,993,9,997,0),-9+4*sin(f*1.41));
        }else if(f<1053&&main){
            double x=k(1005,.581,1006,.857,1007,.919,1008,.453,1010,.267,1012,.083,1015,.29,1017,.523,
                    1028,.522,1033,.469,1038,.52,1048,.495,1052,.626);
            double h=k(1005,.456,1006,.76,1008,1.971,1010,2.018,1012,1.006,1015,.503,1017,.353,
                    1020,.014,1024,.014,1026,.134,1030,.439,1036,.441,1041,.485,1049,.409,1052,.633);
            if(f<1019||f>=1026)cat(x,.508,h,k(1005,61,1013,-67,1017,43,1028,81,1034,41,1040,4,1043,-62,1047,35,1052,-32),5,5*sin(f*.617));
        }
    }

    // The boot insert keeps both contacts pinned. In the portrait the head recoils in three
    // drawings, tilts towards the sword and then comes down hard on the last syllable.
    // Ground-level insert. The original robe hid the entire calf in this focal length.
    // Use two stepped solid shoes with a pitched instep and separate shin wraps.
    private void bootTier(VertexConsumer mesh,double top,double bottom,double half,double depth,
                          double slide,int light,int face,int flank,int dark){
        double x=half*.695,z=depth*.664;
        double[] xs={-x,x,half,half,x,-x,-half,-half};
        double[] zs={depth,depth,z,-z,-depth,-depth,-z,z};
        for(int i=0;i<8;i++){
            int j=(i+1)&7;
            int shade=i==0?face:i==7?light:i==1?flank:dark;
            v(mesh,xs[i],top,slide+zs[i],shade);
            v(mesh,xs[j],top,slide+zs[j],shade);
            v(mesh,xs[j],bottom,slide+zs[j],shade);
            v(mesh,xs[i],bottom,slide+zs[i],shade);
            v(mesh,0,top,slide,light);
            v(mesh,xs[j],top,slide+zs[j],light);
            v(mesh,xs[i],top,slide+zs[i],light);
            v(mesh,0,top,slide,light);
        }
    }
    private void planted(boolean near){
        double t=(f-1142)/30.,jolt=.004*sin(f*2.14);
        place((near?.294:.77)+.012*t+jolt,near?.691:.569,near?5.58:7.06,near?1:.804,
            near?5:-9,7,near?-17:13);
        var mesh=buf.getBuffer(RenderType.entityCutoutNoCull(METAL));
        bootTier(mesh,-1.032,-.481,.225,.242,0,0x9584d0,0x60409e,0x492b82,0x352068);
        bootTier(mesh,-.572,-.398,.249,.259,0,0x9378cd,0x7256b5,0x52348e,0x48297e);
        bootTier(mesh,-.403,-.334,.217,.243,0,0x9b83da,0x6951a1,0x432d77,0x2f205e);
        bootTier(mesh,-.349,-.277,.166,.181,0,0xffce58,0xdfaa2d,0xc08c25,0x8d5b29);
        bootTier(mesh,-.281,-.171,.159,.174,0,0xf7c14e,0xd8a130,0xb07618,0x995b21);
        bootTier(mesh,-.176,-.126,.155,.184,0,0xffcc50,0xe3a735,0xb9791f,0x895923);
        bootTier(mesh,-.142,.007,.159,.188,0,0xf0b43b,0xd59927,0xa8661e,0x81501c);
        bootTier(mesh,-.201,-.116,.137,.217,.117,0xaf4a44,0x962435,0x772432,0x481e2f);
        bootTier(mesh,-.12,-.027,.166,.281,.123,0xa73840,0x882337,0x681f2c,0x481c24);
        bootTier(mesh,-.036,.071,.182,.338,.154,0x90333a,0x732131,0x571623,0x401825);
        bootTier(mesh,.064,.104,.186,.347,.154,0x4c2024,0x451827,0x33151e,0x26131a);
        ps.popPose();
    }
    private void defiance(){
        if(f<1205){
            if(f>=1142&&f<1172){
                if(main){planted(false);planted(true);}
                else for(int i=0;i<21;i++){
                    double u=(f-1142)*.15+i*.91;
                    double x=(i%2==0?.254:.803)+(.208-.023*line(1142,1172))*cos(i*2.093)+.0034*sin(u*6);
                    double y=(i%2==0?.686:.561)+.075*sin(i*2.093);
                    chunk(x,y,.034+.013*cos(i*18),1.56,4.5+.061*i,24*cos(u),8,3*i,false);
                }
            }else if(main){
                double h=k(1082,.839,1084,.899,1088,.914,1090,.817,1096,.787,1105,.837,1111,.827,1141,.811,1172,.844,1191,.845,1204,.853);
                double duck=k(1082,8,1084,4,1089,-3,1096,4,1103,-3,1112,2,1140,3,1175,4,1196,0);
                tiger(.516+.005*sin(f*.447),.539+.008*cos(f*1.837),h,
                      k(1082,-17,1087,-29,1092,-12,1097,-28,1103,-32,1138,-26,1196,-25),duck,
                      k(1082,2,1084,-5,1089,-11,1094,-4,1102,-14,1129,-9,1192,-7)+2*cos(f*.367));
            }
        }else if(main){
            double h=k(1205,1.94,1209,1.88,1216,2.04,1220,2.23,1228,2.08,1235,1.912,
                       1241,2.197,1247,2.328,1252,2.472,1258,2.514,1261,2.551);
            double turn=k(1205,-12,1208,30,1212,26,1217,19,1221,6,1226,-3,1230,9,1236,4,1242,2,1254,-2,1257,29,1261,32);
            double bank=k(1205,4,1207,18,1211,15,1217,23,1219,8,1223,2,1229,-3,1233,8,1237,5,1241,0,1255,-3,1258,-14,1261,-16);
            double tilt=k(1205,17,1208,-2,1216,-6,1219,-14,1229,-9,1233,16,1237,6,1241,1,1253,19,1257,4,1261,0);
            tiger(.518+.0055*bank+.005*cos(f*1.74),.529+h*.236+.008*sin(f*.93)-.201*line(1246,1252)+.144*line(1254,1258),h,turn,tilt,bank);
        }
    }
    private void rank(double t){
        for(int i=0;i<5;i++){
            double angle=1.256637*i+t;
            double h=.573+.101*sin(angle);
            person(CAT,.502+.327*cos(angle),.593+.024*sin(angle)+.013*sin(i+.2*f),h,
                    -9-9*cos(angle),-2,3*cos(angle),8.34-1.39*sin(angle),1288);
        }
    }
    private void ten(){
        if(f>=1342)return;
        if(!main){rank((f-1262)*.073);return;}
        double yaw=k(1262,22,1264,-58,1267,-32,1269,3,1273,2,1275,-19,1278,-8,1284,0,
                  1291,0,1294,-31,1296,-56,1298,-129,1300,-196,1302,-223,1304,-302,1306,-348,
                  1308,-360,1310,-371,1314,-374,1318,-350,1320,-232,1322,-192,1324,-204,1325,-247,1329,-341,1338,-351);
        double x=k(1262,.514,1265,.508,1267,.495,1270,.525,1274,.515,1278,.469,1281,.488,1291,.486,
                   1294,.505,1298,.509,1302,.542,1306,.49,1312,.505,1318,.482,1322,.509,1324,.513,1336,.491);
        double y=k(1262,.674,1265,.665,1268,.673,1276,.642,1281,.649,1292,.657,1296,.67,1303,.702,
                   1313,.652,1320,.693,1324,.635,1334,.654);
        double h=k(1262,.533,1268,.546,1276,.559,1280,.572,1294,.565,1298,.627,1306,.557,1313,.55,1320,.567,1327,.588,1338,.572);
        cat(x,y,h,yaw, k(1262,4,1265,14,1271,1,1289,1,1297,15,1307,-4,1318,15,1327,-7,1335,-13),
            k(1262,6,1264,13,1269,-1,1274,-9,1277,8,1283,2,1291,0,1295,-6,1298,-2,1301,5,1306,0,1312,11,1321,8,1325,-5,1331,10));
    }

    // Three wind speeds: boulders turn over the lens, twigs go past at ground
    // level, and the last few leaves follow the column high above the clearing.
    private void roots(boolean later){
        double t=f-(later?1658:1556);
        if(main){
            for(int i=0;i<(later?4:6);i++){
                double u=(t-(later?i*4:4+i*7))/(later?15:13);
                if(u<0||u>1.26)continue;
                double x=(i%2==0?1.18:-.23)+(i%2==0?-1:1)*u*1.26;
                double y=.96-.64*sin(u*PI*.77)-.14*i/4.;
                double h=.28+.47*sin(u*PI*.79)+.026*i;
                double bank=(later?29:86)+63*sin(6*u+1.6*i);
                trunk(x,y,h,.193+.078*cos(i*3.2),2.92+i*.131,bank,13+51*cos(u*5.7));
            }
            if(!later){
                guard(1,k(1556,.12,1558,.17,1565,1.05,1570,1.58,1579,-.66,1581,.288,1585,.397,1587,.54,1589,1.61),
                      k(1556,-.16,1559,.92,1568,1.63,1574,1.57,1578,-.96,1586,-.312),.942,78,-36,t*19,4.7);
                if(f>=1590)guard(6,.11+.12*(f-1590),-.12+.13*sin(f*.355),.973,164,30,-74-t*23,4.9);
            }
        }else{
            for(int i=0;i<17;i++){
                double u=(i*.381+t*(.044+i%4*.005))%1;
                double x=1.285-u*1.57;
                double y=.967-.846*u+.275*cos(i*.807+u*4.1);
                chunk(x,y,.043+.037*(i%4),.72,6.41+i*.17,u*431+i*119,24+u*271,i*14,i%3==0);
            }
            double k=line(later?1659:1558,later?1672:1569);
            trunk(.661+.295*k,.36-.3*k,1.77,.233,7.25,14+65*k*k,21);
        }
    }
    private void caught(double t){
        // Same flight seen from the edge of the wood, then from within the vortex.
        boolean inner=f>=1822;
        if(main){
            if(t<17){
                double s=Math.clamp((t-1.73)/15.27,0,1);
                person(PIG,-.31+1.49*s,.53-.184*s+.096*sin(t*.48),.464+.238*s,
                        55+153*s,11-18*s,28-64*s,5.77);
            }else if(t<29){
                double s=(t-17)/12.;
                guard(9,-.164+.413*s,.901-.653*s,.69-.35*s,58-112*s,8,-51+37*s,5.68);
            }
            if(t>=22&&t<36){
                double size=k2(t,22,28,.68,1.45)+k2(t,28,34,0,.59);
                double x=k2(t,22,30,-.064,.423)+k2(t,30,36,0,.549);
                double y=k2(t,22,28,1.63,.97)-k2(t,28,32,0,.89)-k2(t,32,36,0,.879);
                double turn=k2(t,22,27,12,-7)+k2(t,28,34,0,36);
                person(16,x,y,size,turn,-4,-21-6*sin(t*.29),4.92);
            }
            if(t>=34&&t<50){
                double u=(t-34)/16;
                person(BULL,-.348+1.696*u,.866-1.05*u,.711+1.134*u,19-46*u,3,-18-39*u,4.64);
            }
        }else{
            if(t<20)guard(5,.14-.082*t,.851-.01*t,.467,-7,12,15+t*19,8.3);
            if(t>12&&t<25)guard(1,1.069-.041*(t-12),.63-.084*(t-12),.516,39,1,-43*t,6.03);
            if(t>=34&&t<47)guard(3,1.361-.087*(t-34),.54+.16*sin(t*.2),.551,126,22,-132,6.642);
            if(t>40)guard(10,.574-.075*(t-42),.88-.041*(t-42),1.247,52,18,-43,6.329);
            if(!inner)for(int i=0;i<9;i++){
                double u=(.11*t+.46*i)%1;
                chunk(1.37-1.764*u,.38+.49*sin(i*12+.007*t),.048+.012*(i%5),.51,7+sin(i),74+13*i,22+i*9,t*12,false);
            }
        }
    }
    private void drawnIntoSky(double t){
        if(main){
            cat(.522,.757,.058,22*t,0,15);
            return;
        }
        double a0=t*.84;
        for(int i=0;i<3;i++){
            double a=a0+2.094*i;
            double h=.089+.022*cos(a*4.7);
            guard(1+i,.52+.053*cos(a),.745-.31*pow(.4+.43*sin(a),4),h,
                      146*sin(a),17,347*cos(a*1.56),7.94+sin(a));
        }
        if(t<10)guard(5,.51+.294*sin(t*.421),.2+.021*t,.21+.087*cos(t*.6),152*t,-10,36*t,7.14);
        if(t>=2&&t<=15){
            double v=(t-2)/13.;
            guard(2,-.205+1.341*v,.237-.042*sin(t*.77),.364+.361*cos(v*PI+.61)+.222,131+14*t,21,82+31*t,4.06);
        }
        if(t>=8&&t<24){
            double u=(t-8)/16.;
            guard(8,1.31-.81*u,.356-.246*u,.046+.812*exp(-pow((u-.41)*6.1,2)),181,9,202-215*u,3.55);
        }
        for(int j=0;j<5;j++){
            double u=(j*.311+t*.0337)%1;
            double x=.508+.587*cos(7.301*u+j*.356);
            double y=.838+.125*sin(5.88*u)+.192*sin(j*.1+u*2.17);
            double len=.083+.558*pow(sin(u*PI),4);
            trunk(x,y,len,len*.444,5.04+.54*j,75+u*174,8+j*31+73*u);
        }
    }
    private void suction(){
        if(f<1604)roots(false);
        else if(f<1658)caught(f-1604);
        else if(f<1685)roots(true);
        else if(f<1736){
            if(main)tiger(k(1685,.431,1689,.485,1697,.525,1702,.441,1709,.519,1718,.544,1724,.468,1735,.426),
                k(1685,.734,1690,.722,1700,.754,1713,.736,1718,.687,1728,.702,1735,.732)+.011*sin(f*1.09),
                1.416+.046*sin(f*.311),k(1685,25,1693,9,1699,1,1708,-3,1716,11,1721,-9,1726,22,1732,37,1735,31),
                6+3*sin(.297*f),k(1685,-9,1695,-15,1702,-9,1713,-3,1724,-5,1732,7));
        }else if(f<1798){
            if(!main)for(int i=0;i<9;i++){
                double u=(.07*f+.581*i)%1;
                chunk(1.157-1.352*u,.628+.296*sin(i*4.89+.074*f),.026+.009*sin(f*.341+i*16),
                      .326,7.37,131*u+25*i,i*15-f*11,i*35,true);
            }
        }else if(f<1822)drawnIntoSky(f-1798);
        else caught(k(1822,9,1826,14,1831,22,1833,23,1837,26,1841,30,1845,34,1848,38));
    }
    private void invert(){
        double h=k(1848,.758,1851,.793,1856,.745,1863,.637,1867,.628,1873,.742,
                1876,.706,1881,.702,1887,.713,1894,.751,1901,.809);
        double y=k(1848,.466,1855,.451,1861,.421,1864,.479,1871,.472,1875,.451,1878,.354,1880,.336,1882,.273,1887,.258,1896,.337,1901,.354);
        // First three spins around the torso, a forward tuck towards camera,
        // then a LEFT-facing roll into the inverted hold. Angles are unwrapped
        // through the turn, avoiding a long backward spin across 0/360.
        double yaw=k(1848,-57,1849,-57,1850,-176,1852,-364,1854,-374,1855,-425,
                  1856,-539,1858,-541,1860,-691,1862,-734,1864,-739,1866,-754,1867,-788,
                  1869,-801,1870,-823,1872,-841,1874,-839,1875,-837,1876,-848,1878,-895,
                  1884,-904,1885,-966,1887,-966,1888,-1069,1889,-1087,1890,-1147,1892,-1240,1894,-1261,1895,-1396,
                  1897,-1535,1898,-1558,1901,-1613);
        double pitch=k(1848,-4,1857,6,1860,28,1862,86,1863,105,1864,111,1865,109,1867,94,1869,61,
                  1871,33,1873,13,1876,7,1883,-7,1890,9,1901,-4);
        double spin=k(1848,-3,1856,0,1862,5,1864,-8,1866,-13,1870,16,1872,11,1873,17,
                  1874,61,1875,87,1876,124,1877,159,1878,178,1882,182,1889,178,1901,180);
        if(main)cat(.499+.022*sin(f*.65),y,h,yaw,pitch,spin);
        else{
            if(f>=1852&&f<1870)for(int i=-1;i<=1;i+=2){
                double dx=k(1852,.046,1855,.263,1859,.367,1865,.339,1870,.166);
                person(CAT,.51+i*dx,k(1852,.852,1856,.529,1862,.147,1868,-.19),.587,142+i*38,3,11*i,8.21,1856);
            }
            if(f>=1865){
                // The echo follows the last exposed pose. In the inverted hold its
                // wrists drop almost to the lower third, keeping it clear of the live blade.
                double shadow=k(1865,.617,1871,1.238,1877,1.17,1881,1.16,1884,1.125,1888,.881,1895,1.233,1901,1.24);
                double y2=k(1865,.139,1870,.186,1873,.226,1875,.359,1877,.626,1879,.651,1881,.451,
                            1884,.398,1888,.552,1891,.426,1895,.345,1901,.412);
                double steady=k(1865,0,1875,0,1878,1,1883,1,1886,0);
                float lag=(float)max(1848,f-3+steady*2.7);
                person(CAT,.5+.03*cos(f*.32)*(1-steady),y2,shadow,yaw-27*(1-steady),
                      pitch,spin+9*(1-steady),8.66,lag);
            }
        }
    }
    private void encircle(){
        if(f<1902)invert();
        else if(f<1980)drawnIntoSky((f-1962)*1.237);
        else if(f<2008)caught(k(1980,4,1986,16,1993,22,1995,24,1999,28,2004,34,2008,38));
        else if(main)tiger(.501+.028*sin(.831*f),.887+.009*sin(1.77*f),1.923,1.6+3*cos(.47*f),-2,3*sin(f*.72));
    }

    private void descent(){
        if(f<2047){
            double u=line(2025,2046);
            double turn=k(2025,28,2027,103,2030,187,2033,297,2036,365,2039,541,2042,662,2046,714);
            if(main)cat(.384+.269*u,.397+.276*u,.728+.051*u,turn,-14,-145-4*sin(f*.694));
            else for(int j=0;j<3;j++)
                person(CAT,.337+.271*u-.076*j,.342+.261*u-.076*j,1.093-.133*j,turn-j*37,-7,-148,8+j,max(2025,f-j-1));
        }else if(f<2096){
            drawnIntoSky((f-2047+3.04)%21.71);
        }else if(f<2135){
            if(!main&&f>2109)return;
            double size=k(2096,1.69,2098,1.93,2101,2.29,2104,2.88,2106,3.62,2109,4.49,2113,5.62,2117,6.1,2128,6.21,2134,6.42);
            double x=.509+.036*line(2096,2106)-.045*line(2105,2111);
            // The camera chases the chin, not the hips. The forward lean and pitch change
            // at the same time as the focal distance, without stretching the face itself.
            double center=k(2096,.297,2099,.286,2103,.254,2105,.235,2107,.215,2111,.181,2118,.173);
            double y=.5+size*center;
            double nod=k(2096,2,2099,9,2103,5,2105,-9,2107,-18,2110,-16,2115,-12);
            if(main)cat(x,y,size,-3,nod,k(2096,0,2108,0,2116,5,2129,7,2134,5));
            else person(CAT,x-.016,y-.094,size*1.05,8,nod-6,1,8,max(2096,f-2));
        }else if(f<2162){
            if(!main){rank(.133*(f-2135));return;}
            double x=k(2135,.548,2138,.512,2143,.494,2147,.482,2152,.511,2161,.501);
            cat(x,.537,.733,k(2135,116,2138,111,2143,102,2147,96,2150,76,2154,71,2157,69,2161,79),
               -9+15*line(2144,2157),k(2135,23,2140,22,2145,26,2148,4,2155,-14,2160,-17));
        }else if(f<2188){
            if(main)return;
            double t=f-2162;
            guard(8,k(2162,.184,2166,.529,2172,.627,2176,.534,2185,.839),
                    .324+.154*sin(.298*t),.192+.16*cos(.358*t),t*34,-31,63*t,5.64);
            for(int i=0;i<5;i++){
                double u=(t*.048+i*.334)%1;
                double angle=u*6.28;
                trunk(.54+.867*cos(angle),.881+.13*sin(angle*2),.212+.417*sin(PI*u),.181,4.61+.223*i,
                       t*21+i*70,32+47*sin(angle*2.47));
            }
            for(int i=0;i<3;i++){
                double u=(t*.045+i*.369)%1;
                guard(i,.581+.776*cos(u*6.28),.485+.245*sin(u*6.28),.114+.553*pow(sin(u*PI),3),
                     96*cos(t*.25+i),41,i*132+31*t,5.6+i);
            }
        }else if(main){
            tiger(.497+.012*sin(f*1.69),k(2188,.812,2191,.834,2200,.85,2203,.763,2207,.751)+.042,1.866,
                  4*sin(.72*f),k(2188,-4,2201,0,2203,12,2208,11),3*sin(f*.891));
        }
    }

    private void breakThrough(){
        if(f<2215)return;
        if(f<2257){
            double y=k(2215,.71,2216,.759,2217,.561,2218,.566,2222,.538,2226,.482,2232,.47,
                       2234,.461,2235,.769,2236,.693,2239,.664,2242,.613,2253,.682);
            double yaw=k(2215,172,2217,91,2219,43,2220,2,2222,5,2225,12,2233,-3,2234,-71,2235,-96,2236,-202,2238,-331,2242,-359,2253,-367);
            double roll=k(2215,-6,2219,4,2221,0,2223,-9,2226,1,2232,2,2234,1,2235,-177,2236,-179,2245,-180);
            double tilt=k(2215,16,2218,9,2221,3,2224,-21,2229,-37,2232,-29,2233,-17,2236,0,2240,7,2252,-3);
            double h=k(2215,.582,2217,.654,2219,.658,2220,.598,2222,.643,2225,.513,2231,.431,2234,.506,2236,.474,2241,.468,2252,.419);
            if(main)cat(.494+.014*sin(f*.612),y,h,yaw,tilt,roll);
            else if(f>=2242){
                // The two looming figures remain upright while the lead turns
                // head first. The left shoulder crosses the lens on frames 2247 and 2252.
                if(f<2252 || f>=2254){
                    double x=k(2242,.511,2243,.532,2244,.49,2246,.471,2247,-.217,2248,-.091,2250,.064,2251,.213,
                               2254,.466,2256,.401);
                    double size=k(2242,.995,2244,1.47,2246,1.66,2247,2.43,2248,2.579,2251,1.77,2254,1.377,2256,1.508);
                    person(CAT,x+.024*cos(f*1.27),.557,size,-21,11,18,8.28,2219);
                    if(f>=2245&&f<2252)person(CAT,1.027-.071*(f-2246),.597,size*.856,16,8,-11,8.84,2217);
                }else person(CAT,.32,-.511,2.82,102,0,69,9.2,2225);
            }
        }else if(f<2279)castOff(f-2257);
        else if(f<2304){
            // His face is still toward the camera when the vertical beam parts.
            // Only the shoulder line turns. The shout and the high knee stay in view.
            double h=k(2279,.426,2281,.458,2285,.616,2288,.726,2290,.733,2298,.698,2303,.683);
            if(main)cat(.502+.004*cos(f*.865),k(2279,.564,2282,.538,2285,.553,2293,.523,2303,.526),h,
                 k(2279,-8,2281,-12,2282,-16,2284,-8,2286,-4,2288,-15,2294,-7,2299,-11,2303,-8),
                 k(2279,-3,2282,-5,2285,1,2292,-1,2301,-2),1.5*sin(f*.37));
            else if(f>=2282&&f<2296)person(CAT,.496,.487,.861,-6,-6,1,8.42,2285);
        }else if(f<2323){
            burst();
        }else{
            if(f<2332)castOff(f-2323+14);
            if(!main)thrownWood(f-2323);
        }
    }
    private void burst(){
        // From the sword's POV the crowd turns into a succession of distinct silhouettes.
        // There are three held pairs, one close pass right at the lens, then a gap.
        if(main){
            if(f>=2307&&f<2316){
                double h=k(2307,.217,2308,.256,2309,.301,2311,.389,2313,.91,2314,.989,2315,1.1);
                guard(1,k(2307,.546,2309,.414,2311,.49,2313,.650,2315,.91),
                     k(2307,.62,2308,.652,2310,.559,2312,.478,2315,.52),h,
                     k(2307,24,2311,7,2313,32,2315,66),-8,k(2307,-25,2310,35,2313,69,2315,104),4.73);
            }
            if(f>=2308&&f<2314)guard(6,k(2308,.902,2311,.758,2313,1.26),.627,.617+.087*(f-2308),-27,16,75-7*(f-2308),4.4);
            if(f>=2308&&f<2317)guard(4,k(2308,-.09,2311,.108,2314,-.16,2316,-.52),
                .62+.135*sin((f-2308)*.672),.723+.067*(f-2308),32,11,-92+12*(f-2308),4.26);
            if(f>=2314&&f<2318)guard(0,k(2314,.456,2315,.4,2316,.805,2317,1.24),
                k(2314,.775,2315,.792,2316,.573,2317,.34),k(2314,1.32,2315,1.37,2316,.571,2317,.398),
                4,-4,6-(f-2314)*17,3.84);
            if(f>=2316){
                guard(2,.52+.031*(f-2316),.325-.063*(f-2316),.178+.009*(f-2316),33,16,137+22*(f-2316),6.93);
                if(f>=2318)guard(3,.435+.024*(f-2318),.65+.08*sin(f*.93),
                       k(2318,.176,2321,.249,2322,.832),27,4,16+21*(f-2318),5.25);
            }
        }else if(f>=2305){
            double t=f-2304;
            for(int j=0;j<16;j++){
                double a=j*2.395,u=(t*.073+.263*j)%1;
                chunk(.5+.779*u*cos(a),.508+.66*u*sin(a),.012+.108*u,.31,4.08+3.2*u,
                      86+j*13+t*29,7*t+j*26,11*j,true);
            }
            for(int i=0;i<3;i++){
                double x=k(2305,.33,2308,.004,2311,-.31,2314,-.56,2317,-.43,2322,.239);
                trunk(x-.11*i,.297+.085*i,.54+.086*i,.029,6.38+i*.71,-23+8*i,13);
            }
            if(f>=2316&&f<2322)chunk(.189+.083*(f-2316),.803+.069*(f-2316),.238,1.87,7.57,17,-7,9,true);
        }
    }
    private void castOff(double t){
        if(main){
            if(t>1&&t<14){
                double a=(t-1)*.085;
                guard(1,kickX(a),.573+.071*sin(a*8),.143+1.034*a,
                        23+98*a,-32+26*a,17-113*a,3.82);
            }
            if(t>2&&t<13){
                double s=(t-2)*.107;
                guard(6,.761-.664*sin(PI*s),.48+.148*cos(PI*1.56*s),.15+.728*s,
                        44*s,19,63*s*4.87,4.15);
            }
            if(t>7&&t<21)guard(3,.486+.032*(t-7),.571-.193*sin(.711*t),
                        k2(t,8,16,.34,.917),-23,23,-28+17*t,4.77);
            if(t>11&&t<23)guard(4,.375-.021*(t-11),.456+.201*cos(.563*t),
                        .142+.045*(t-11),103+14*t,21,28*t,5.36);
            if(t>=10&&t<14){
                double rush=(t-10)*.3333;
                guard(0,.561+.333*rush,.576,.84+.53*rush,11,1,-8,3.595);
            }
        }else{
            for(int i=0;i<6;i++){
                double angle=i*2.399+1.1;
                double u=max(0,(t-.883*i)/16);
                guard(i,.513+.723*u*cos(angle),.592+.487*u*sin(angle),.077+u*.359,
                    i*83+16*t,32*sin(t),17*t+i*34,8.41-i*.251);
            }
        }
    }
    private static double kickX(double u){return .577+.364*sin(u*4.83);}
    private static double k2(double f,double start,double end,double a,double b){
        return a+(b-a)*max(0,min(1,(f-start)/(end-start)));
    }
    private void thrownWood(double t){
        for(int i=0;i<7;i++){
            double u=(t-i*1.66)*.074;
            if(u<0||u>1.177)continue;
            double x=.521+u*.876*cos(i*2.14);
            double y=.542+u*.504*sin(i*2.14)+u*u*.27;
            trunk(x,y,.081+1.031*u,.041+.362*u,3.631+i*.552,273*u+i*7,19+151*u);
        }
        if(t>11){
            double u=(t-11)/17;
            trunk(k(2334,.452,2338,.253,2343,.549,2345,.918,2348,.544,2350,.197,2351,-.064),
                  k(2334,.917,2339,.914,2343,.686,2345,.299,2348,.501,2351,.346),
                  .571+1.214*u,.36+.45*u,3.281,k(2335,49,2337,78,2341,49,2344,-18,2347,81,2350,37),
                  k(2335,-9,2339,76,2343,95,2346,32,2348,19,2351,77));
        }
    }
    private void aftershock(){
        if(f<2447)return;
        if(f<2524){
            if(!main){
                if(f<2507){
                    double disturb=.043*line(2470,2498);
                    chunk(.237+.02*cos(f*.08),.961-disturb,.309,.893,4.45,27,33,53,false);
                    chunk(.114,.981-disturb,.206,.764,4.76,27,41,7,false);
                    chunk(.326,.979-disturb,.228,.762,4.32,-3,22,31,false);
                }
                if(f>=2494)for(int i=0;i<7;i++){
                    double u=(f-2494-i*2)/14.24;
                    if(u>=0&&u<=1.18)chunk(.5+.782*cos(i*2.17)*u,.581-.163*u+.767*u*sin(i*2.99),
                        .081+.266*u,.727,4.514+i*.65,72*u+i*54,147*u,15*i,false);
                }
                if(f>=2503)trunk(k(2503,.324,2506,.054,2510,-.16,2514,.137,2518,.876,2523,.24),
                       k(2503,.923,2506,.319,2512,.09,2518,.408,2523,.598),1.03,.375,4.87,f*26,54*sin(f*.62));
            }else if(f>=2496){
                double u=line(2496,2504);
                if(f<=2504)guard(3,.591-.095*u,.321+.274*u,.172+1.577*u*u,-19+13*u,9,149-108*u,3.027);
                if(f>=2507&&f<2515)guard(9,.441,.171-.126*(f-2507),.614+.061*(f-2507),
                    31,29,171-12*(f-2507),3.442);
                if(f>=2512)guard(1,.417+.097*cos(f),.41-.197*sin(.52*(f-2512)),.243+.679*line(2512,2523),
                    54+(f-2512)*14,13,129-32*(f-2512),3.621);
            }
        }else if(f<2554){
            double t=f-2524;
            if(!main){
                if(t<11)trunk(.313+.079*t,.826-.126*sin(t*.63),.998,.494,3.86,43+t*38,68*sin(t*.718));
                if(t<10)trunk(1.148-.029*t,.078+.069*t,1.104,.449,4.24,115-t*17,72*cos(t*.869));
                if(t<12)item(.124+.059*t,.91-.103*t,.456,t*23,t*28,3,scene.dao);
                if(t>8)for(int i=0;i<6;i++){
                    double u=max(0,(t-8-i*.811)*.087);
                    guard(i,.473+.562*cos(i*3.56)*u,.559+.372*u*sin(i*3.56),.064+.331*u,
                           41*t,-22,51*t+i*19,5.1+i*.48);
                }
            }else if(t>=12){
                double u=line(2536,2553);
                guard(7,.474+.184*sin(u*7.04),.477+.229*cos(t*.58),.152+1.419*pow(u,4),
                     37*cos(t*.51),7,123-158*u,3.49);
            }
        }else if(main){
            double u=f-2554;
            if(u<11)guard(0,k(2554,-.189,2556,.395,2558,.663,2560,.622,2564,.202),.527-.048*u,.871+.531*cos(u*.712),
                       137+u*9,8,46-12*u,4.318);
            if(u>9)for(int i=0;i<3;i++){
                double t=(u-9-i*3.72)/9;
                if(t>=0&&t<1.16)guard(i+2,.421+(i-1)*.218,.789-1.137*t,.226+.584*t,
                    t*242,33*sin(t*7),24-211*t,4.525+i*.881);
            }
            if(u>19)trunk(.142+(u-19)*.058,.817-.223-.053*sin(.511*u),.664,.213,3.055,87+u*11,16);
        }else{
            for(int j=0;j<11;j++){
                double u=(f-2554-j*.62)/17;
                double x=.135+.197*(j%5)+.088*(j/5)+.024*cos(.289*f+j);
                guard(j,x,.668+.033*(j/5)-.162*max(0,u-.39),.423+.098*(j/5),
                    112-117*line(2555,2564),18,32*sin(u*7),9.41-.224*j);
            }
            if(f>=2557)for(int i=0;i<4;i++){
                double u=(f-2557-5*i)/10;
                if(u<1.1&&u>0)trunk(.112+.737*u,.714-.564*u,.743,.227,5.423+i*.24,77+101*u,33);
            }
        }
    }
}
