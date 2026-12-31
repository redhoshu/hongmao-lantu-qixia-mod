package com.guoman.dimension.volumes.qixia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;
import static com.guoman.dimension.volumes.qixia.QixiaWineVessels.*;

final class Stage16GoodsProbe {
    static void run(ServerLevel w){
        var n=Stage08Probe.mob(w,"niu_xuanfeng");
        n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(net.minecraft.world.item.Items.IRON_AXE));
        QixiaNpcLoadout.ensure(n);
        verify(n.getMainHandItem().is(QixiaFoeGear.NIU_AXE.get()) && n.getOffhandItem().is(QixiaFoeGear.NIU_AXE.get()),"bull-two-imported-axes");
        var player=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Cellar"));
        player.moveTo(3,265,3,0,0);
        int cups=1;
        for(var tier:QixiaWeaponGrades.Grade.values()){
            if(tier==QixiaWeaponGrades.Grade.TRUE)continue;
            var e=new ItemStack(QixiaWeaponGrades.gourd(tier).get());
            cups++;
            var tank=new FluidTank(9000);
            tank.setFluid(QixiaWineFluids.stack("shaodaozi",cups*750+245));
            var s=fillFrom(e,tank,2);
            verify(amountOf(s)==cups*750 && capacityOf(s)==cups*750 && tank.getFluidAmount()==245,"capacity-"+tier+"-"+amountOf(s));
            player.setItemInHand(InteractionHand.MAIN_HAND,s);
            s.getItem().use(w,player,InteractionHand.MAIN_HAND);
            verify(amountOf(s)==(cups-1)*750 && gradeOf(s)==2,"drink-one-"+tier);
            var f=new FluidTank(9000);f.setFluid(QixiaWineFluids.stack("shaodaozi",760));
            verify(!transferGourd(s,f,1,true)&&f.getFluidAmount()==760,"no-quality-mixing-"+tier);
            verify(transferGourd(s,f,2,true)&&f.getFluidAmount()==10&&amountOf(s)==cups*750,"refill-one-"+tier);
            verify(!transferGourd(s,new FluidTank(500),2,false)&&amountOf(s)==cups*750,"no-overflow-"+tier);
            verify(transferGourd(s,tank,2,false)&&amountOf(s)==0&&tank.getFluidAmount()==cups*750+245 && ItemStack.matches(s,e),"volume-conserved-"+tier);
        }
    }
}
