package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.prologue.EndVisitor;
import com.guoman.dimension.client.rig.EndLens;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.lwjgl.opengl.GL11;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.io.*;
import java.util.Locale;

import static com.guoman.dimension.nativeqa.UnionEndProbe.*;
import static com.guoman.dimension.nativeqa.UnionProbe.mode;

/** QA only. Capture the local client's render target. No desktop, mic or server/player data. */
final class UnionEndReel {
    static final boolean on=enabled&&mode.matches("endstoryfilm[A-Za-z0-9]+");
    private static int n;
    private static ByteBuffer rgba;
    private static FileChannel dest;
    private static PrintWriter index;
    private static int lastBeat=-1,lastSample=-1;
    static void end(){
        if(index!=null)index.close();
        try{if(dest!=null)dest.close();}catch(IOException error){error.printStackTrace();}
        index=null;dest=null;rgba=null;
    }
    static void write(Minecraft mc,EndVisitor v){
        if(!on||phase<1||phase==7||finished||mc.screen!=null)return;
        float part=mc.getTimer().getGameTimeDeltaPartialTick(false);
        int beat=-1;
        double age=0;
        if(v!=null&&v.stage()==EndVisitor.PLAY){
            float f=com.guoman.dimension.client.rig.FireTheatre.position();
            if(!com.guoman.dimension.client.rig.FireTheatre.rescuing())return;
            beat=9;age=f;
        }else if(v!=null&&v.stage()!=EndVisitor.GATE){
            beat=v.stage();age=v.age(part);
        }else if(phase==1){
            for(var e:mc.level.entitiesForRendering())if(e instanceof EnderDragon dragon){
                if(dragon.dragonDeathTime>85){beat=0;age=dragon.dragonDeathTime+part;}
                break;
            }
        }else if(phase>=4){beat=phase+2;age=late+part;}
        long clock=System.nanoTime();
        int sample=(int)Math.floor(age*(beat==9?1:phase>=6?1:1.65));
        if(beat<0||n>=5060||beat==lastBeat&&sample<=lastSample)return;
        lastBeat=beat;lastSample=sample;
        var tar=mc.getMainRenderTarget();
        int bytes=tar.width*tar.height*4;
        try{
            if(index==null){
                var dir=mc.gameDirectory.toPath().resolve("screenshots");
                Files.createDirectories(dir);
                dest=FileChannel.open(dir.resolve(mode+".rgba"),StandardOpenOption.WRITE,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
                index=new PrintWriter(Files.newBufferedWriter(dir.resolve(mode+".csv")));
                index.println("frame,beat,age,camera,clock,width,height,phase,tick");
                rgba=ByteBuffer.allocateDirect(bytes);
            }
            if((n&127)==0&&mc.gameDirectory.getUsableSpace()<1_900_000_000L){end();bad("low capture space");return;}
            if(bytes!=rgba.capacity())throw new IllegalStateException("window changed during capture");
            rgba.clear();
            RenderSystem.bindTexture(tar.getColorTextureId());
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT,4);
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,rgba);
            while(rgba.hasRemaining())dest.write(rgba);
            index.printf(Locale.ROOT,"%d,%d,%.4f,%d,%d,%d,%d,%d,%d%n",n++,beat,age,EndLens.active()?1:0,clock,tar.width,tar.height,phase,ticks);
            if((n&31)==0)index.flush();
        }catch(Exception ex){ex.printStackTrace();end();bad("capture "+ex);}
    }
}
