package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.QixiaDimension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class RiverMusic {
    private RiverMusic(){}
    private static Valley track;
    private static boolean inside,claimed;
    private static int ticks,retry,contactDelay;
    private static final ResourceLocation SONG=id("music.explore");
    private static ResourceLocation id(String n){return ResourceLocation.fromNamespaceAndPath("guoman",n);}
    public static boolean available(String name){
        var mc=Minecraft.getInstance();
        return mc.getSoundManager().getSoundEvent(id(name))!=null &&
            mc.getResourceManager().getResource(id("sounds/qixia/"+name.replace('.','_')+".ogg")).isPresent();
    }
    private static void one(String name,SoundSource category,float gain,Vec3 at) {
        if(!available(name))return;
        boolean ui=at==null;
        if(ui)at=Vec3.ZERO;
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(id(name),category,gain,1f,
            RandomSource.create(),false,0,ui?SoundInstance.Attenuation.NONE:SoundInstance.Attenuation.LINEAR,at.x,at.y,at.z,ui));
    }
    public static void page(){one("ui.page",SoundSource.PLAYERS,.37f,null);}
    public static void greet(){one("npc.greet",SoundSource.NEUTRAL,.39f,null);}
    public static void contact(Vec3 pos){
        if(contactDelay>0)return;
        if(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(pos)>256)return;
        contactDelay=3;
        one("action.contact",SoundSource.PLAYERS,.57f,pos);
    }
    public static boolean playing(){return track!=null && Minecraft.getInstance().getSoundManager().isActive(track);}
    @SubscribeEvent public static void handle(PlaySoundEvent e){
        var snd=e.getSound();
        if(snd!=null && snd.getSource()==SoundSource.MUSIC && snd.getLocation().getNamespace().equals("minecraft") && inside && playing())
            e.setSound(null);
    }
    private static void leave(){
        if(track!=null){Minecraft.getInstance().getSoundManager().stop(track);track=null;}
        inside=claimed=false;ticks=retry=contactDelay=0;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){leave();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        if(mc.isPaused())return;
        if(contactDelay>0)contactDelay--;
        if(mc.level==null || mc.player==null || mc.level.dimension()!=QixiaDimension.DIMENSION){
            if(inside)leave();
            return;
        }
        if(!inside){inside=true;one("portal.cross",SoundSource.BLOCKS,.62f,null);}
        ticks++;
        var sm=mc.getSoundManager();
        if(ticks<32 || ticks<retry || mc.options.getSoundSourceVolume(SoundSource.MUSIC)<=0)return;
        if(!playing()){
            retry=ticks+60;
            if(!available("music.explore"))return;
            if(track!=null)sm.stop(track);
            track=new Valley();
            sm.play(track);
        } else if(!claimed){mc.getMusicManager().stopPlaying();claimed=true;}
    }
    private static final class Valley extends AbstractTickableSoundInstance {
        Valley(){
            super(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(SONG),SoundSource.MUSIC,RandomSource.create());
            relative=true;attenuation=Attenuation.NONE;volume=.004f;looping=true;delay=0;
        }
        @Override public void tick(){
            if(!inside || this!=track){stop();return;}
            float desired=Minecraft.getInstance().screen instanceof JournalScreen?.073f:.29f;
            volume += Math.clamp(desired-volume,-.016f,.007f);
        }
    }
}
