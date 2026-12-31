package com.guoman.dimension.nativeqa;

import com.guoman.dimension.client.rig.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

import static com.guoman.dimension.nativeqa.UnionProbe.*;

/** Explicit NativeTest-only recorder. One output frame per exposure requested by the test.
 * Stream to disk so a 7250-frame audit cannot consume 27 GB of temporary raw pixels. */
final class UnionScrollCapture {
    static final boolean movie=ON&&mode.startsWith("reel");
    static final boolean enabled=movie||ON&&mode.startsWith("scroll");
    private static ByteBuffer pixels;
    private static byte[] block;
    private static OutputStream raw;
    private static PrintWriter log;
    private static Process mux;
    static void capture(Minecraft mc,int i){
        try{
            var tar=mc.getMainRenderTarget();
            if(raw==null){
                var dir=mc.gameDirectory.toPath().resolve("screenshots");
                var out=dir.resolve(mode+".mkv");
                if(mc.gameDirectory.getUsableSpace()<2200000000L)throw new IOException("disk quota");
                int w=tar.width,h=tar.height;
                mux=new ProcessBuilder("ffmpeg","-nostdin","-hide_banner","-v","error","-y",
                    "-f","rawvideo","-pix_fmt","rgba","-s",w+"x"+h,"-framerate","30","-i","pipe:0",
                    "-vf","vflip","-an","-threads","4","-c:v","libx264","-preset","veryfast",
                    "-pix_fmt","yuv444p","-crf","10",out.toString()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
                raw=mux.getOutputStream();
                log=new PrintWriter(Files.newBufferedWriter(dir.resolve(mode+".csv")));
                log.println("order,frame,pose,cut,align,screen,width,height");
                pixels=ByteBuffer.allocateDirect(w*h*4);block=new byte[w*h*4];
            }
            if(tar.width*tar.height*4!=block.length)throw new IOException("window resized");
            if((num&127)==0&&mc.gameDirectory.getUsableSpace()<1200000000L)throw new IOException("space low");
            pixels.clear();
            RenderSystem.bindTexture(tar.getColorTextureId());
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT,4);
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,pixels);
            pixels.get(block);raw.write(block);
            if(mode.startsWith("chord"))log.println(num+","+i+",-1,players,-1,"+i+","+tar.width+","+tar.height);
            else log.println(num+","+i+","+RiverScroll.pose(i)+","+RiverScroll.CUT[RiverScroll.cut(i)]+","+RiverScroll.seven(i)+","+screen.index()+","+tar.width+","+tar.height);
            if((num&63)==0)log.flush();
        }catch(IOException ex){
            end(mc,false,"record "+ex);
        }
    }
    static boolean finish(){
        if(log!=null)log.close();
        try{
            if(raw!=null)raw.close();
            return mux==null||mux.waitFor(25,TimeUnit.SECONDS)&&mux.exitValue()==0;
        }catch(Exception ex){return false;}
        finally{
            if(mux!=null&&mux.isAlive())mux.destroy();
            raw=null;mux=null;pixels=null;block=null;
        }
    }
}
