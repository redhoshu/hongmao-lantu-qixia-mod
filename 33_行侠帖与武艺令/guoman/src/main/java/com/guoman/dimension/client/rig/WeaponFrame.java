package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.client.anim.UltimateKata;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static com.guoman.dimension.client.rig.DrawMotion.*;

/** Grip and edge are defined in model-centred item units. All interpolation is around the grip. */
final class WeaponFrame {
    private final Vector3f grip=new Vector3f(),dock=new Vector3f();
    private final Quaternionf stowed=new Quaternionf(),held=new Quaternionf();
    private float scale,dockScale,progress,attack;
    private boolean meteor,edge,diagonal,changhong;
    private static final net.minecraft.resources.ResourceLocation SHEATH =
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("guoman","props/hong_sheath.json");
    private static final net.minecraft.resources.ResourceLocation LACQUER =
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("guoman","textures/item/hong_sheath.png");
    private static final RigMesh SLEEVE = new RigMesh();
    private float backScale(){return changhong?.784f:.90f;}
    private void cover(PoseStack ps,MultiBufferSource buffer,int light,int overlay,float meshScale){
        // The sleeve slips down the real blade while drawing it. No second hilt or extra item.
        var shell=RigModel.get(SHEATH);
        if(shell==null||shell.bones().length==0)return;
        float visible=1-ease(progress,.31f,.48f);
        if(visible<=.001f)return;
        var paint=buffer.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(LACQUER));
        ps.pushPose();
        ps.scale(meshScale,meshScale,meshScale);
        ps.translate(0,33.1f*(1-visible),0);
        ps.scale(1,visible,1);
        for(var part:shell.bones()[0].cubes)SLEEVE.drawCube(shell,part,ps,paint,light,overlay,255,255,255);
        ps.popPose();
    }
    private BowPose shot;
    private int bladeSlot;
    private float height;

    private static Vector3f offset(RigPins.Pin body,Vector3f v,float unit){
        return v.div(unit).add(body.x(),body.y(),body.z());
    }
    void solve(String id,RigPins.Pin[] pins,int i,RigModel model,RigPose pose,Mob e,ItemStack item,float unit,
               float draw,float phase,boolean turn,boolean wind,boolean second,SwordForms form,BowPose shot,
               UltimateKata.Frame kata,float weight){
        this.shot=shot;
        bladeSlot=SevenBlade.slot(item);
        changhong=bladeSlot==0 && "hongmao".equals(id);
        height=model.height()*unit;
        var body=pins[3];
        var key=BuiltInRegistries.ITEM.getKey(item.getItem());
        boolean local=key.getNamespace().equals("guoman");
        String path=key.getPath();
        boolean staff=local&&QixiaWeaponGrades.isStaff(item);
        meteor=item.is(QixiaItems.METEOR.get());
        boolean bow=item.getItem() instanceof ProjectileWeaponItem || item.is(QixiaFoeGear.FOE_BOW.get());
        boolean bamboo=item.is(QixiaItems.BAMBOO.get());
        boolean flat=bamboo||!local;
        boolean axe=item.is(QixiaFoeGear.NIU_AXE.get());
        edge=bladeSlot>=0 || bamboo || item.is(QixiaFoeGear.MO_DAO.get()) || path.contains("_sword")
                || (!local && item.getItem() instanceof SwordItem);
        diagonal=flat;
        float h=Math.clamp(e.getBbHeight(),1.4f,2.15f);
        float side=pins[i].x()>=body.x()?1:-1;
        progress=draw;attack=draw>=.999f?phase:0f;
        float depth=body.d()*unit*(e.getItemBySlot(EquipmentSlot.CHEST).isEmpty()?.53f:.77f)+.045f;
        float rim=switch(id){
            case "mo_jiao_bing","mo_jiao_xiaobing" -> 10.65f;
            case "ma_sanniang" -> 7.84f;
            case "doudou","lantu","mo_jiao_nv" -> 6.35f;
            case "gong_shou" -> 7.8f;
            case "hongmao" -> changhong?10.45f:8.8f;
            case "shali" -> 5.95f;
            case "da_ben_ganniang" -> 7.38f;
            default -> 0;
        };
        depth=Math.max(depth,rim*unit+.019f);
        if(meteor||item.is(QixiaFoeGear.THUNDER_BOMB.get()))depth+=.122f;
        if(second)depth+=.105f;
        dockScale=h*(staff?.36f:meteor?.43f:flat?.435f:bow?.532f:.59f);
        float roll=meteor?60*side:bow?33*side:(flat?225:180)-40*side;
        float lateral=0;
        if(id.equals("shali")||id.equals("da_ben_ganniang")){
            lateral=side*(id.equals("shali")?7.9f:5.35f);
            roll=meteor?45*side:bow?12*side:(flat?225:180)+14*side;
        }
        if(axe){
            roll=-36*side;
            dockScale=1.01f;
            depth=Math.max(.41f,depth)+.105f+(second?.19f:0);
        }
        stowed.rotationZ(roll*RAD);
        if(axe && side<0)stowed.rotateY(180*RAD);
        grip.zero();
        if(flat){
            if(!bow)grip.set(bamboo?-.324f:-.284f,bamboo?-.324f:-.284f,0);
        }else if(bladeSlot>=0){
            // The dock is a hilt point. Offset it from the center by the length of the sheathed blade.
            grip.y=-.5f*(SevenBlade.tip(bladeSlot)-SevenBlade.tail(bladeSlot))*.022f*h*backScale()/dockScale;
        }else if(path.contains("_sword")){
            float y=path.contains("bingpo")?.112f:path.contains("benlei")?.134f:path.contains("shexing")?.131f:
                path.contains("xuanfeng")?.094f:path.contains("yuhua")?.096f:path.contains("ziyun")?.114f:.103f;
            grip.y=y-.5f;
        }else if(staff)grip.y=-.48f;
        else if(!meteor){
            float[] xyz=QixiaFoeGear.gripOf(item);
            if(xyz!=null)grip.set((xyz[0]-8)/16,(xyz[1]-8)/16,(xyz[2]-8)/16);
        }
        stowed.transform(grip,dock).mul(dockScale).add(lateral*unit,-h*.03f,depth);
        if(draw<=0)return;
        // 现有奔雷棍网格是长柄体素模型，按双手握持提高整体长度。
        scale=staff?.84f:meteor?1.11f:flat?.87f:bow?1.01f:Math.clamp(h*.62f,.92f,1.24f);
        if(axe)scale=id.equals("niu_xuanfeng")?1.12f:.82f;
        float direction=turn?-1:1;
        float load=wind?1:ease(phase,0,.19f)*(1-ease(phase,.19f,.44f));
        float thrust=ease(phase,.19f,.44f)*(1-ease(phase,.44f,.7f));
        float pass=ease(phase,.44f,.7f)*(1-ease(phase,.7f,1f));
        float yaw=side*(-13+direction*(-64*load+67*pass)+21*thrust);
        float pitch=49-(turn?-34:41)*load+39*thrust+(turn?-27:50)*pass;
        held.rotationY(yaw*RAD).rotateX(-pitch*RAD).rotateY(side*(37+32*thrust)*RAD);
        if(flat)held.rotateZ(45*RAD);
        if(bladeSlot>=0 && !wind && form==null){
            // Keep the elder's ordinary sword on its own stroke, including the return to guard.
            float free=bladeSlot==SevenBlade.ELDER&&kata==null?ease(phase,0,.14f)*(1-ease(phase,.76f,1f)):0;
            var ready=new Quaternionf().rotationY(-16*side*RAD).rotateX(-47*RAD).rotateZ(-12*side*RAD).rotateY(42*side*RAD);
            held.set(ready.slerp(held,free));
        }
        // 长兵以棍腰为轴。水火棍从头顶落下，奔雷棍走横扫，反手收棍直送。
        boolean crush=staff&&item.is(QixiaItems.WATER_FIRE.get());
        if(staff){
            float turnYaw=crush?-15-19*load+9*thrust+21*pass:
                turn?-13+9*load+12*thrust-11*pass:-13-79*load+13*thrust+94*pass;
            float tilt=crush?31-84*load+48*thrust+86*pass:
                turn?31+45*load+58*thrust+38*pass:31+34*load+56*thrust+65*pass;
            grip.y=-.34f-(turn?.43f:.12f)*thrust+.09f*load;
            held.rotationY(side*turnYaw*RAD).rotateX(-tilt*RAD).rotateY((side*17+180*(thrust+pass))*RAD);
        }
        if(axe){
            float lift=second?9:0;
            held.rotationY(side*(-13-42*load+32*pass)*RAD)
                .rotateX((-23-lift+64*load-53*thrust-76*pass)*RAD).rotateY(90*RAD);
        }
        // The horn bow's limbs bend towards local -X. Mirroring this yaw flips the string away from the actor.
        if(bow)held.rotationY((item.is(QixiaFoeGear.FOE_BOW.get())?90:side*90)*RAD).rotateX(-10*RAD);
        if(meteor)held.rotationY(side*(46-13*thrust)*RAD).rotateZ(-12*side*RAD);
        float[] chest=pose.rot[model.indexOf(body.bone())];
        Quaternionf stable=new Quaternionf().rotationZYX(chest[2]*RAD,chest[1]*RAD,chest[0]*RAD).invert();
        // Do not add the character's chest turn twice to the blade path.
        new Quaternionf().slerp(stable,.87f*thrust+.46f*(load+pass)).mul(held,held);
        float x=.174f+.075f*load-.054f*thrust-.13f*pass;
        float y=-.083f+.223f*load+.153f*thrust+.056f*pass;
        float z=-.144f+.081f*load-.132f*thrust-.085f*pass;
        if(staff){
            x=.209f+.066f*load-.078f*thrust-(crush?.033f:turn?.042f:.235f)*pass;
            y=-.056f+(crush?.351f:.112f)*load+(crush?.16f:.061f)*thrust+(crush?-.069f:.048f)*pass;
            z=-.171f+.112f*load-(turn?.19f:.112f)*thrust-.073f*pass;
        }
        if(meteor){x+=.108f;y+=.045f;z-=.053f;}
        if(axe){x=.30f+.06f*load-.094f*pass;y+=.16f*load-.08f*pass;z-=.073f+.078f*thrust;}
        if(bow){x=.131f;y=.031f+.039f*thrust;z=-.25f;}
        Vector3f goal=new Vector3f(side*x*h,y*h,z*h);
        goal.lerp(stable.transform(new Vector3f(goal)),thrust*.77f);
        if(shot!=null)shot.aim(model,pose,pins,i,unit,side,stable,goal,held,scale);
        if(form!=null&&!bow&&!meteor&&!axe&&!staff){
            goal.lerp(form.palm(true,model.height()*unit),form.weight);
            form.blade(held,flat,stable);
        }
        // Reach the hilt first, clear the shoulder laterally, then settle in guard.
        float clear=ease(draw,.36f,.68f),settle=ease(draw,.66f,1f);
        if(draw<1)goal.set(new Vector3f(dock).lerp(new Vector3f(side*h*.34f,h*.156f,.02f*h),clear).lerp(goal,settle));
        float influence=ease(draw,0,.36f);
        if(e.isDeadOrDying())influence=0;
        if(e.hurtTime>0 && phase==0 && draw>=1 && shot==null)influence=.53f;
        if(kata!=null){
            // The mesh is centered at the real hilt. Keep the edge independent of chest
            // twist and inherit the actor's root turn only once, as in RigRenderer.orient.
            if(!bow&&!meteor){
                Quaternionf edge=stable.mul(kata.blade(side),new Quaternionf());
                if(flat)edge.rotateZ(45*RAD);
                held.slerp(edge,weight);
            }
            influence*=1-weight;
        }
        aim(model,pose,pins,i,offset(body,goal,unit),influence);
    }

    void authored(Quaternionf q,float w){
        if(q.isFinite())held.slerp(q,w);
        progress=1;attack=0;
    }
    void epic(Quaternionf q,float phase) {
        if(q.isFinite())held.set(q);
        progress=1;attack=phase;
    }
    void render(PoseStack ps,Matrix4f feetInverse,PoseStack.Pose torso,RigPins.Pin body,Mob e,ItemStack stack,float unit,
                MultiBufferSource buffer,int light,int overlay,boolean left,ArtPose art){
        var renderer=Minecraft.getInstance().getItemRenderer();
        float w=ease(progress,.36f,.54f);
        Vector3f center=dock;
        if(w>0){
            Vector3f palm=ps.last().pose().getTranslation(new Vector3f());
            new Matrix4f(torso.pose()).invert().transformPosition(palm);
            palm.sub(body.x(),body.y(),body.z()).mul(unit);
            center=w>=1?palm:new Vector3f(dock).lerp(palm,w);
        }
        ps.last().pose().set(torso.pose());ps.last().normal().set(torso.normal());
        ps.translate(body.x(),body.y(),body.z());
        ps.scale(1/unit,1/unit,1/unit);
        ps.translate(center.x,center.y,center.z);
        if(meteor&&progress>=.999f&&com.guoman.dimension.client.anim.ChainCast.draw(e,stack,ps,buffer,light,
                left?-1:1,attack,false,false))return;
        var film=FireTheatre.current(e);
        if(film!=null && film.role()==FirePose.CAT && WhiteCrescent.shown(film.f()) && bladeSlot==SevenBlade.ELDER){
            WhiteCrescent.draw(e,film.f(),height,ps.last().pose(),feetInverse,held,buffer,light,overlay);
            return;
        }
        float blend=ease(progress,.46f,.96f);
        Quaternionf wield=held;
        if(blend>0&&stack.is(QixiaFoeGear.NIU_AXE.get())){
            var shaft=held.transform(new Vector3f(0,1,0));
            if(shaft.isFinite()&&shaft.lengthSquared()>.0001f)
                wield=AxeGrip.pose(shaft,center,left?-1:1);
        }
        ps.mulPose(blend==0?stowed:blend==1?wield:new Quaternionf(stowed).slerp(wield,blend));
        if(edge && w>.01f && e.isAlive()){
            float length=bladeSlot>=0?SevenBlade.tip(bladeSlot)*.022f*height*(backScale()+(1-backScale())*blend):
                    (dockScale+(scale-dockScale)*blend)*(.5f-grip.y)*(diagonal?1.414214f:1);
            if(art!=null && bladeSlot>=0 && left==(e.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT))
                art.orient(e,ps,feetInverse);
            if(!FireTheatre.inTake())clearGround(ps,feetInverse,length,e,art==null?0:art.air(e));
        }
        if(FireTheatre.inTake()&&(bladeSlot>=0||stack.is(QixiaFoeGear.NIU_AXE.get()))){
            float contactLength=bladeSlot>=0?SevenBlade.tip(bladeSlot)*.022f*height*(.9f+.1f*blend):
                    (dockScale+(scale-dockScale)*blend)*(.5f-grip.y);
            // The opening flight rolls the hips almost horizontal while the guard
            // stays upright. Rotate only the weapon about the posed grip in this shot.
            if(bladeSlot==SevenBlade.ELDER && film!=null && film.role()==FirePose.CAT && FireTheatre.inTake()
                    && film.f()>=39 && film.f()<58){
                var vertical=new Matrix4f(ps.last().pose()).invert()
                        .transformDirection(.021f,1f,.008f,new Vector3f()).normalize();
                if(vertical.isFinite())ps.mulPose(new Quaternionf().rotationTo(0,1,0,vertical.x,vertical.y,vertical.z));
            }
            if(bladeSlot==SevenBlade.ELDER && film!=null && film.role()==FirePose.CAT && film.f()>=95 && film.f()<132){
                float f=film.f();
                // Cut back across the waist, rewind over the shoulder, then thrust
                // in the direction of travel as the camera opens up into the grove.
                float angle=19-101*FirePose.ramp(f,97,98)-86*FirePose.ramp(f,98,100)
                    -33*FirePose.ramp(f,100,103)-172*FirePose.ramp(f,103,108)
                    +26*FirePose.ramp(f,108,111)-36*FirePose.ramp(f,111,117)+26*FirePose.ramp(f,117,123);
                var dir=new Matrix4f(ps.last().pose()).invert().transformDirection(
                    (float)Math.cos(angle*RAD),(float)Math.sin(angle*RAD),-.18f,new Vector3f()).normalize();
                if(dir.isFinite())ps.mulPose(new Quaternionf().rotationTo(0,1,0,dir.x,dir.y,dir.z));
                if(f>=110)ps.scale(1.93f,1.22f,1.93f);
            }
            if(bladeSlot==SevenBlade.ELDER && film!=null && film.role()==FirePose.CAT && film.f()>=155 && film.f()<220){
                // Let the point trail the kicking leg. Preserve the real palm position
                // and tilt the edge down during the compression of each contact.
                float f=film.f();
                float pull=FirePose.pulse(f,156,164,170,180);
                float ease=FirePose.ramp(f,158,176);
                float lift=.72f-.216f*ease+.106f*pull+.032f*(float)Math.cos(.527*f);
                var far=new Matrix4f(ps.last().pose()).invert()
                    .transformDirection(-.743f,lift,-.332f,new Vector3f()).normalize();
                if(far.isFinite())ps.mulPose(new Quaternionf().rotationTo(0,1,0,far.x,far.y,far.z));
                ps.scale(1.89f,1,1.89f);
            }
            FireContact.steel(e,ps.last().pose(),contactLength);
        }
        if(bladeSlot>=0){
            float meshScale=.022f*height*(backScale()+(1-backScale())*blend);
            if(changhong&&progress<.48f)cover(ps,buffer,light,overlay,meshScale);
            var matrix=new Matrix4f(ps.last().pose()).scale(meshScale);
            SevenBlade.sword(buffer,matrix,bladeSlot,light,stack);
            if(CastPreview.posed(e))CastPreview.measureSword(e,feetInverse,matrix,bladeSlot,height);
            if(left==(e.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT))
                com.guoman.dimension.client.fx.MartialLibrary.edge(e,feetInverse,matrix,SevenBlade.tip(bladeSlot));
            if(attack>.025f && attack<.97f){
                float tip=SevenBlade.tip(bladeSlot)*meshScale;
                float fade=ease(attack,0,.16f)*(1-ease(attack,.77f,1));
                BladeLight.sweep(e,left?1:0,attack,new Matrix4f(ps.last().pose()),tip,
                        BladeSignal.color(stack),fade);
            }
            return;
        }
        float size=dockScale+(scale-dockScale)*blend;
        ps.scale(size,size,size);
        ps.translate(-grip.x,-grip.y,-grip.z);
        if(shot!=null && progress>=.999f){
            var base=renderer.getModel(stack,e.level(),null,0);
            renderer.render(stack,ItemDisplayContext.NONE,left,ps,buffer,light,overlay,BowString.frame(base,shot.tension,left,shot.nocked()));
            if(shot.nocked()){
                ps.translate(shot.nock(),.055,left?.055:-.055);
                BowBoltRenderer.arrow(ps,buffer,light);
            }
            return;
        }
        if(progress>=.999f)BladeLight.draw(e,stack,ps,buffer,attack,left);
        if(meteor){
            var base=renderer.getModel(stack,e.level(),null,0);
            renderer.render(stack,ItemDisplayContext.NONE,left,ps,buffer,light,overlay,base instanceof MeteorModel m?m.frame(attack):base);
        }else renderer.renderStatic(e,stack,ItemDisplayContext.NONE,left,ps,buffer,e.level(),light,overlay,e.getId());
    }

    // Work in the actor's foot space, never in camera space. Rotate around the
    // already solved grip so the fingers, the sword trail and the hilt agree.
    private static final boolean TRACE="1".equals(System.getenv("GUOMAN_SCHOOLS"));
    private int loggedId=-1, loggedTick=-1;
    private void clearGround(PoseStack ps, Matrix4f feetInverse, float length, Mob mob,float clearance){
        var world=new Matrix4f(feetInverse).mul(ps.last().pose());
        var along=diagonal?new Vector3f(.70710677f,.70710677f,0):new Vector3f(0,1,0);
        var axis=world.transformDirection(new Vector3f(along));
        float reach=length*axis.length();
        if(!Float.isFinite(reach)||reach<.01f)return;
        axis.normalize();
        float palmY=world.m31(), minimum=Math.min(.16f,height*.1f)-clearance;
        if(palmY+axis.y*reach<minimum){
            float y=Math.clamp((minimum-palmY)/reach,-.999f,.999f);
            float h=(float)Math.hypot(axis.x,axis.z);
            if(h<.0001f){
                double dir=Math.toRadians(mob.yBodyRot);
                axis.set((float)-Math.sin(dir),0,(float)Math.cos(dir));h=1f;
            }
            float scale=(float)Math.sqrt(1-y*y)/h;
            axis.set(axis.x*scale,y,axis.z*scale);
            var local=world.invert().transformDirection(new Vector3f(axis)).normalize();
            if(local.isFinite())ps.mulPose(new Quaternionf().rotationTo(along,local));
        }
        if(TRACE && (loggedId!=mob.getId()||loggedTick!=mob.tickCount)){
            loggedId=mob.getId();loggedTick=mob.tickCount;
            var tip=new Matrix4f(feetInverse).mul(ps.last().pose()).transformPosition(along.mul(length));
            System.out.println("[EdgeCheck] "+mob.getType().getDescriptionId()+" "+attack+" "+palmY+" "+tip.y+" "+progress);
        }
    }
}
