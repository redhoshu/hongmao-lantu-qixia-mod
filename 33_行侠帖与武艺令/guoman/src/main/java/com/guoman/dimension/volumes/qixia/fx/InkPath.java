package com.guoman.dimension.volumes.qixia.fx;

import static java.lang.Math.*;

/** Nine families of blade calligraphy. The axis runs from the grip to the confirmed contact. */
public enum InkPath {
    FIRE(0xff431c,0xffca48,3), ICE(0x1bafff,0x8fffff,6), RAIN(0x5e79ff,0x77eaff,5),
    PURPLE(0xb842ff,0xff83cd,4), THUNDER(0xff8d12,0xfbf753,3), FLASH(0x386bff,0x88faff,3),
    WIND(0x66de36,0xc9f882,3), SHADOW(0xe72166,0xb766ef,4), CHORUS(0xf3bf44,0x52eeff,5);
    public final int tint,light,lanes;
    InkPath(int tint,int light,int lanes){this.tint=tint;this.light=light;this.lanes=lanes;}
    public static InkPath of(String art){
        return switch(art.split("\\.",2)[0]){
            case "changhong","huowu"->FIRE;
            case "bingpo"->ICE;
            case "yuhua"->RAIN;
            case "ziyun"->PURPLE;
            case "benlei"->THUNDER;
            case "qingguang"->FLASH;
            case "xuanfeng"->WIND;
            case "mojiao","shexing"->SHADOW;
            case "combo"->art.contains("changhong")?FIRE:art.contains("xuanfeng")?WIND:CHORUS;
            default->CHORUS;
        };
    }
    @FunctionalInterface public interface Dot{void at(double t,double x,double y,int color,float size);}
    public void draw(String art,double t,int lane,Dot out){
        double edge=sin(PI*t),u=lane-(lanes-1)*.5;
        double spin=lane*2*PI/lanes,phi=spin+t*PI;
        double twist=sin((art.hashCode()&31)*.195)*.36;
        double x=0,y=0;
        switch(this){
            case FIRE->{x=.83*u+.27*sin(6*t+u);y=.22+u*.42-.58*cos(t*PI)+.19*sin(9*t+spin);}
            case ICE->{double fold=1.13*(1-.29*abs(sin(t*PI*3)));x=fold*cos(phi*.34+spin*.66);y=fold*sin(phi*.34+spin*.66);}
            case RAIN->{x=.48*u+.26*cos(6*t+u);y=1.36*(1-t)+.16*sin(PI*3*t+u)-.16*u;}
            case PURPLE->{x=.85*sin(2.2*phi+twist);y=.88*cos(2.2*phi+twist);}
            case THUNDER->{double j=floor(t*14),f=t*14-j;double zig=(1-f)*sin(7.98*j+spin)+f*sin(7.98*(j+1)+spin);
                x=u*.62+zig*.29;y=zig*.46+.18*u;}
            case FLASH->{x=.61*u+.35*sin(PI*t*2);y=.33*u-.49*cos(PI*t*2);}
            case WIND->{x=cos(phi+3*PI*t)*1.28;y=sin(phi+3*PI*t)*.55+.28;}
            case SHADOW->{x=u*.58+.38*sin(7*t);y=.6*sin(11*t+spin)+.18*u;}
            case CHORUS->{x=cos(phi*1.5)*1.12;y=.65*sin(phi*1.5)+.35;}
        }
        out.at(t,edge*(x*cos(twist)-y*sin(twist)),edge*(x*sin(twist)+y*cos(twist)),lane%2==0?tint:light,(float)(.042+.045*edge));
    }
}
