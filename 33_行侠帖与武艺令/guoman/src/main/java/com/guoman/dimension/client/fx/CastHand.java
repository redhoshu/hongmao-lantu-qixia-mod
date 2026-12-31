package com.guoman.dimension.client.fx;

import com.guoman.dimension.client.rig.EpicHand;
import com.guoman.dimension.client.ClientRise;
import com.guoman.dimension.volumes.qixia.combat.BladePath;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Camera-space sword path. Points are (knuckles, blade direction) for a right-handed user.
 * Interpolate directions on the front hemisphere: even a full wheel cannot cross the near plane.
 * The impact lies at the join of wind-up and release, not at the end of the particle effect. */
final class CastHand {
    private CastHand(){}
    private record Key(float x,float y,float z,float dx,float dy,float dz){}
    private static Key key(float x,float y,float z,float dx,float dy,float dz){return new Key(x,y,z,dx,dy,dz);}
    private static final Key
        SIDE=key(.431f,-.209f,-.741f,.502f,.57f,-.633f),
        HIGH=key(.344f,.018f,-.779f,-.15f,.792f,-.569f),
        FOLD=key(.254f,-.235f,-.719f,-.741f,.53f,-.429f),
        UNDER=key(.362f,-.329f,-.811f,-.721f,.148f,-.666f),
        CENTER=key(.181f,-.218f,-.947f,-.276f,.926f,-.351f),
        RAISE=key(.224f,-.025f,-.955f,.468f,.598f,-.636f),
        THRUST=key(.143f,-.153f,-1.114f,-.228f,.203f,-.958f),
        DOWN=key(.207f,-.279f,-1.042f,-.353f,-.251f,-.902f),
        FLOURISH=key(.403f,-.107f,-.824f,.815f,.142f,-.56f),
        LEFT=key(-.047f,-.208f,-.928f,-.829f,.011f,-.533f),
        CUT=key(.169f,-.127f,-.979f,-.805f,.297f,-.512f),
        CROSS=key(.068f,-.103f,-.856f,-.655f,.638f,-.535f),
        STAB=key(.329f,-.198f,-1.002f,-.128f,.373f,-.908f),
        SHAFT=key(.399f,-.222f,-.826f,-.697f,.434f,-.526f);
    private record Path(Key draw,Key hold,Key strike,Key follow,Key gather){}
    private static final Path
        ARC=new Path(UNDER,SIDE,CUT,LEFT,FOLD),
        LOTUS=new Path(SIDE,CROSS,RAISE,FLOURISH,CENTER),
        FROST=new Path(FOLD,CENTER,UNDER,LEFT,CROSS),
        FALL=new Path(SIDE,HIGH,THRUST,DOWN,UNDER),
        COIL=new Path(UNDER,CROSS,STAB,FLOURISH,RAISE),
        POINT=new Path(CENTER,SIDE,THRUST,STAB,FOLD),
        WHEEL=new Path(FOLD,RAISE,FLOURISH,UNDER,CROSS),
        RAIN=new Path(UNDER,FOLD,RAISE,HIGH,STAB),
        PARRY=new Path(SIDE,UNDER,CROSS,CUT,CENTER),
        LIFT=new Path(SIDE,UNDER,RAISE,CENTER,FOLD),
        SWEEP=new Path(FOLD,FLOURISH,CUT,LEFT,HIGH),
        PULSE=new Path(FOLD,CENTER,STAB,THRUST,FOLD),
        STAFF=new Path(UNDER,SHAFT,CUT,LEFT,FOLD);
    private static Path path(PlayerFolio.Style s,boolean rod){
        if(rod)return STAFF;
        if(Pyre.ID.equals(s.id()))return FALL;
        return switch(s.form()){
            case FAN,DUAL,LEFT -> s.id().startsWith("ziyun.")?LOTUS:ARC;
            case ICE,LOCK,SEAL -> FROST;
            case THUNDER -> s.id().startsWith("qingguang.")?COIL:FALL;
            case SPIN,CHAIN,CLOUD -> WHEEL;
            case FALL,GROUND,AXE -> FALL;
            case RAIN,MUSIC,THROW -> RAIN;
            case SNAKE,PULL -> COIL;
            case DASH,LINE,BEAM,NEEDLE -> POINT;
            case FADE,GUARD -> PARRY;
            case HEAL,HALO,LIFT -> LIFT;
            case TRIPLE,STAFF,TWIN -> SWEEP;
            default -> PULSE;
        };
    }
    // Camera stays on the selected foe. Use the wind clock and the same contact beats as ArtSequences.
    private static final Key
        TUCK=key(.342f,-.254f,-.705f,-.04f,.418f,-.89f),
        CREST=key(.433f,.044f,-.789f,-.71f,.23f,-.665f),
        DIVE=key(.114f,-.099f,-1.17f,-.24f,-.237f,-.944f),
        FLANK=key(.332f,-.278f,-.778f,.76f,.165f,-.627f),
        BACKHAND=key(.016f,-.184f,-.876f,.762f,.24f,-.599f),
        COCK=key(.448f,.067f,-.733f,-.28f,.824f,-.49f),
        HOOK=key(.108f,-.078f,-.935f,-.782f,.43f,-.451f),
        RESTAFF=key(.276f,-.323f,-.809f,-.576f,.651f,-.49f),
        LEVER=key(.416f,-.046f,-.903f,-.578f,-.346f,-.738f),
        SWAT=key(.128f,-.205f,-.947f,-.915f,.052f,-.397f),
        PUNT=key(.356f,-.232f,-1.143f,-.445f,.19f,-.875f);
    private static Key mix(Key a,Key b,float h){
        return new Key(Mth.lerp(h,a.x,b.x),Mth.lerp(h,a.y,b.y),Mth.lerp(h,a.z,b.z),
                Mth.lerp(h,a.dx,b.dx),Mth.lerp(h,a.dy,b.dy),Mth.lerp(h,a.dz,b.dz));
    }
    private static Key ascent(ClientRise.Step step,Key hold,Key strike,float u,boolean rod){
        var form=step.form();
        float height=(float)Math.clamp(step.plan().height()/2,0,1);
        var top=rod?LEVER:switch(form.turn()){
            case FRONT, PIKE -> CREST;
            case BACK -> UNDER;
            case SIDE, CART -> form.side()<0?HOOK:FLOURISH;
            case CORK -> CROSS;
            case OPEN -> RAISE;
            default -> form.side()<0?FOLD:SIDE;
        };
        var prep=rod?RESTAFF:switch(form.turn()){
            case FRONT, PIKE, BACK -> TUCK;
            case CART, SIDE, BANK -> form.side()<0?FLANK:FOLD;
            case LUNGE, LOWER -> SIDE;
            default -> CENTER;
        };
        var out=rod?SHAFT:switch(form.turn()){
            case PIKE, FRONT, CORK -> COCK;
            case SIDE, CART, BACK -> form.side()<0?FLOURISH:HOOK;
            default -> hold;
        };
        float load=rod?.7f:height;
        // Retain the authored recovery at both seams even under a low ceiling.
        var middle=mix(hold,top,.45f+.55f*load);
        var ready=mix(hold,out,load);
        if(u<.27f)return mix(hold,prep,ease(.02f,.27f,u));
        if(u<.53f)return mix(prep,middle,ease(.27f,.53f,u));
        if(u<.81f)return mix(middle,ready,ease(.53f,.81f,u));
        return mix(ready,strike,ease(.81f,1,u));
    }
    private static Key contact(int i,Key first,boolean rod,boolean axe){
        if(i<=0)return first;
        if(rod)return switch(i%4){case 1 -> LEVER;case 2 -> PUNT;case 3 -> SWAT;default -> SHAFT;};
        if(axe)return i==1?RAISE:CUT;
        return switch(i%3){case 1 -> BACKHAND;case 2 -> THRUST;default -> CUT;};
    }
    private static Key follow(int i,boolean rod,boolean axe){
        if(rod)return switch(i%4){case 1 -> RESTAFF;case 2 -> LEVER;case 3 -> SHAFT;default -> SWAT;};
        if(axe)return i==0?UNDER:i==1?COCK:LEFT;
        return switch(i%3){case 1 -> FLOURISH;case 2 -> FOLD;default -> LEFT;};
    }
    static EpicHand.Hand pose(PlayerFolio.Style s,boolean wind,boolean primed,float u,
                              Vector3f grip,Vector3f axis,float hand,boolean rod,
                              ClientRise.Step step,int duration,boolean sequence){
        var form=step==null?sequence?BladePath.of(s.id()):null:step.form();
        boolean axe=s.form()==PlayerFolio.Form.AXE||s.id().equals("mojiao.sanbanfu");
        var path=path(s,rod);
        float phase=wind?.68f*u:.68f+.32f*u;
        Key a,b;
        float h,amount=1;
        if(wind){
            if(u<.75f){
                a=path.draw;b=path.hold;
                h=ease(.19f,.75f,u);
                amount=ease(0,.30f,u);
            }else{
                a=path.hold;b=path.strike;
                float r=(u-.75f)*4;
                h=r*r*r;
            }
        }else if(u<.265f){
            a=path.strike;b=path.follow;
            float r=u/.265f;
            h=1-(1-r)*(1-r);
            if(!primed)amount=ease(0,.13f,u);
        }else{
            a=path.follow;b=path.gather;h=ease(.265f,.688f,u);
            amount=1-ease(.58f,.995f,u);
        }
        Key strike=path.strike;
        if(form!=null&&form.style()==BladePath.Approach.DIVE&&!rod)strike=DIVE;
        if(form!=null&&form.tail()>0){
            if(axe)strike=DOWN;
            else if(rod)strike=SWAT;
            else strike=CUT;
        }
        float extra=0;
        if(wind&&step!=null){
            Key original=mix(a,b,h);
            var moving=ascent(step,path.hold,strike,u,rod);
            a=b=mix(original,moving,ease(.05f,.3f,u));
            if(!rod&&step.plan().height()>1.48&&form.overturn()){
                // The apex changes the leading edge, never rotate the player's view upside down.
                extra=.39f*ease(.24f,.42f,u)*(1-ease(.66f,.78f,u));
            }
        }else if(!wind&&form!=null&&form.tail()>0){
            float frame=u*duration;
            int i=Math.min(form.blows()-1,(int)(frame/form.beat()));
            float across=frame-i*form.beat();
            float t=across/form.beat();
            Key now=contact(i,strike,rod,axe);
            Key end=follow(i,rod,axe);
            if(i+1==form.blows()){
                float remaining=Math.max(1,duration-form.tail());
                if(across<remaining*.36f){
                    a=now;b=end;h=ease(0,remaining*.36f,across);
                }else{
                    a=end;b=path.gather;h=ease(remaining*.36f,remaining*.84f,across);
                }
                amount=1-ease(remaining*.5f,remaining,across);
            }else if(t<.47f){
                a=now;b=end;h=ease(0,.47f,t);amount=1;
            }else{
                a=end;b=contact(i+1,strike,rod,axe);h=ease(.47f,1,t);amount=1;
            }
            extra=.94f*(1-ease(0,.44f,t));
            if(i+1<form.blows())extra+=.84f*ease(.63f,1,t);
        }else if(!wind&&form!=null&&u<.265f){
            a=strike;
        }
        Vector3f wrist=new Vector3f(hand*Mth.lerp(h,a.x,b.x),Mth.lerp(h,a.y,b.y),Mth.lerp(h,a.z,b.z));
        Vector3f blade=new Vector3f(hand*Mth.lerp(h,a.dx,b.dx),Mth.lerp(h,a.dy,b.dy),Mth.lerp(h,a.dz,b.dz)).normalize();
        if(rod){wrist.x=hand*Math.max(.17f,hand*wrist.x);blade.x=-hand*Math.max(.39f,-hand*blade.x);blade.normalize();}
        grip.lerp(wrist,amount);
        axis.lerp(blade,amount).normalize();
        float weight=wind?(.12f+.61f*ease(.75f,.99f,u)):.9f*(1-ease(.14f,.53f,u));
        return new EpicHand.Hand(grip,axis,phase,true,amount*Math.max(weight,extra));
    }
    private static float ease(float a,float b,float u){
        float v=Math.clamp((u-a)/(b-a),0,1);return v*v*(3-2*v);
    }
}
