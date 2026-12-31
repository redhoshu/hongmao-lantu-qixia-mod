package com.guoman.dimension.client.rig;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.client.anim.UltimateKata;
import com.guoman.dimension.client.fx.FormMotion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class RigEquipment {
    private final RigPins.Pin[] primaryPins;
    private RigPins.Pin[] pins;
    private final String rigId;
    private final HumanoidModel<Mob> inner,outer;
    RigEquipment(EntityRendererProvider.Context context,String rig) {
        rigId=rig;
        pins=primaryPins=RigPins.of(rig);
        inner=new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        outer=new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
    }
    private final Matrix4f feetInverse=new Matrix4f();
    void anchor(PoseStack stack){feetInverse.set(stack.last().pose()).invert();}
    private PoseStack.Pose torso;
    private final WeaponFrame[] frames={new WeaponFrame(),new WeaponFrame()};
    private final boolean[] weapon=new boolean[2];
    private final Footwork legs=new Footwork();
    private boolean schoolPose,epicPose;
    private FirePose.Cue fire;
    FirePose.Cue cue(){return fire;}
    ArtPose art(){return art;}
    private RigPose reflection;
    RigPose reflection(RigModel model,float frame){
        if(reflection==null || reflection.rot.length!=model.bones().length)reflection=new RigPose(model.bones().length);
        FirePose.reflection(model,reflection,pins,frame);
        return reflection;
    }
    boolean epicPose(){return epicPose;}
    boolean schoolPose(){return schoolPose;}
    private ArtPose art;
    private RigPose artPose;
    private boolean mirrored;
    void step(PoseStack ps,float height){
        if(art!=null)art.place(ps,height,legs.spin(),mirrored);
        else {legs.step(ps,height);FirePose.place(fire,ps,height);}
    }
    private final float[] take=new float[2];
    private boolean needTorso;
    private float clock;
    // Perspectively right is local +X when facing -Z. Several imported "_r"
    // names refer to the artist's screen instead of the actor's right arm.
    private boolean leftArm(int i){return pins[i].x()<pins[3].x();}
    void begin(Mob e,RigModel rig,RigPose pose,RigState state,float partial,float unit,boolean attacking,float phase){
        pins=rigId.equals("hongmao") && rig.height()<63 ? RigPins.OLD_HONGMAO : primaryPins;
        torso=null;
        fire=FirePose.sample(e,partial);
        art=fire==null&&pins.length>=10?ArtPose.sample(e,partial):null;
        mirrored=e.getMainArm()==HumanoidArm.LEFT;
        legs.reset();
        schoolPose=false;epicPose=false;
        if(pins.length==0)return;
        clock=e.tickCount+partial;
        byte mode=e instanceof NpcStance stance?stance.carryMode():NpcStance.REST;
        needTorso=false;
        boolean mainEquipped=NpcStance.wearable(e.getMainHandItem());
        InteractionHand active=CastPreview.posed(e)?InteractionHand.MAIN_HAND:state.activeHand();
        boolean turn=CastPreview.turn(e,state.turning());
        boolean wind=CastPreview.wind(e,state.winding());
        boolean castOff=!mainEquipped&&NpcStance.wearable(e.getOffhandItem())&&mode!=NpcStance.CLAW;
        boolean leftCaster=(e.getMainArm()==HumanoidArm.LEFT)!=castOff;
        var live=CastPreview.posed(e)?null:FormMotion.sample(e,partial);
        var handStack=castOff?e.getOffhandItem():e.getMainHandItem();
        int bladeMesh=SevenBlade.slot(handStack);
        boolean seven=bladeMesh>=0 && bladeMesh!=SevenBlade.ELDER;
        UltimateKata.Frame kata=null;
        float weight=0;
        var studio=CastPreview.formOf(e);
        if(studio!=null && seven){
            phase=studio.phase();
            kata=UltimateKata.sample(studio.form(),phase,false);
            weight=UltimateKata.weight(phase);
        }else if(live!=null && (live.epic()||seven)){
            phase=live.phase();
            kata=UltimateKata.sample(live.form(),phase,live.epic());
            weight=UltimateKata.weight(phase);
        }else if(seven && !CastPreview.posed(e) && !state.staggered() && attacking && phase>0 && phase<1){
            kata=UltimateKata.fromClip(turn?"school_return":"school_cut",phase);
            weight=UltimateKata.weight(phase);
        }
        schoolPose=kata!=null;
        var form=schoolPose||state.staggered()&&!CastPreview.posed(e)?null:SwordForms.sample(e,partial,leftCaster);
        if(schoolPose){
            active=castOff?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
            attacking=true;turn=false;wind=false;
        }
        if(form!=null){
            active=castOff?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
            attacking=true;turn=false;wind=false;phase=form.phase;
        }
        BowPose shot=schoolPose?null:BowPose.sample(e,partial);
        if(shot!=null){
            active=shot.hand;
            attacking=true;turn=false;wind=false;phase=0;form=null;
        }
        boolean rest=!schoolPose && (QinPerformance.active(e) || mode==NpcStance.REST&&e.getTarget()==null&&!attacking&&!e.swinging&&!e.isUsingItem()&&!e.isAggressive());
        boolean useLeft=(e.getMainArm()==HumanoidArm.LEFT)==(active==InteractionHand.MAIN_HAND);
        if(attacking && useLeft==leftArm(1)){
            // Lead/turn keys were authored on chain zero. Mirror the shoulders and
            // elbows before posing the grip, so the freed hand doesn't also strike.
            DrawMotion.mirrorArms(rig,pose,pins);
        }
        if(schoolPose)legs.school(rig,pose,pins,e,kata,useLeft,weight);
        else legs.apply(rig,pose,pins,e,form,useLeft,turn,phase);
        if(shot!=null)shot.stand(rig,pose,pins,leftArm(0)==useLeft?0:1);
        for(int i=0;i<2;i++){
            boolean main=leftArm(i)==(e.getMainArm()==HumanoidArm.LEFT);
            var held=main?e.getMainHandItem():e.getOffhandItem();
            weapon[i]=NpcStance.wearable(held);
            boolean onBack=rest||!main&&mode==NpcStance.CLAW;
            float progress=state.draw.progress(e,held,i,clock,onBack,shot!=null||phase>0||e.swinging,weapon[i]);
            if(shot!=null && shot.gripReady())progress=1;
            take[i]=progress;
            boolean strike=main==(active==InteractionHand.MAIN_HAND);
            if(weapon[i]){
                needTorso=true;
                frames[i].solve(rigId,pins,i,rig,pose,e,held,unit,progress,strike?phase:0,turn,
                    strike&&wind,!main&&mainEquipped,strike?form:null,strike?shot:null,strike?kata:null,weight);
            }else if(form!=null && held.isEmpty()){
                var body=pins[3];
                var goal=form.palm(strike,rig.height()).add(body.x(),body.y(),body.z());
                DrawMotion.aim(rig,pose,pins,i,goal,form.weight);
            }else if(progress<1f&&!held.isEmpty()){
                // Belt draw for newly equipped mod props. No inventory transfer is performed here.
                var center=pins[3];
                float side=pins[i].x()>=center.x()?1:-1;
                float reach=DrawMotion.ease(progress,0,.38f)*(1-DrawMotion.ease(progress,.46f,1));
                var goal=new Vector3f(center.x()+side*center.w()*.58f,center.y()-center.h()*.42f,center.z()-center.d()*.56f);
                DrawMotion.aim(rig,pose,pins,i,goal,reach);
            }
            if(!held.is(Items.SHIELD))continue;
            needTorso=true;
            var upper=rig.indexOf(pins[8+i].bone());
            if(upper!=null)pose.rot[upper][0]=Math.clamp(27f+pose.rot[upper][0]*.54f,20f,67f);
        }
        if(fire!=null){
            FirePose.apply(e,fire,rig,pose,pins,frames,weapon,take,legs);
            epicPose=schoolPose=true;
        }else if(art!=null){
            if(artPose==null || artPose.rot.length!=rig.bones().length)artPose=new RigPose(rig.bones().length);
            if(art.stage() || !EpicRig.apply(e,rig,pose,pins,frames,weapon,take,partial,legs))legs.reset();
            art.apply(e,rig,pose,pins,frames,weapon,take,legs,artPose);
            epicPose=schoolPose=true;
        }else if(shot==null && live==null) {
            epicPose=EpicRig.apply(e,rig,pose,pins,frames,weapon,take,partial,legs);
            if(epicPose)schoolPose=true;
        }
    }
    void capture(Mob actor,String name,PoseStack ps){
        if(fire!=null&&FireTheatre.inTake()&&fire.role()==FirePose.CAT&&fire.f()>=160&&fire.f()<266)
            FireContact.boots(pins,name,ps.last().pose());
        if(pins.length>=2&&com.guoman.dimension.client.fx.MartialLibrary.queued(actor))for(int i=0;i<2;i++){
            var socket=pins[i];if(!socket.bone().equals(name))continue;
            var local=ps.last().pose().transformPosition(socket.x(),socket.y(),socket.z(),new Vector3f());
            feetInverse.transformPosition(local);
            com.guoman.dimension.client.fx.MartialLibrary.palm(actor,leftArm(i)==mirrored,local);
        }
        if(pins.length>=8&&com.guoman.dimension.client.fx.MartialLibrary.queued(actor)){
            // Follow the front of the actual boot, including aerial turns, not a point on the torso.
            for(int i=5;i<=7;i+=2){
                var sock=pins[i];
                if(!sock.bone().equals(name))continue;
                var pos=ps.last().pose().transformPosition(sock.x(),sock.y()-.35f*sock.h(),
                          sock.z()-.36f*sock.d(),new Vector3f());
                com.guoman.dimension.client.fx.MartialLibrary.boot(actor,i==5,feetInverse.transformPosition(pos));
            }
        }
        if(fire!=null && !fire.theatre() && pins.length>=2 &&
                (fire.role()==FirePose.CAT && fire.f()>=551 && fire.f()<714 ||
                 fire.role()==FirePose.TIGER && fire.f()>=1872 && fire.f()<1980)){
            for(int i=0;i<2;i++){
                var socket=pins[i];
                if(!socket.bone().equals(name))continue;
                // Remove the view transform. The emitter is now in world axes, relative to the feet.
                var local=ps.last().pose().transformPosition(socket.x(),socket.y(),socket.z(),new Vector3f());
                feetInverse.transformPosition(local);
                com.guoman.dimension.client.fx.FireLight.palm(actor,i,local);
            }
        }
        if(needTorso && pins.length>0 && pins[3].bone().equals(name))torso=ps.last().copy();
    }
    private void shield(int i,Mob e,PoseStack ps,MultiBufferSource buf,int light,int overlay,float unit,ItemStack item){
        var body=pins[3];
        Vector3f hand=new Matrix4f(torso.pose()).invert().transformPosition(ps.last().pose().getTranslation(new Vector3f()))
                .sub(body.x(),body.y(),body.z()).mul(unit);
        // Match the actual side of the wrist. Some imported skeletons invert local X.
        float sign=pins[i].x()>=body.x()?1:-1;
        float size=Math.clamp(.41f*e.getBbHeight(),.62f,.89f);
        float angle=sign*129f;
        float nx=(float)Math.sin(Math.toRadians(angle)),nz=(float)Math.cos(Math.toRadians(angle));
        float clearance=unit*(Math.abs(nx)*body.w()*.59f+Math.abs(nz)*body.d()*.72f);
        float push=Math.max(0,clearance+.044f-(nx*hand.x+nz*hand.z)-size*.27f);
        ps.last().pose().set(torso.pose());
        ps.last().normal().set(torso.normal());
        ps.translate(body.x(),body.y(),body.z());ps.scale(1/unit,1/unit,1/unit);
        ps.translate(hand.x+nx*push,hand.y,hand.z+nz*push);
        ps.mulPose(Axis.YP.rotationDegrees(angle));
        ps.scale(size,size,size);
        // The vanilla special renderer uses a corner origin and an inverted Z axis.
        ps.translate(.5,.5,.71);
        Minecraft.getInstance().getItemRenderer().renderStatic(e,item,ItemDisplayContext.NONE,false,ps,buf,e.level(),light,overlay,e.getId());
    }
    boolean hasPins(){return pins.length!=0;}
    boolean active(Mob e){
        if(pins.length==0)return false;
        if(!e.getMainHandItem().isEmpty()||!e.getOffhandItem().isEmpty())return true;
        for(var it:e.getArmorSlots())if(!it.isEmpty())return true;
        return false;
    }
    void draw(String name,Mob e,PoseStack ps,MultiBufferSource buffers,int light,int overlay,float unit,RigModel rig,RigPose pose) {
        for(int i=0;i<pins.length;i++) {
            var p=pins[i];
            if(!p.bone().equals(name)) continue;
            boolean left=i<2&&leftArm(i);
            var slot=switch(i){
                case 0,1 -> (left==(e.getMainArm()==HumanoidArm.LEFT))?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND;
                case 2 -> EquipmentSlot.HEAD;
                case 3,8,9 -> EquipmentSlot.CHEST;
                case 4,6 -> EquipmentSlot.LEGS;
                default -> EquipmentSlot.FEET;
            };
            var stack=e.getItemBySlot(slot);
            if(i<2 && (FirePose.empty(fire) || art!=null&&art.hide(slot==EquipmentSlot.OFFHAND)))continue;
            if(slot==EquipmentSlot.OFFHAND && stack.is(Items.BOWL)
                    && e instanceof com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity cast
                    && cast.role()==com.guoman.dimension.volumes.qixia.cast.QixiaCastRole.DA_BEN_GANNIAN
                    && (epicPose || schoolPose || cast.carryMode()!=NpcStance.REST))continue;
            if(stack.isEmpty() || i<2 && stack.is(QixiaItems.QIN.get()) && (QinPerformance.active(e)||e instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity hero && hero.identity()==com.guoman.dimension.volumes.qixia.QixiaIdentity.DADA))continue;
            ps.pushPose();
            if(i<2 && SevenBlade.slot(stack)>=0){
                // Original rig socket Y is measured at the handle, not the center of the fist.
                float gripY=switch(rigId){
                    case "hongmao" -> 23.3f; case "lantu","shali","tiaotiao" -> 15.4f;
                    case "ma_sanniang" -> 16.4f; case "doudou" -> 9.4f;
                    case "daben" -> 21f; case "dada" -> 12.1f; default -> p.y();
                };
                ps.translate("hongmao".equals(rigId)?Math.copySign(7f,p.x()):p.x(),gripY,-.7f);
            }else ps.translate(p.x(),p.y(),p.z());
            if(i<2) {
                if(stack.is(Items.SHIELD)&&torso!=null){
                    shield(i,e,ps,buffers,light,overlay,unit,stack);
                    ps.popPose();continue;
                }
                if(weapon[i] && torso!=null){
                    frames[i].render(ps,feetInverse,torso,pins[3],e,stack,unit,buffers,light,overlay,left,art);
                    ps.popPose();continue;
                }
                ps.scale(1/unit,1/unit,1/unit);
                if(take[i]<1){
                    float appear=DrawMotion.ease(take[i],.3f,.56f);
                    if(appear<=0){ps.popPose();continue;}
                    ps.scale(appear,appear,appear);
                }
                held(ps,e,buffers,light,overlay,stack,left);
            } else if(stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot()==slot) {
                wear(i,p,ps,e,buffers,light,overlay,stack,armor,slot);
            }
            ps.popPose();
        }
    }
    private void held(PoseStack ps,Mob e,MultiBufferSource buffer,int light,int overlay,ItemStack item,boolean left){
        var renderer=Minecraft.getInstance().getItemRenderer();
        var ctx=ItemDisplayContext.NONE;
        int side=left?-1:1;
        if(item.is(QixiaFoeGear.MEDIC_POUCH.get())){
            ps.translate(0,.125f,0);
        } else if(item.is(QixiaItems.FAN.get())){
            ps.mulPose(Axis.XP.rotationDegrees(-31+12*(float)Math.sin(clock*.21)));
            ps.mulPose(Axis.ZP.rotationDegrees(-45*side));
            ps.mulPose(Axis.YP.rotationDegrees(-13*side));
            ps.scale(.83f,.83f,.83f);ps.translate(0,.421875f,0);
        } else if(item.is(QixiaItems.ANTIDOTE.get())){
            ps.scale(.53f,.53f,.53f);ps.translate(0,.17f,0);
        } else if(item.is(QixiaItems.JADE.get())) {
            ps.mulPose(Axis.XP.rotationDegrees(-31));ps.scale(.48f,.48f,.48f);ps.translate(0,.31f,0);
        } else {
            ctx=left?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            ps.mulPose(Axis.XP.rotationDegrees(-81));
            ps.translate(side*.04f,.086f,-.086f);
        }
        renderer.renderStatic(e,item,ctx,left,ps,buffer,e.level(),light,overlay,e.getId());
    }
    private void wear(int i,RigPins.Pin pin,PoseStack ps,Mob e,MultiBufferSource buffers,int light,int overlay,
                      ItemStack stack,ArmorItem armor,EquipmentSlot slot){
        boolean legs=slot==EquipmentSlot.LEGS;
        var model=legs?inner:outer;
        var part=switch(i){case 2->model.head;case 3->model.body;case 4,5->model.rightLeg;case 8->model.rightArm;case 9->model.leftArm;default->model.leftLeg;};
        float w=i<=3?8:4,h=i==2?8:12,d=i==2?8:4;
        ps.scale(-16*pin.w()/w,-16*pin.h()/h,16*pin.d()/d);
        float dx=i==8?1f:i==9?-1f:0;
        ps.translate((-part.x+dx)/16,(i==2?4f:i>=8?-4f:-6f)/16-part.y/16,-part.z/16);
        var ext=net.neoforged.neoforge.client.extensions.common.IClientItemExtensions.of(stack);
        int layerIndex=0;
        for(var layer:armor.getMaterial().value().layers()){
            int tint=ext.getArmorLayerTintColor(stack,e,layer,layerIndex++,ext.getDefaultDyeColor(stack));
            if(tint==0) continue;
            var tex=net.neoforged.neoforge.client.ClientHooks.getArmorTexture(e,stack,layer,legs,slot);
            part.render(ps,buffers.getBuffer(RenderType.armorCutoutNoCull(tex)),light,overlay,tint);
        }
        if(stack.hasFoil())part.render(ps,buffers.getBuffer(RenderType.armorEntityGlint()),light,overlay);
    }
}
