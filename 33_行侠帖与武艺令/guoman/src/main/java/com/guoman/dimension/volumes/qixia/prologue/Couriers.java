package com.guoman.dimension.volumes.qixia.prologue;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import java.util.List;

/** Paper can be read or misplaced. Only the server-side quest can deliver the message. */
public final class Couriers extends Item {
    private final int kind;
    public Couriers(int kind){super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));this.kind=kind;}
    public static final String[][] LINES={
        {"青竹帖  ·  白猫","主世界平地右键选址，原处再次右键动工。","竹舍朝南，门阶向北延伸九格，屋宽九格。"},
        {"虹儿亲启","火海一别","为父醒在星海之下","幸得这位小侠相救","如今身体已无大碍","莫为寻我独涉险境","护好麒麟寻齐六剑","爹等你的消息","父字"},
        {"父亲大人亲启","看见您惯用的折痕","我才敢信这封信","真的出自您手","孩儿一切安好","定与六侠护好麒麟","待到山河重归清平","我亲自来接您","虹儿敬上"},
        {"小侠亲启","那颗金苹果的甜","我至今还记得","你说山谷守住了","虹儿和麒麟都平安","这下我能睡个好觉","等虹儿也回来了","咱们再削两柄竹剑","白猫留字"}
    };
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
        if(kind==0){
            if(p instanceof ServerPlayer server)for(String s:LINES[kind])EndGuest.say(server,s,ChatFormatting.GOLD);
        }else if(l.isClientSide()&&p.isAlive()){
            com.guoman.dimension.client.HomewardLetter.open(kind);
        }
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),l.isClientSide);
    }
    @Override public InteractionResult useOn(UseOnContext c){
        if(kind!=0)return InteractionResult.PASS;
        if(c.getPlayer() instanceof ServerPlayer p)BambooHome.propose(c,p);
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        String hint=kind==0?"主世界右键平地选址，再点确认":kind==1?"递给火枫林猫家庄的虹猫":"亲手交还白猫";
        lines.add(Component.literal(hint).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(kind==0?"门朝南  ·  九格见方":"右键空处读信  ·  /baimao 寻人").withStyle(ChatFormatting.GRAY));
    }
}