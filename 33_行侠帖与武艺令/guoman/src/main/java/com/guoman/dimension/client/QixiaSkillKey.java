package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.QixiaSkillNet.QixiaSkillPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;

/** R has its own press/release pair. Vanilla right click stays available for Epic Fight. */
public final class QixiaSkillKey {
    private QixiaSkillKey() {}
    private static boolean wasDown;
    private static Item weapon;
    private static int slot;
    private static LocalPlayer owner;

    public static boolean handleTick(Minecraft mc) {
        var p=mc.player;
        if(p==null){reset();return false;}
        boolean holding=com.guoman.dimension.client.wuyi.ManualClient.worn();
        boolean down=QixiaKeybinds.SKILL_MAIN.isDown();
        boolean allowed=holding && p.isAlive() && !p.isSpectator() && !p.isUsingItem() &&
                p.hurtTime==0 && !p.isSleeping() && mc.screen==null &&
                !mc.options.keyAttack.isDown() && !mc.options.keyUse.isDown();
        if(owner!=null){
            boolean valid=allowed && owner==p && p.getInventory().selected==slot &&
                    p.getMainHandItem().getItem()==weapon;
            if(!down || !valid)finish(valid && !down);
        }else if(!wasDown && down && allowed){
            owner=p;slot=p.getInventory().selected;weapon=p.getMainHandItem().getItem();
            PacketDistributor.sendToServer(new QixiaSkillPayload(true,0));
        }
        wasDown=down;
        while(QixiaKeybinds.SKILL_MAIN.consumeClick()){}
        return holding;
    }
    private static void finish(boolean release){
        if(owner!=null && Minecraft.getInstance().getConnection()!=null)
            PacketDistributor.sendToServer(new QixiaSkillPayload(false,release?0:-1));
        weapon=null;
        owner=null;
    }
    public static void cancel(){finish(false);wasDown=true;}
    public static void reset(){weapon=null;owner=null;wasDown=false;}
    public static boolean holdsUseState(){return owner!=null;}
    public static String label(){return QixiaKeybinds.SKILL_MAIN.getTranslatedKeyMessage().getString();}
}
