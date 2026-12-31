package com.guoman.dimension.client.fx;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.*;
import java.util.Objects;
import static java.lang.Math.*;
import static com.guoman.dimension.client.fx.QixiaSwordBurstFx.FX;

/** Baked, frame-indexed samples of the supplied AutoMods curves. Never evaluates scripts
 * in the client. Frames reuse one packed buffer, so a storm has no per-particle objects.
 * The render thread owns all track cursors and temporaries. */
final class PrismTrack {
    private record Layer(String id,int kind,int step,int from,int to,int bytes){}
    private final byte[] data;
    private final int[][] offset;
    private final Layer[] layers;
    private final int rate;
    private final boolean flame;
    private final Matrix4f billboard=new Matrix4f();
    private final Vector3f center=new Vector3f();
    private final Vector3f[] corners={new Vector3f(),new Vector3f(),new Vector3f(),new Vector3f()};
    private final float[] xyz=new float[12];
    PrismTrack(String file,int expected){
        flame=!file.equals("sword");
        try(var in=Objects.requireNonNull(PrismTrack.class.getResourceAsStream("/guoman/prism/"+file+".qpx"))){
            data=in.readNBytes(12_000_001);
            if(data.length>12_000_000)throw new IOException("oversized track");
            var stream=new DataInputStream(new ByteArrayInputStream(data));
            if(stream.readInt()!=0x51505832)throw new IOException("version");
            rate=stream.readUnsignedByte();
            int n=stream.readUnsignedShort(),count=stream.readUnsignedShort();
            if(count!=expected || count>62 || n<2 || n>600 || rate<1 || rate>120)throw new IOException("header");
            offset=new int[n][count];
            layers=new Layer[count];
            for(int i=0;i<count;i++){
                String id=new String(stream.readNBytes(stream.readUnsignedByte()),java.nio.charset.StandardCharsets.US_ASCII);
                int kind=stream.readUnsignedByte(),step=stream.readUnsignedByte();
                if(kind>3)throw new IOException("layer");
                layers[i]=new Layer(id,kind,step,stream.readInt(),stream.readInt(),kind==0?26:kind==3?16:10);
            }
            for(int f=0;f<n;f++)for(int j=0;j<count;j++){
                offset[f][j]=data.length-stream.available();
                int visible=stream.readUnsignedShort();
                if(visible>1500)throw new IOException("elements");
                stream.skipNBytes((long)visible*layers[j].bytes);
            }
            if(stream.available()!=0)throw new IOException("trailing bytes");
        }catch(IOException e){throw new UncheckedIOException(file,e);}
    }
    private float coord(int off){return ((data[off]<<8)|(data[off+1]&255))*(1f/256);}
    private static int tint(int a,int b,int mix){
        int x=255-mix;
        int red=((a>>16&255)*x+(b>>16&255)*mix)/255;
        int green=((a>>8&255)*x+(b>>8&255)*mix)/255;
        int blue=((a&255)*x+(b&255)*mix)/255;
        return red<<16|green<<8|blue;
    }
    /** Times are local to each authored clip. Bounds are in local coordinates before scaling. */
    void paint(Matrix4f view,float time,long mask,float gain,float billboardScale,int quality,
               float radius,boolean onBlade){
        if(gain<.004f || time<0)return;
        int frame=round(time*rate);
        if(frame<0||frame>=offset.length)return;
        for(long bits=mask;bits!=0;bits&=bits-1){
            int id=Long.numberOfTrailingZeros(bits);
            var layer=layers[id];
            int pos=offset[frame][id];
            int n=(data[pos]&255)<<8 | (data[pos+1]&255);
            if(n==0)continue;
            int stride=(layer.kind==1 || layer.kind==2) && n>44 ? quality==0?4:quality==1?2:1:1;
            float opacity=gain*(stride==4?1.95f:stride==2?1.37f:1f);
            pos+=2;
            FX.setView(view);
            for(int i=0;i<n;i+=stride,pos+=stride*layer.bytes){
                float a=(data[pos]&255)*(opacity/255f);
                if(a<.006f)continue;
                int color=tint(layer.from,layer.to,data[pos+1]&255);
                // The host accumulates emissive colour by screen blending, whereas the authored
                // preview uses alpha over. Keep the original hue ordering and restore a red shoulder.
                if(flame){
                    int green=(color>>8)&255,blue=color&255;
                    green=(int)(green*(.34f+.32f*green/255f));
                    blue=(int)(blue*(.075f+.17f*blue/255f));
                    color=(color&0xff0000)|(green<<8)|blue;
                }
                int off=pos+2;
                if(layer.kind==0){
                    for(int j=0;j<12;j++)xyz[j]=coord(off+j*2);
                    for(int j=0;j<4;j++)corners[j].set(xyz[j*3],xyz[j*3+1],xyz[j*3+2]);
                    FX.patch(corners,color,a);
                }else{
                    float x=coord(off),y=coord(off+2),z=coord(off+4),size=coord(off+6)*billboardScale;
                    if(radius>0)size=min(size,radius-(float)hypot(x,z));
                    if(size<.002f)continue;
                    if(layer.kind==3){
                        float phase=coord(off+8),turn=coord(off+10),stretch=coord(off+12);
                        // Built-in spire fields become two soft crossed vertical sheets.
                        for(int j=0;j<2;j++){
                            FX.setView(billboard.set(view).translate(x,y,z).rotateY(turn+j*1.5707963f));
                            FX.veil(0,size*.116f*stretch,size*.58f,color,a*(.48f+.11f*(float)sin(phase)));
                        }
                    }else if(onBlade){
                        FX.setView(billboard.set(view).translate(x,y,z));
                        FX.glow(0,0,size,size,color,a);
                        FX.setView(billboard.rotateY(1.5707963f));
                        FX.glow(0,0,size,size,color,a*.62f);
                    }else{
                        view.transformPosition(x,y,z,center);
                        if(center.z>-.12f)continue;
                        // Preserve apparent diameter under non-uniform scaling without flattening the volume.
                        float scaleX=(float)sqrt(view.m00()*view.m00()+view.m01()*view.m01()+view.m02()*view.m02());
                        float scaleY=(float)sqrt(view.m10()*view.m10()+view.m11()*view.m11()+view.m12()*view.m12());
                        float rx=size*scaleX;
                        float ry=size*scaleY;
                        if(rx<.001f || ry<.001f)continue;
                        a*=min(1f,-center.z/max(.25f,max(rx,ry)*1.35f));
                        FX.setView(billboard.translation(center));
                        if(layer.kind==2)FX.glow(0,0,rx,ry*1.17f,color,a);
                        else FX.veil(0,rx,ry,color,a);
                    }
                }
            }
        }
    }
}
