package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Rope geometry and label colours. Stage 10/11 previews use the live sword renderer. */
public final class Brush {
    private final VertexConsumer out;
    private final Matrix4f matrix;
    private final Vec3 camera;
    private int vertices;
    public Brush(VertexConsumer out,Matrix4f matrix,Vec3 camera,int quality){
        this.out=out;
        this.matrix=matrix;
        this.camera=camera;
    }
    public int vertices(){return vertices;}
    static int mix(int a,int b,double t){
        int r=(int)(((a>>>16)&255)*(1-t)+((b>>>16)&255)*t);
        int g=(int)(((a>>>8)&255)*(1-t)+((b>>>8)&255)*t);
        return (r<<16)|(g<<8)|(int)((a&255)*(1-t)+(b&255)*t);
    }
    private void pt(Vec3 p,Vec3 n,double offset,int color){
        out.addVertex(matrix,(float)(p.x+n.x*offset),(float)(p.y+n.y*offset),(float)(p.z+n.z*offset)).setColor(color);
        vertices++;
    }
    public void strip(Vec3 a,Vec3 b,Vec3 x,Vec3 y,double w,double v,int rgb,double alpha){
        if(alpha<1)return;
        int color=((int)Math.min(255,alpha)<<24)|(rgb&0xffffff);
        pt(a,x,-w,color);pt(a,x,w,color);pt(b,y,v,color);pt(b,y,-v,color);
    }
    public void paint(BladeSignal signal,double progress){
        QixiaSwordBurstFx.begin(matrix,0,false);
        try{
            QixiaSwordBurstFx.draw(signal,(float)progress*signal.life(),camera,matrix,0);
        }finally{
            QixiaSwordBurstFx.FX.end();
        }
        vertices+=QixiaSwordBurstFx.FX.lastVertices();
    }
}
