package com.guoman.dimension.volumes.qixia.wuyi;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.chord.Gathering;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** One physical pendant and one repertoire per player. No item or knowledge is accepted from a client. */
public final class Manual {
    public static final int SIZE=7;
    private static final String TOKEN="qixia:wuyi_token", KNOWN="qixia:taught:", SLOT="qixia:wuyi_slot:",
            SELECT="qixia:wuyi_index";
    private Manual(){}
    public static boolean slot(int index){return index>=0 && index<SIZE;}
    public static boolean token(ItemStack stack){return stack.is(QixiaItems.WUYI.get()) && stack.getCount()==1;}
    public static ItemStack pendant(ServerPlayer p){
        var tag=p.getPersistentData().getCompound(TOKEN);
        return tag.isEmpty()?ItemStack.EMPTY:ItemStack.parseOptional(p.registryAccess(),tag);
    }
    public static boolean worn(ServerPlayer p){
        return p.getPersistentData().getCompound(TOKEN).getString("id").equals("guoman:qixia_wuyi_ling");
    }
    private static int find(ServerPlayer p){
        var inv=p.getInventory();
        if(token(p.getMainHandItem()))return inv.selected;
        if(token(p.getOffhandItem()))return 40;
        for(int i=0;i<36;i++)if(token(inv.getItem(i)))return i;
        return -1;
    }
    public static boolean present(ServerPlayer p){return worn(p)||find(p)>=0;}
    public static boolean editable(ServerPlayer p){
        return p.isAlive() && !p.isSpectator() && !p.isSleeping() && p.containerMenu==p.inventoryMenu &&
                !Gathering.bound(p) && !com.guoman.dimension.volumes.qixia.combat.QixiaArtGates.sealing(p.getUUID()) && !EpicArts.casting(p) && !QixiaSkillNet.charging(p);
    }
    /** Cursor exchange in survival inventory. In creative the cursor belongs to the client, use inventory only. */
    static String equip(ServerPlayer p,boolean putOn,boolean cursor){
        if(!editable(p))return "请先收招，关闭其他容器。";
        if(worn(p)==putOn)return "";
        var menu=p.inventoryMenu;
        var inv=p.getInventory();
        if(cursor&&p.isCreative())return "创造背包请先把令牌放进物品栏。";
        if(!cursor&&!menu.getCarried().isEmpty())return "请先放下手中物品。";
        if(putOn){
            int index=cursor?-1:find(p);
            ItemStack in=cursor?menu.getCarried():index<0?ItemStack.EMPTY:inv.getItem(index);
            if(!token(in))return "此处只可放入武艺令。";
            p.getPersistentData().put(TOKEN,in.save(p.registryAccess()));
            if(cursor)menu.setCarried(ItemStack.EMPTY);
            else inv.setItem(index,ItemStack.EMPTY);
        }else{
            ItemStack out=pendant(p);
            if(!token(out))return "取令失败，原物仍保留。";
            if(cursor){
                if(!menu.getCarried().isEmpty())return "请先放下手中物品。";
                menu.setCarried(out);
            }else{
                int free=inv.getFreeSlot();
                if(free<0)return "背包已满，请先腾出一格。";
                inv.setItem(free,out);
            }
            p.getPersistentData().remove(TOKEN);
            clampQi(p);
        }
        inv.setChanged();
        menu.broadcastFullState();
        return putOn?"已佩戴武艺令。":"已取下。师承与配招仍保留。";
    }
    private static void clampQi(ServerPlayer p){
        int cap=QixiaQi.max(p);
        if(p.getPersistentData().getInt(QixiaQi.KEY)>cap)p.getPersistentData().putInt(QixiaQi.KEY,cap);
    }
    public static boolean knows(ServerPlayer p,String id){return p.getPersistentData().getBoolean(KNOWN+id);}
    public static Art get(ServerPlayer p,int index){
        if(!slot(index))return null;
        String id=p.getPersistentData().getString(SLOT+index);
        return !id.isEmpty()&&knows(p,id)?Art.get(id):null;
    }
    public static int where(ServerPlayer p,String id){
        for(int i=0;i<SIZE;i++)if(p.getPersistentData().getString(SLOT+i).equals(id))return i;
        return -1;
    }
    public static boolean active(ServerPlayer p,String id){
        return worn(p)&&knows(p,id)&&where(p,id)>=0;
    }
    public static boolean ready(ServerPlayer p,String id){
        if(p!=null && active(p,id) && p.isAlive()&&!p.isSpectator()&&!Gathering.bound(p))return true;
        if(p!=null)p.displayClientMessage(Component.literal("请向师父请教此招，佩令并装入招式栏。"),true);
        return false;
    }
    public static int selected(ServerPlayer p){return p.getPersistentData().getInt(SELECT);}
    public static Art current(ServerPlayer p){
        Art a=get(p,selected(p));
        return a!=null&&!a.passive()?a:null;
    }
    static String learn(ServerPlayer p,String teacher,Art a){
        if(a==null||!a.teacher().equals(teacher)||!editable(p)||!present(p))return "此人不能传授这门武艺。";
        if(knows(p,a.id()))return "已经学过此招。";
        int cost=a.tuition();
        if(!p.isCreative()&&p.experienceLevel<cost)return "请攒够 "+cost+" 级经验再来。";
        if(!p.isCreative()&&cost>0)p.giveExperienceLevels(-cost);
        p.getPersistentData().putBoolean(KNOWN+a.id(),true);
        return "习得「"+a.name()+"」，可拖入下方七格。";
    }
    static String bind(ServerPlayer p,Art a,int index){
        if(!slot(index)||!editable(p)||!present(p))return "此刻不能换招。";
        if(a!=null&&!knows(p,a.id()))return "尚未习得此招。";
        var data=p.getPersistentData();
        Art old=current(p);
        String key=SLOT+index;
        if(a==null)data.remove(key);
        else{
            int prior=where(p,a.id());
            if(prior>=0 && prior!=index)data.putString(SLOT+prior,data.getString(key));
            data.putString(key,a.id());
        }
        int next=old==null?-1:where(p,old.id());
        if(next<0)for(int i=0;i<SIZE;i++){
            Art option=get(p,i);
            if(option!=null&&!option.passive()){next=i;break;}
        }
        data.putInt(SELECT,Math.max(0,next));
        clampQi(p);
        return a==null?"已卸下。":"已装入第 "+(index+1)+" 格。";
    }
    static String select(ServerPlayer p,int index){
        if(!editable(p)||!present(p))return "请先收招。";
        Art a=get(p,index);
        if(a==null)return "此格尚未装配。";
        if(a.passive())return "心法随佩随用，无需主动施展。";
        p.getPersistentData().putInt(SELECT,index);
        return "当前招式  "+a.name();
    }
}
