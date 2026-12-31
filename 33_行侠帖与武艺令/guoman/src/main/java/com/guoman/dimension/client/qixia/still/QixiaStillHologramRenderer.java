package com.guoman.dimension.client.qixia.still;
import com.guoman.dimension.client.JournalClient;

import com.guoman.dimension.volumes.qixia.QixiaProjection.*;
import com.guoman.dimension.volumes.qixia.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import static com.guoman.dimension.client.qixia.still.QixiaStillHologram.*;

/** Actual baked block models, colour-only writes and a separate diagnostic wire pass.
 * AFTER_PARTICLES already has the view rotation. Subtract the camera once, in double precision. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class QixiaStillHologramRenderer {
    private static final int GOLD=0xfff7cd83, GOOD=0xff73e4b7, NEED=0xff6cdafa, BAD=0xffff7567;
    private static final RenderType GHOST=RenderType.create("guoman_projection",DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,65536,false,true,RenderType.CompositeState.builder()
            .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_CULL_SHADER)
            .setTextureState(RenderStateShard.BLOCK_SHEET).setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setLightmapState(RenderStateShard.LIGHTMAP).setOverlayState(RenderStateShard.OVERLAY)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE).createCompositeState(false));
    private static final RenderType LINE=RenderType.create("guoman_plan_edges",DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.DEBUG_LINES,32768,false,false,RenderType.CompositeState.builder()
            .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE).createCompositeState(false));
    private QixiaStillHologramRenderer(){}

    private static boolean error(Sample s){return s.mark()!=Mark.MISSING && s.mark()!=Mark.RIGHT;}
    private static int color(Sample s){return error(s)?BAD:s.mark()==Mark.MISSING ? NEED : GOOD;}
    private static Sample focus(Report report){
        var mc=Minecraft.getInstance();
        BlockPos hit=mc.hitResult instanceof BlockHitResult b ? b.getBlockPos() : null;
        Sample result=null;
        int max=0;
        for(var s:report.samples()){
            if(!visible(s.cell()))continue;
            int score=error(s)?6:s.mark()==Mark.MISSING ? 3 : 1;
            if(s.cell().pos().equals(hit))score+=2;
            if(score>max){max=score;result=s;}
        }
        return result;
    }

    @SubscribeEvent public static void stage(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();
        Report r=report();
        if(r==null || mc.options.hideGui || mc.screen!=null)return;
        Vec3 eye=e.getCamera().getPosition();
        if(r.plan().kind()==Kind.RIFT){circle(r,eye);return;}
        models(mc,r,eye);
        var vc=Tesselator.getInstance().begin(VertexFormat.Mode.DEBUG_LINES,DefaultVertexFormat.POSITION_COLOR);
        var selected=focus(r);
        for(Sample s:r.samples()){
            Cell c=s.cell();
            if(!visible(c))continue;
            Vec3 p=Vec3.atLowerCornerOf(c.pos()).subtract(eye);
            int rgb=color(s)&0x00ffffff;
            int alpha=error(s) || s==selected ? 255 : s.mark()==Mark.RIGHT?100:156;
            double pad=error(s)?.026:.009;
            edges(vc,p,pad,rgb|(alpha<<24));
            if(error(s)){
                // Opposite diagonals protrude beyond a solid obstruction on both visible axes.
                for(double f:new double[]{-.031,1.031}){
                    line(vc,p,0,0,f,1,1,f,BAD);
                    line(vc,p,0,1,f,1,0,f,BAD);
                    line(vc,p,f,0,0,f,1,1,BAD);
                    line(vc,p,f,0,1,f,1,0,BAD);
                    line(vc,p,0,f,0,1,f,1,BAD);
                    line(vc,p,0,f,1,1,f,0,BAD);
                }
            }
            if(s==selected)edges(vc,p,.047,GOLD);
        }
        // Physical front of the station. The arrow lies outside the occupied base.
        Direction d=r.plan().facing();
        var p=Vec3.atCenterOf(r.plan().origin()).subtract(eye).add(0,-.39,0);
        double start=(r.plan().kind()==Kind.FORGE || r.plan().kind()==Kind.ALCHEMY)?1.54:.54;
        double x=d.getStepX(),z=d.getStepZ(),tip=start+1.05;
        for(int i=-1;i<=1;i++) {
            double j=i*.024;
            line(vc,p,x*start+z*j,0,z*start-x*j,x*tip+z*j,0,z*tip-x*j,GOLD);
            if(i!=0)line(vc,p,x*tip,0,z*tip,x*(tip-.38)+z*i*.28,0,z*(tip-.38)-x*i*.28,GOLD);
        }
        var mesh=vc.build();
        if(mesh!=null)LINE.draw(mesh);
    }

    private static void circle(Report report,Vec3 eye){
        var vc=Tesselator.getInstance().begin(VertexFormat.Mode.DEBUG_LINES,DefaultVertexFormat.POSITION_COLOR);
        var plane=report.plan().facing().getClockWise();
        var center=Vec3.atBottomCenterOf(report.plan().origin()).subtract(eye).add(0,1.48,0);
        int ink=report.canBuild()?NEED:BAD;
        double dx=plane.getStepX(),dz=plane.getStepZ();
        for(int i=0;i<96;i++){
            double a=i*Math.PI/48,b=(i+1)*Math.PI/48;
            double r=com.guoman.dimension.client.rig.EndScore.radius(true);
            for(int k=0;k<2;k++){
                if(k==1&&i%12>7)continue;
                double radius=r-k*.081;
                double x=radius*Math.cos(a),u=radius*Math.cos(b);
                line(vc,center,x*dx,radius*Math.sin(a),x*dz,u*dx,radius*Math.sin(b),u*dz,k==0?ink:GOLD);
            }
        }
        for(var sample:report.samples())if(error(sample)){
            var p=Vec3.atCenterOf(sample.cell().pos()).subtract(eye);
            for(int s:new int[]{-1,1})line(vc,p,dx*-.28,s*-.28,dz*-.28,dx*.28,s*.28,dz*.28,BAD);
        }
        var mesh=vc.build();
        if(mesh!=null)LINE.draw(mesh);
    }

    private static void models(Minecraft mc,Report r,Vec3 eye){
        var renderer=mc.getBlockRenderer();
        var buffers=mc.renderBuffers().bufferSource();
        var ps=new PoseStack();
        float[] old=RenderSystem.getShaderColor();
        float red=old[0],green=old[1],blue=old[2],alpha=old[3];
        try{
            for(Sample s:r.samples()){
                Cell c=s.cell();
                if(!visible(c) || s.mark()!=Mark.MISSING || c.wanted().getRenderShape()!=RenderShape.MODEL)continue;
                // The alchemy OBJ renders the whole furnace off a single anchor. For section mode
                // draw its actual occupied cells alone instead of obscuring upper layers.
                if(r.plan().kind()==Kind.ALCHEMY && layer()!=ALL)continue;
                var at=c.pos();
                ps.pushPose();
                ps.translate(at.getX()-eye.x,at.getY()-eye.y,at.getZ()-eye.z);
                renderer.getModelRenderer().renderModel(ps.last(),buffers.getBuffer(GHOST),c.wanted(),
                        renderer.getBlockModel(c.wanted()),1,1,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
                ps.popPose();
            }
            RenderSystem.setShaderColor(.76f,.91f,1,layer()==ALL?.32f:.57f);
            buffers.endBatch(GHOST);
        }finally{
            RenderSystem.setShaderColor(red,green,blue,alpha);
        }
    }

    private static void line(BufferBuilder b,Vec3 p,double x,double y,double z,double u,double v,double w,int color){
        b.addVertex((float)(p.x+x),(float)(p.y+y),(float)(p.z+z)).setColor(color);
        b.addVertex((float)(p.x+u),(float)(p.y+v),(float)(p.z+w)).setColor(color);
    }
    private static void edges(BufferBuilder b,Vec3 p,double pad,int col){
        double lo=-pad,hi=1+pad;
        for(int i=0;i<4;i++){
            double u=(i&1)==0?lo:hi,v=(i&2)==0?lo:hi;
            line(b,p,lo,u,v,hi,u,v,col);
            line(b,p,u,lo,v,u,hi,v,col);
            line(b,p,u,v,lo,u,v,hi,col);
        }
    }

    private static String title(Plan p){
        return switch(p.kind()){
            case STILL->"蒸馏塔";
            case KIT->"营造尺";
            case FORGE->"锻造炉";
            case ALCHEMY->"炼丹炉";
            case INSCRIBE->"铭剑台";
            case VESSEL->p.cells().getFirst().wanted().getBlock().getName().getString();
            case RIFT->"同心镜门";
        };
    }
    private static String dir(Direction d){
        return switch(d){case NORTH->"北";case SOUTH->"南";case WEST->"西";default->"东";};
    }
    private static String reason(Sample s){
        return switch(s.mark()){
            case BODY->"人或生物挡住";
            case BOUNDARY->"超出建造范围";
            case UNLOADED->"区块未加载";
            case TURN->"朝向错误";
            default->switch(s.cell().role()){
                case AIR->"甑须留空";
                case FOUNDATION->"需实地支撑";
                case BRICK->"泥砖";
                case HEAT->"高炉";
                case PART->"炉身或台身";
                case PORTAL->"镜门空间";
                case CORE->"主块";
            };
        };
    }

    private static String materials(Report r){
        if(r.plan().kind()==Kind.RIFT)return r.canBuild()?"可开门  ·  右键开启，站入圆心":"门前有遮挡  ·  请留出三格宽、三格高的空间";
        if(r.plan().singleItem()){
            String label=title(r.plan());
            if(r.complete())return "各部件与朝向已吻合";
            if(r.plan().kind()==Kind.ALCHEMY && layer()!=ALL)return "单件成炉 · 分层显示占地";
            return label+" ×1 · 自动展开";
        }
        int b=0,h=0,o=0;
        for(var s:r.samples()){
            if(s.mark()==Mark.RIGHT || s.mark()==Mark.TURN)continue;
            switch(s.cell().role()){
                case BRICK -> b++;
                case HEAT -> h++;
                case CORE -> o++;
                default -> {}
            }
        }
        return "泥砖 "+b+"   高炉 "+h+"   出液口 "+o;
    }

    @SubscribeEvent public static void hud(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        Report r=report();
        if(r==null || mc.options.hideGui || mc.screen!=null || mc.player==null)return;
        GuiGraphics g=e.getGuiGraphics();
        var p=r.plan();
        boolean kit=p.kind()==Kind.KIT;
        int x=7,y=8,w=Math.min(168,g.guiWidth()/2-6),h=kit?101:89;
        if(w<96)return;
        if(!JournalClient.tracking())x=g.guiWidth()-w-7;
        boolean align=p.kind()!=Kind.RIFT && mc.player.getDirection().getOpposite()!=p.facing();
        int accent=r.complete()?GOOD:r.canBuild()? (align?GOLD:GOOD) : r.wrong()>0?BAD:NEED;
        g.fill(x,y,x+w,y+h,0xd7112122);
        g.fill(x,y,x+2,y+h,accent);
        g.fill(x+2,y,x+w,y+17,0xae394440);
        String layerText=layer()==ALL?"全貌":layer()==-1?"地基":"第"+(layer()+1)+"层";
        label(g,x,y+5,w,title(p)+"  ·  朝"+dir(p.facing())+"  ·  "+layerText,GOLD);
        label(g,x,y+21,w,"定位  "+p.origin().toShortString(),0xffd8ded8);
        int third=(w-10)/3;
        boolean spatial=p.singleItem()||p.kind()==Kind.RIFT;
        label(g,x,y+33,third+4,"对 "+r.right(),GOOD);
        label(g,x+third,y+33,third+4,(spatial?"空 ":"缺 ")+r.missing(),NEED);
        label(g,x+third*2,y+33,third+4,"错 "+r.wrong(),BAD);
        label(g,x,y+45,w,materials(r),0xffe5d9b9);
        int row=y+57;
        boolean ready=true;
        if(kit){
            int b=Math.max(0,QixiaStillKitItem.BRICKS_NEEDED-QixiaStillKitItem.count(mc.player,Blocks.MUD_BRICKS.asItem()));
            int f=Math.max(0,1-QixiaStillKitItem.count(mc.player,Blocks.BLAST_FURNACE.asItem()));
            int s=Math.max(0,1-QixiaStillKitItem.count(mc.player,QixiaStillBlock.STILL_ITEM.get()));
            ready=b+f+s==0;
            label(g,x,row,w,ready?"随身材料齐全":"背包缺   砖 "+b+"   炉 "+f+"   口 "+s,ready?GOOD:BAD);
            row+=12;
        }
        Sample focus=focus(r);
        String status;
        if(r.complete())status=p.kind()==Kind.RIFT?"门已开启":"结构完整";
        else if(r.canBuild() && align)status="朝"+dir(p.facing().getOpposite())+"看，再右键定位处";
        else if(r.canBuild())status=!ready?"场地已清空":p.kind()==Kind.RIFT?"右键开门":"右键定位处放置";
        else if(focus==null || focus.mark()==Mark.RIGHT)status="本层已齐 · 检查其它层";
        else if(spatial && r.wrong()==0)status="检查已有部件或移开旧结构";
        else status=reason(focus)+"  "+focus.cell().pos().toShortString();
        label(g,x,row,w,status,accent);
        g.fill(x+6,row+12,x+w-6,row+13,0x445bbfa2);
        label(g,x,row+17,w,LAYER.getTranslatedKeyMessage().getString()+" 切层    "
                +CLOSE.getTranslatedKeyMessage().getString()+" 收起",0xffb1cec3);
    }
    private static void label(GuiGraphics g,int x,int y,int width,String t,int color){
        var f=Minecraft.getInstance().font;
        g.drawString(f,f.plainSubstrByWidth(t,width-9),x+6,y,color,false);
    }
}
