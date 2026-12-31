package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.epic.WhiteTiming;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.*;
import java.util.concurrent.CompletableFuture;

/** A single non-spatial sound per run. Seek on the decoder worker, not on render or OpenAL.
 * Minecraft's Vorbis stream may return more than read(n); never discard the surplus. */
final class WhiteAudio extends SimpleSoundInstance {
    static final int RATE=44100, SAMPLES=RATE/WhiteTiming.FPS;
    private final int skip,length;
    private volatile boolean cancelled;
    private volatile long audible;
    private volatile int supplied;
    WhiteAudio(String stem,float frame,int until,float speed){
        this("huowu.film_"+stem,frame,until,speed,SAMPLES,stem.equals("voice")?SoundSource.VOICE:SoundSource.RECORDS);
    }
    WhiteAudio(String sound,float frame,int until,float speed,int perFrame,SoundSource channel){
        super(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,sound),
            channel,1f,speed,RandomSource.create(),
            false,0,SoundInstance.Attenuation.NONE,0,0,0,true);
        skip=Math.round(frame*perFrame)*2;
        length=until*perFrame*2-skip;
    }
    @Override public boolean canPlaySound(){return !cancelled && length>0;}
    long audible(){return audible;}
    int samples(){return supplied/2;}
    void cancel(){cancelled=true;}
    @Override public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library,Sound sound,boolean looping){
        return library.getStream(sound.getPath(),false).thenApplyAsync(source->{
            try{return new Cut(source);}
            catch(IOException error){
                try{source.close();}catch(IOException close){error.addSuppressed(close);}
                throw new UncheckedIOException(error);
            }
        });
    }
    private final class Cut implements AudioStream {
        private final AudioStream source;
        private ByteBuffer block=ByteBuffer.allocate(0);
        private boolean eof;
        Cut(AudioStream in)throws IOException{
            source=in;
            var fmt=in.getFormat();
            if(fmt.getSampleRate()!=RATE||fmt.getChannels()!=1||fmt.getFrameSize()!=2)
                throw new IOException("White Cat reel needs 44100 Hz mono signed 16-bit PCM");
            for(int left=skip;left>0&&more();){
                int n=Math.min(left,block.remaining());
                block.position(block.position()+n);left-=n;
            }
        }
        private boolean more()throws IOException{
            if(eof||cancelled)return false;
            if(!block.hasRemaining()){
                block=source.read(65536);
                eof=block==null||!block.hasRemaining();
            }
            return !eof;
        }
        @Override public AudioFormat getFormat(){return source.getFormat();}
        @Override public ByteBuffer read(int n)throws IOException{
            int size=Math.min(n,length-supplied)&~1;
            if(size<=0||!more())return null;
            var dst=ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
            while(dst.hasRemaining()&&more()){
                int m=Math.min(block.remaining(),dst.remaining());
                dst.put(block.slice(block.position(),m));
                block.position(block.position()+m);
            }
            dst.flip();
            if(cancelled||!dst.hasRemaining())return null;
            // A 4 ms taper at the two cuts. Full continuous play has no intermediate fades.
            if(supplied<352||supplied+dst.remaining()>length-352){
                for(int i=0;i<dst.remaining();i+=2){
                    int edge=Math.min(i+supplied,length-2-i-supplied);
                    if(edge<352)dst.putShort(i,(short)(dst.getShort(i)*edge/352));
                }
            }
            supplied+=dst.remaining();
            if(audible==0)audible=System.nanoTime();
            return dst;
        }
        @Override public void close()throws IOException{source.close();}
    }
}
