package com.guoman.dimension.volumes.qixia.chord;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Shared 20 Hz score for real players only. The story theatre has its own clock. */
public final class Chord {
    private Chord() {}
    public static final int LIMIT=7, RANGE=100, CALL=100, INJURY=600, HOLD=20;
    public static final int LIFT=30, FOCUS=76, FALL=96, STRIKE=126, END=142;
    public static final byte ASK=0, JOIN=1, LEAVE=2, BREAK=3;
    public static final byte INVITE=1, FLIGHT=2, HIT=3, STOP=4, WOUND=5, WITHDRAW=6;
    public static final int[] TONES={0xff6331,0x6feaff,0xd487ff,0xffc54d,0x69f1a1,0x62a2ff,0x61e9d8};
    public static int percent(int count) {
        return switch(count) {
            case 2 -> 60; case 3 -> 75; case 4 -> 85; case 5 -> 90; case 6 -> 95; case 7 -> 100;
            default -> 0;
        };
    }
    public static String name(int count) {
        return switch(count) {
            case 2 -> "双剑合璧"; case 3 -> "三剑合璧"; case 4 -> "四剑合璧";
            case 5 -> "五剑合璧"; case 6 -> "六剑合璧"; case 7 -> "七剑合璧";
            default -> "邀剑";
        };
    }
    public static int tone(QixiaIdentity sword){return TONES[sword.ordinal()];}
    public static double unit(double x){return Mth.clamp(x,0,1);}
    public static double ease(double x){x=unit(x);return x*x*(3.-2.*x);}
    public static double turn(double t){
        double s=unit((t-LIFT)/(FOCUS-LIFT));
        return .52*ease(t/LIFT)+s*s*(4.-2.38*s)+1.37*ease((t-FOCUS)/(FALL-FOCUS));
    }
    public static Vec3 radial(double angle){return new Vec3(Math.cos(angle),0,Math.sin(angle));}
    public static double angle(double t,int count,int seat,double heading){
        return heading+2*Math.PI*seat/count+turn(t);
    }
    public static double radius(double t,int count){
        double open=2.7+count*.46;
        return open+.9*Math.sin(Math.PI*unit((t-LIFT)/40))-(open-1.66-.13*count)*ease((t-64)/25);
    }
    /** Crossed pair, triangle, square, pentagon, hexagon or seven points converging on the same axis. */
    public static Vec3 orbit(Vec3 sky,double t,int count,int seat,double heading){
        double height=.7*Math.sin(t*.14+seat*2*Math.PI/count)*(1-ease((t-66)/18))
                +1.25*ease((t-LIFT)/46)+1.45*ease((t-FOCUS)/13);
        return sky.add(radial(angle(t,count,seat,heading)).scale(radius(t,count))).add(0,height,0);
    }
    public static Vec3 rise(Vec3 start,Vec3 sky,double t,int count,int seat,double heading){
        Vec3 a=orbit(sky,t,count,seat,heading);
        double leap=ease((t-4)/26),up=ease((t-2)/21);
        return new Vec3(Mth.lerp(leap,start.x,a.x),Mth.lerp(up,start.y,a.y),Mth.lerp(leap,start.z,a.z));
    }
    public static final int JOINED=FOCUS, TURN=80, ARC_END=104, TOUCH=STRIKE+7;
    public static final Vec3 UP=new Vec3(0,1,0);
    private static final double RAD=5.6, PITCH=2.60;
    public static double folded(double t){return ease((t-54)/(JOINED-54));}

