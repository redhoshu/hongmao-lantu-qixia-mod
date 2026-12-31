package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.fx.RiseSignal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static java.lang.Math.*;

/** Shared choreography. Each stroke has its own spacing, pivot side and beat.
 * Directions are computed from actual combatants; no displacement is stored in the mesh. */
public record BladePath(Approach style,Turn turn,double peak,double side,double gap,int blows,int beat) {
    public enum Approach { STILL, DIVE, SOAR, TURN, CRASH, RUSH, PASS, FAN, CROSS, RELAY,
                           CHARGE, SURGE, RISE, EVADE, SCORCH, SKY }
    public enum Turn { REST, LOWER, BANK, OPEN, LUNGE, FRONT, BACK, CORK, CART, SIDE, PIKE }
    private static final Map<String,BladePath> ALL=load();
    private static Map<String,BladePath> load(){
        Map<String,BladePath> results=new LinkedHashMap<>();
        try(var file=Objects.requireNonNull(BladePath.class.getResourceAsStream("/guoman/steps.tsv"));
            var reader=new BufferedReader(new InputStreamReader(file, StandardCharsets.US_ASCII))){
            for(String line;(line=reader.readLine())!=null;){
                if(line.isBlank())continue;
                var x=line.split("\t");
                var score=new BladePath(Approach.valueOf(x[1]),Turn.valueOf(x[2]),Double.parseDouble(x[3]),
                        Double.parseDouble(x[4]),Double.parseDouble(x[5]),Integer.parseInt(x[6]),Integer.parseInt(x[7]));
                if(results.put(x[0],score)!=null||score.blows<1||score.blows>5||score.peak<0||score.peak>6
                        ||score.tail()>28||score.blows>1&&score.beat<4)throw new IllegalArgumentException(line);
            }
        }catch(IOException io){throw new UncheckedIOException(io);}
        return Map.copyOf(results);
    }
    public static BladePath of(String id){return ALL.get(id);}
    public int tail(){return (blows-1)*beat;}
    public boolean moving(){return style!=Approach.STILL;}
    public boolean overturn(){return switch(turn){case FRONT, BACK, CORK, CART, SIDE, PIKE -> true;default -> false;};}
    public boolean relay(){return style==Approach.RELAY;}
    public static double smooth(double a,double b,double t){
        double f=clamp((t-a)/(b-a),0,1);
        return f*f*(3-2*f);
    }
    private static Vec3 flat(Vec3 p){return p.multiply(1,0,1);}
    private static Vec3 axis(Vec3 vector,Vec3 fallback){
        Vec3 flat=flat(vector);
        return flat.lengthSqr()<1e-5?fallback:flat.normalize();
    }
    public static Vec3 left(Vec3 v){return new Vec3(v.z,0,-v.x);}
    public static Vec3 capped(Vec3 v,double radius){
        return v.lengthSqr()>radius*radius?v.normalize().scale(radius):v;
    }
    public double air(double t){
        double peak=switch(style){
            case RISE -> .74; case RUSH, PASS, SCORCH -> .49; case DIVE, CRASH -> .56; case EVADE,FAN -> .41;
            default -> .51;
        };
        double hold=switch(style){
            case RISE -> .83; case SOAR, SCORCH, CRASH -> .68; case DIVE -> .615;
            default -> peak+.045;
        };
        double landing=style==Approach.RISE?1.12:style==Approach.SKY?1.17:.982;
        return smooth(.085,peak,t)*(1-smooth(hold,landing,t));
    }
    public int targetIndex(double age,int lead){
        if(!relay())return 0;
        return clamp((int)floor((age-lead+beat*.68)/beat),0,blows-1);
    }
    /** Continuous approach, contact and follow-through. At a sequence beat aim at the next duellist. */
    public Vec3 point(RiseSignal a,LivingEntity p,double age){
        double t=clamp(age/a.ticks(),0,1.16);
        Vec3 start=a.feet();
        if(!moving()||t<=0)return start;
        Vec3 focus=a.spot(0,p), delta=flat(focus.subtract(start));
        double distance=delta.length();
        Vec3 face=axis(delta,a.forward());
        Vec3 normal=left(face);
        double reach=min(10.7,a.ticks()*.46);
        double close=clamp(distance-gap,-1.3,reach);
        double slide=sin(PI*smooth(.05,.99,t)),turning=smooth(.06,.96,t);
        double toward=close*turning,wide=side*slide;
        double y=air(t)*a.height();
        double altitude=clamp(focus.y-start.y,-1.1,1.12)*turning;
        switch(style){
            case PASS,CROSS -> {
                double d=min(distance,reach);
                double s=smooth(.08,.98,t);
                toward=(d+gap*.53)*s;
                wide=side*(.74*sin(PI*s)+.56*s);
            }
            case TURN -> {
                double cut=smooth(.14,.97,t), angle=cut*copySign(1.58+.36*abs(side),side);
                double r=distance+(gap-distance)*smooth(.08,.58,t);
                toward=distance-r*cos(angle);
                wide=sin(angle)*r+side*.32*slide;
            }
            case DIVE,CRASH -> {
                double recoil=style==Approach.DIVE?.82:.46;
                toward=-recoil*slide+close*(.32*smooth(.12,.56,t)+.68*smooth(.53,.975,t));
                wide=side*slide;
            }
            case RISE -> {toward=close*smooth(.04,.79,t);wide=side*slide;}
            case RUSH,CHARGE -> {
                toward=close*smooth(style==Approach.CHARGE?.32:.08,.965,t);
                wide=side*slide*(.76+.31*cos(PI*turning));
            }
            case SURGE -> {
                toward=close*turning;
                wide=side*sin(2*PI*turning)*slide;
            }
            case FAN,SOAR -> {
                double shift=clamp(close,-1.65,style==Approach.FAN?2.3:4.1);
                toward=shift*turning-.86*slide;
                wide=side*(.78*slide+.57*turning);
                altitude=0;
            }
            case SCORCH -> {
                // Keep the line of fire. A short retreat gives the caster room to cast the sword out.
                toward=-1.39*slide+.33*turning;
                altitude=0;
            }
            case EVADE -> {toward=-1.32*turning;wide=side*turning;altitude=0;}
            case SKY -> {toward=1.55*turning;altitude=0;}
            case RELAY -> {
                toward=close*turning;
                wide=side*(.86*slide+.54*turning);
                if(age>=a.ticks()){
                    Vec3 from=start.add(face.scale(close)).add(normal.scale(.54*side)).add(0,altitude,0);
                    for(int i=1;i<blows;i++){
                        Vec3 opponent=a.spot(i,p);
                        Vec3 heading=axis(opponent.subtract(from),face);
                        double hand=copySign(1,side)*(i%2==0?1:-1);
                        Vec3 bend=left(heading).scale(hand);
                        Vec3 landing=opponent.subtract(heading.scale(gap*.62)).add(bend.scale(gap*.72));
                        Vec3 dir=capped(flat(landing.subtract(from)),beat*.62);
                        Vec3 stop=from.add(dir).add(0,clamp(opponent.y-from.y,-.58,.58),0);
                        double f=smooth(a.ticks()+beat*(i-1),a.ticks()+beat*i,age);
                        if(f<1){
                            double arc=sin(f*PI);
                            return from.lerp(stop,f).add(bend.scale(.37*arc)).add(0,(.38+.15*(i%2))*arc,0);
                        }
                        from=stop;
                    }
                    return from;
                }
            }
            default -> {}
        }
        return start.add(capped(face.scale(toward).add(normal.scale(wide)),reach+1.1))
                .add(0,y+altitude,0);
    }
}
