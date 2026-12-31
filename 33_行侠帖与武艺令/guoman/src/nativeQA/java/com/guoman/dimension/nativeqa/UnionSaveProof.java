package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.prologue.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.List;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;
import static com.guoman.dimension.nativeqa.UnionEndProbe.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

/** Crash/reload test for a disposable EndTest save only. There is no quest mutation shortcut. */
final class UnionSaveProof {
    private static int wait;
    static void run(ServerPlayer p){
        if(ticks<95)return;
        if(ticks>1250){bad("post-load timeout "+EndVow.step(p));return;}
        var l=p.serverLevel();
        if(l.dimension()!=Level.END){bad("unexpected dimension");return;}
        var who=p.getBoundingBox().inflate(90);
        var list=l.getEntitiesOfClass(EndVisitor.class,who,a->a.belongs(p));
        if(mode.contains("resident")){
            if(ticks<=160){
                check(EndVow.step(p)==COMPLETE&&list.isEmpty(),"quest replayed");
                check(UnionHomeProof.guest(p)!=null&&count(p,QixiaItems.MIRROR.get())==1&&count(p,QixiaItems.FATHER_NOTE.get())==1,"resident or inventory lost");
            }
            if(ticks==110){var elder=UnionHomeProof.guest(p);if(elder!=null)UnionHomeProof.face(p,elder);}
            if(ticks==163){desc="End resident on reopen, one resident, mirror and letter";finished=true;}
            return;
        }
        if(phase==0){
            if(list.isEmpty())return;
            var actor=list.getFirst();
            check(list.size()==1&&actor.stage()==WOUNDED&&EndVow.step(p)==WOUNDED,"not prone after reopen");
            check(count(p,Items.GOLDEN_APPLE)==2,"apple disappeared");
            if(ticks<185)return;
            stand(p,actor);hold(p,Items.APPLE,1);
            use(p,actor);check(actor.stage()==WOUNDED,"ordinary red apple");
            p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.GOLDEN_APPLE,2));
            use(p,actor);use(p,actor);
            check(actor.stage()==EATING&&p.getOffhandItem().getCount()==1&&p.getMainHandItem().getCount()==1,"offhand or duplicate feed");
            log("reloaded wounded, rejected red, took ONE gold from offhand after explicit click");
            phase=1;return;
        }
        if(phase==1){
            if(EndVow.step(p)!=SITE||list.isEmpty()||++wait<20)return;
            check(count(p,QixiaItems.FATHER_NOTE.get())==1&&UnionHomeProof.guest(p)!=null,"settle or mail");
            var input=CraftingInput.of(3,2,List.of(new ItemStack(Items.ENDER_PEARL),new ItemStack(Items.GOLD_INGOT),
                    new ItemStack(Items.AMETHYST_SHARD),new ItemStack(Items.GOLD_INGOT),new ItemStack(Items.GLASS),new ItemStack(Items.AMETHYST_SHARD)));
            var recipe=l.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,l).orElseThrow();
            var stack=recipe.value().assemble(input,l.registryAccess());
            check(stack.is(QixiaItems.MIRROR_BLANK.get())&&stack.getCount()==1,"wrong workbench result");
            log("workbench "+recipe.id()+" -> "+stack);
            stand(p,list.getFirst());p.setItemInHand(InteractionHand.MAIN_HAND,stack);
            use(p,list.getFirst());use(p,list.getFirst());
            check(EndVow.step(p)==FORGING&&count(p,QixiaItems.MIRROR_BLANK.get())==0,"blank not debited");
            for(int i=0;i<36;i++)if(p.getInventory().getItem(i).isEmpty())p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
            phase=2;wait=0;return;
        }
        if(phase==2&&++wait>150){
            check(EndVow.step(p)==FORGING&&count(p,QixiaItems.MIRROR.get())==0,"delivery to full inventory");
            int i=p.getInventory().selected;check(p.getInventory().getItem(i).is(Items.COBBLESTONE),"filler");
            p.getInventory().setItem(i,ItemStack.EMPTY);phase=3;wait=0;return;
        }
        if(phase==3&&++wait>=65){
            check(list.isEmpty()&&EndVow.step(p)==COMPLETE&&count(p,QixiaItems.MIRROR.get())==1,"full inventory recovery");
            check(UnionHomeProof.guest(p)!=null&&count(p,QixiaItems.FATHER_NOTE.get())==1,"quest actor or mail lost");
            desc="prone restart, manual offhand, workbench, no loss at full inventory, End resident";finished=true;
        }
    }
}