    /** A single transported frame. The lead point traces a vertical arc, then a tangent-matched
     * cubic to the locked victim. A fighter's normal is carried around the turn, not world-up. */
    public record Nose(Vec3 point, Vec3 axis, Vec3 right){
        public Vec3 radialAt(double az){
            return right.cross(axis).normalize().scale(Math.cos(az)).subtract(right.scale(Math.sin(az)));
        }
    }
    public static Nose guide(Vec3 sky,Vec3 aim,double t,double heading){
        Vec3 forward=radial(heading).scale(-1);
        Vec3 right=UP.cross(forward);
        Vec3 top=sky.add(0,4.65,0);
        double x=unit((t-TURN)/(ARC_END-TURN));
        double pitch=PITCH*x*(.68+.32*x);
        Vec3 facing=UP.scale(Math.cos(pitch)).add(forward.scale(Math.sin(pitch)));
        Vec3 lead=top.add(forward.scale(RAD*(1.-Math.cos(pitch)))).add(0,RAD*Math.sin(pitch),0);
        if(t<=ARC_END)return new Nose(lead,facing,right);
        double u=unit((t-ARC_END)/(STRIKE-ARC_END)), v=1.-u;
        Vec3 delta=aim.subtract(lead);
        Vec3 control=lead.add(facing.scale(RAD*PITCH*1.32*(STRIKE-ARC_END)/(ARC_END-TURN)/3));
        Vec3 next=lead.lerp(aim,.41).add(0,1.35,0);
        Vec3 point=lead.scale(v*v*v).add(control.scale(3*u*v*v)).add(next.scale(3*u*u*v)).add(aim.scale(u*u*u));
        Vec3 axis=control.subtract(lead).scale(v*v).add(next.subtract(control).scale(2*v*u))
                .add(aim.subtract(next).scale(u*u)).normalize();
        if(axis.lengthSqr()<.5)axis=delta.lengthSqr()<.001?facing:delta.normalize();
        Vec3 cross=right.subtract(axis.scale(right.dot(axis))).normalize();
        if(cross.lengthSqr()<.5)cross=axis.cross(UP).normalize();
        return new Nose(point,axis,cross);
    }
    public static Vec3 focus(Vec3 sky,Vec3 aim,double t,double heading){
        Vec3 open=sky.add(0,2.25+1.25*ease((t-LIFT)/46),0);
        return open.lerp(guide(sky,aim,t,heading).point(),folded(t));
    }
    public record Route(Vec3 feet, Vec3 axis, Vec3 out, Vec3 sword){}
    public static Route route(Vec3 start,Vec3 sky,Vec3 aim,double t,int n,int seat,double heading){
        if(n<2)return new Route(start,UP,radial(heading),UP);
        double time=Math.min(STRIKE,t), merge=folded(time);
        Vec3 feet=rise(start,sky,time,n,seat,heading);
        double open=angle(time,n,seat,heading);
        if(merge<=0)return new Route(feet,UP,radial(open),UP);
        boolean vanguard=n>2 && seat==0;
        double lag=vanguard?2.57:n==2?2.88:4.16+.23*(seat%2);
        double radius=vanguard?0:n==2?.66:1.14+.059*(n-3);
        var now=guide(sky,aim,time,heading);
        // The tip turns first. Hands catch up, then the tail of the same formation banks over.
        double delay=(vanguard?1.62:3.1)*(1.-ease((time-ARC_END)/13));
        var back=guide(sky,aim,time-delay,heading);
        Vec3 middle=now.axis.add(back.axis).normalize();
        double azimuth=(n==2?seat*.5:Math.max(0,seat-1)/(double)(n-1))*Math.PI*2
            +turn(JOINED)+.055*(time-JOINED)+.44*ease((time-TURN)/23);
        double dest=azimuth+heading;
        double swing=Math.atan2(Math.sin(dest-open),Math.cos(dest-open));
        Vec3 out=back.radialAt(open+swing*merge-heading-Math.PI);
        Vec3 body=now.point.subtract(middle.scale(lag)).add(out.scale(radius));
        Vec3 sword=back.axis.scale(1.45).subtract(out.scale(radius*.45)).normalize();
        return new Route(feet.lerp(body.add(0,-.9,0),merge),back.axis,out,sword);
    }
    public static Vec3 landing(Vec3 last,Vec3 ground,double t){
        double u=unit((t-STRIKE)/(TOUCH-STRIKE));
        return last.lerp(ground,1.-(1.-u)*(1.-u)).add(0,.35*Math.sin(Math.PI*u),0);
    }
}
