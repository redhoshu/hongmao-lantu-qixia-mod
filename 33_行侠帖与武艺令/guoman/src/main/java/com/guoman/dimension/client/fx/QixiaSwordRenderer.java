package com.guoman.dimension.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import static java.lang.Math.*;

/** Shared solid geometry for the world projections and the cinematic camera. */
final class QixiaSwordRenderer {
    private static final int[] PALETTE={0xff5029,0x55ebff,0xc972ff,0x659aff,0xffd349,0x46ff98,0xe8ffff};
    private BufferBuilder buf;
    private int lastVertices;
    int lastVertices(){return lastVertices;}
    private Matrix4f view;

    private boolean textured,world,canopy;
    private float seconds;
    void begin(Matrix4f view,boolean depth,float seconds) {
        this.view=view;skyTag=0;canopy=false;
        this.seconds=seconds;
        world=depth;
        textured=QixiaSwordLight.available();
        RenderSystem.disableCull();
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc();
        if(depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
        RenderSystem.depthMask(depth);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1,1,1,1);
        buf=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,textured?DefaultVertexFormat.POSITION_TEX_COLOR:DefaultVertexFormat.POSITION_COLOR);
    }
    void setView(Matrix4f matrix) { view=matrix; }
    void end() {
        var mesh=buf.build();
        lastVertices=mesh==null?0:mesh.drawState().vertexCount();
        try {
            if(mesh!=null) {
                if(textured)QixiaSwordLight.draw(mesh,world,seconds,canopy);
                else BufferUploader.drawWithShader(mesh);
            }
        } finally {
            RenderSystem.enableCull(); RenderSystem.disableBlend();RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true); RenderSystem.enableDepthTest();
        }
    }
    private void point(float x,float y,float z,int argb) {
        var vertex=buf.addVertex(view,x,y,z);
        if(textured)vertex.setUv(skyTag,4);
        vertex.setColor(argb);
    }
    private void uv(float x,float y,float u,float v,int color) {
        buf.addVertex(view,x,y,0).setUv(skyTag+u,v).setColor(color);
    }
    // A continuous strip: adjacent segments reuse the exact same edge coordinates.
    void silk(org.joml.Vector3f a,org.joml.Vector3f b,org.joml.Vector3f c,org.joml.Vector3f d,
              float u,float v,int color,float start,float end) {
        start*=.74f; end*=.74f;
        if(textured){
            buf.addVertex(view,a.x,a.y,a.z).setUv(skyTag+u,8).setColor(rgba(color,start));
            buf.addVertex(view,b.x,b.y,b.z).setUv(skyTag+u,9).setColor(rgba(color,start));
            buf.addVertex(view,d.x,d.y,d.z).setUv(skyTag+v,9).setColor(rgba(color,end));
            buf.addVertex(view,c.x,c.y,c.z).setUv(skyTag+v,8).setColor(rgba(color,end));
        }else{
            point(a.x,a.y,a.z,rgba(color,0));point(b.x,b.y,b.z,rgba(color,start*.8f));
            point(d.x,d.y,d.z,rgba(color,end*.8f));point(c.x,c.y,c.z,rgba(color,0));
            float k=.91f;
            point(a.x+(b.x-a.x)*k,a.y+(b.y-a.y)*k,a.z+(b.z-a.z)*k,rgba(0xfff9db,start));
            point(b.x,b.y,b.z,rgba(color,start));point(d.x,d.y,d.z,rgba(color,end));
            point(c.x+(d.x-c.x)*k,c.y+(d.y-c.y)*k,c.z+(d.z-c.z)*k,rgba(0xfff9db,end));
        }
    }
    void facet(float x,float y,float w,float h,int col,float alpha){
        int base=rgba(col,alpha*.52f),lit=rgba(0xfaffff,alpha),mid=rgba(col,alpha);
        p(x,y,base);p(x-w,y+h*.32f,mid);p(x,y+h,lit);p(x,y+h*.38f,lit);
        p(x,y,base);p(x,y+h*.38f,lit);p(x,y+h,lit);p(x+w,y+h*.32f,base);
    }
    private static int rgba(int col,float a) { return (col&0xffffff)|(max(0,min(255,(int)(a*255)))<<24); }
    private static float cs(float v) {return (float)cos(v);}
    private static float sn(float v) {return (float)sin(v);}
    private void p(float x,float y,int c) {point(x,y,0,c);}
    void patch(org.joml.Vector3f[] corners,int color,float opacity){
        int tint=rgba(color,opacity);
        for(var c:corners)point(c.x,c.y,c.z,tint);
    }
    void painted(org.joml.Vector3f[] corners,int color,float opacity){
        if(!textured){patch(corners,color,opacity);return;}
        canopy=true;
        int tint=rgba(color,opacity);
        for(var c:corners)buf.addVertex(view,c.x,c.y,c.z).setUv(0,40).setColor(tint);
    }
    private float skyTag;
    void sky(boolean enabled){skyTag=enabled?128:0;}
    // Concentric curved mesh in XZ. The final ring is at exactly the specified world radius.
    void canopy(float radius,float twist,float strength,int quality,float frame){
        if(strength<.003f || radius<.07f)return;
        canopy=true;
        float warm=com.guoman.dimension.client.rig.FirePose.ramp(frame,1442,1499);
        float sun=com.guoman.dimension.client.rig.FirePose.ramp(frame,1482,1508);
        int color=frame<0?0xff6417:((int)(warm*255)<<16)|((int)(sun*255)<<8);
        int rings=7+quality*2, sectors=40+quality*12;
        for(int i=0;i<rings;i++){
            float inner=i/(float)rings,outer=(i+1f)/rings;
            for(int j=0;j<sectors;j++){
                float a=j*6.28318531f/sectors,b=(j+1)*6.28318531f/sectors;
                skyPoint(inner,a,radius,twist,strength,frame<0?18.5f:20.5f,color);
                skyPoint(inner,b,radius,twist,strength,frame<0?18.5f:20.5f,color);
                skyPoint(outer,b,radius,twist,strength,frame<0?18.5f:20.5f,color);
                skyPoint(outer,a,radius,twist,strength,frame<0?18.5f:20.5f,color);
            }
        }
    }
    private void skyPoint(float ring,float angle,float radius,float twist,float strength,float v,int color){
        float x=cs(angle)*ring,z=sn(angle)*ring;
        float height=radius*(.052f*ring+ring*(.009f*sn(5*angle-11*ring+twist)
                +.005f*sn(9*angle+12*ring+twist*.37f)));
        if(textured){
            buf.addVertex(view,x*radius,height,z*radius).setUv(skyTag+.5f+.5f*x,v+.5f*z)
                    .setColor(rgba(color,strength));
        }else{
            float crest=.72f+.25f*sn(5*angle-16*ring+twist);
            point(x*radius,height,z*radius,rgba(ring<.18f?0xffe394:ring<.66f?0xff9735:0xdd4716,
                    strength*crest*min(1,5*(1-ring))));
        }
    }
    void veil(int kind,float rx,float ry,int col,float alpha){
        if(alpha<.005f)return;
        if(!textured){glow(0,0,rx,ry,col,alpha*.72f);return;}
        float y=10+2*kind;
        int tint=rgba(col,alpha);
        uv(-rx,-ry,0,y,tint);uv(rx,-ry,1,y,tint);
        uv(rx,ry,1,y+1,tint);uv(-rx,ry,0,y+1,tint);
    }
    void glow(float x,float y,float rx,float ry,int col,float alpha) {
        if(textured) {
            int color=rgba(col,alpha);
            uv(x-rx,y-ry,0,2,color);uv(x+rx,y-ry,1,2,color);
            uv(x+rx,y+ry,1,3,color);uv(x-rx,y+ry,0,3,color);
            return;
        }
        for(int layer=0;layer<2;layer++) {
            int core=rgba(col,alpha*(layer==0?.76f:.6f)),rim=rgba(col,0);
            float u=rx,v=0;
            for(int j=1;j<=32;j++) {
                float t=j*.19634954f,nu=rx*cs(t),nv=ry*sn(t);
                p(x,y,core);p(x+u,y+v,rim);p(x+nu,y+nv,rim);p(x,y,core);
                u=nu;v=nv;
            }
            rx*=.48f;ry*=.48f;
        }
    }
    void streak(float x,float y,float u,float v,float width,int c,float a) {
        float dx=u-x,dy=v-y,len=(float)sqrt(dx*dx+dy*dy);
        if(len<.001f)return;
        float ox=-dy*width/len,oy=dx*width/len;
        if(textured) {
            float end=min(8,max(.14f,len/(max(.001f,width)*11)));
            int head=rgba(c,a),tail=rgba(c,a*.72f);
            uv(x-ox,y-oy,0,0,head);uv(u-ox,v-oy,end,0,tail);
            uv(u+ox,v+oy,end,1,tail);uv(x+ox,y+oy,0,1,head);
            return;
        }
        int core=rgba(c,a),rim=rgba(c,0),tail=rgba(c,a*.56f);
        p(x,y,core);p(u,v,tail);p(u+ox,v+oy,rim);p(x+ox,y+oy,rim);
        p(x,y,core);p(u,v,tail);p(u-ox,v-oy,rim);p(x-ox,y-oy,rim);
    }
    void ring(float x,float y,float w,float h,float rot,int c,float a,float thickness) {
        float co=cs(rot),si=sn(rot),u=x+co*w,v=y+si*w;
        if(textured && min(w,h)>.001f) {
            float band=min(min(w,h)*.98f,thickness*3.35f);
            int color=rgba(c,a);
            float ix=u-co*band,iy=v-si*band,ox=u+co*band,oy=v+si*band;
            for(int j=1;j<=80;j++) {
                float angle=j*.07853982f,dx=cs(angle),dy=sn(angle);
                float cx=x+co*dx*w-si*dy*h,cy=y+si*dx*w+co*dy*h;
                float bx=(co*dx-si*dy)*band,by=(si*dx+co*dy)*band;
                float q=j*.05f;
                uv(ix,iy,q-.05f,6,color);uv(cx-bx,cy-by,q,6,color);
                uv(cx+bx,cy+by,q,7,color);uv(ox,oy,q-.05f,7,color);
                ix=cx-bx;iy=cy-by;ox=cx+bx;oy=cy+by;
            }
            return;
        }
        for(int j=1;j<=80;j++) {
            float ang=j*.07853982f,dx=cs(ang)*w,dy=sn(ang)*h;
            float nx=x+co*dx-si*dy,ny=y+si*dx+co*dy;
            float k=a*(.81f+.18f*sn(ang*5+rot));
            streak(u,v,nx,ny,thickness*3.9f,c,k*.46f);
            streak(u,v,nx,ny,thickness,c,k);streak(u,v,nx,ny,thickness*.4f,0xffffff,k);
            u=nx;v=ny;
        }
    }
    // A continuous strip per sword. Width is measured across the helix, in blocks.
    void braid(Matrix4f axis,float length,float radius,float phase,float alpha) {
        if(!textured||length<.2f||alpha<=0)return;
        int count=min(112,32+(int)(length*3));
        for(int blade=0;blade<7;blade++) {
            float start=phase+blade*.897598f;
            for(int j=0;j<count;j++) {
                for(int corner=0;corner<4;corner++) {
                    float u=(j+(corner==1||corner==2?1:0))/(float)count;
                    float a=start-u*(4.6f+length*.32f),k=sn(u*3.141593f);
                    float r=radius*(.36f+.78f*k)*(1-u*u*u);
                    float w=(corner<2?-1:1)*radius*(.09f+.25f*k);
                    buf.addVertex(axis,cs(a)*r-sn(a)*w,sn(a)*r+cs(a)*w,u*length)
                        .setUv(u*(1+length*.19f),corner<2?0:1).setColor(rgba(QixiaSwordRenderer.PALETTE[blade],alpha*k));
                }
            }
        }
    }
    void star(float x,float y,float size,int c,float a,float spin) {
        glow(x,y,size*1.24f,size*1.24f,c,a);
        for(int k=0;k<8;k++) {
            float t=spin+.7853982f*k,r=(k%2==0?1:.52f)*size;
            float u=x+cs(t)*r,v=y+sn(t)*r;
            streak(x,y,u,v,size*.11f,c,a*.85f);streak(x,y,u,v,size*.033f,0xffffff,a);
        }
        glow(x,y,.36f*size,.36f*size,0xffffff,world?a:1);
    }
}
