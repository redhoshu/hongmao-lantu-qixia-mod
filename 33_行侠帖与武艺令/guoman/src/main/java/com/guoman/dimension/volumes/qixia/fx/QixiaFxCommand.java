package com.guoman.dimension.volumes.qixia.fx;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.WeakHashMap;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /qixiafx} —— 程序化特效的预览入口。
 *
 * <pre>
 * /qixiafx 001            放"命中"段，默认 2.4 格
 * /qixiafx 001 charge     只放蓄能段
 * /qixiafx 001 all        剑气 → 命中 → 消散
 * /qixiafx 133d all 4.5   整套，尺寸 4.5 格
 * </pre>
 *
 * <p>做特效的时候不可能每次都进游戏放一遍技能，这条命令就是给"逐个过一遍"用的：
 * 位置固定在眼前 2.9 格，方向跟着视线，转个身就能换个背景看。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaFxCommand {

    /** 需要 OP：这命令只用于调试，别让玩家拿去刷屏。 */
    private static final int PERMISSION = 2;

    private static final List<String> IDS;

    static {
        List<String> ids = new ArrayList<>(150);
        for (int i = 1; i <= 140; i++) {
            String s = String.format("%03d", i);
            ids.add(s);
            if (i == 129) {
                ids.add("129a");
                ids.add("129b");
                ids.add("129c");
            }
            if (i == 133) {
                ids.add("133a");
                ids.add("133b");
                ids.add("133c");
                ids.add("133d");
            }
        }
        IDS = List.copyOf(ids);
    }

    // An operator can rehearse a form locally in third person without dispatching damage.
    private static final List<String> SHOW=List.of("huowu","baifeng","ziqi","jiutian","dayu","leidian","tianqin","mojiao","hebi");
    private static final String[] ART={"huowu.shisan","bingpo.baifenghuichao","ziyun.ziqidonglai","benlei.leitingwanjun",
        "yuhua.dayufenfei","qingguang.dianshanleiming","xuanfeng.tianqinshengong","mojiao.boss.3.1.lane","combo.qijianhebi"};
    private record Preview(String art,ServerLevel world,int due){}
    private static final WeakHashMap<ServerPlayer,Preview> preview=new WeakHashMap<>();
    private static int practice(CommandSourceStack s,String key){
        var p=s.getPlayer();
        int index=SHOW.indexOf(key);
        if(p==null||index<0||!p.isAlive()||p.isSpectator()||preview.containsKey(p)
                ||!EpicArts.free(p)||CombatStroke.winding(p)){
            s.sendFailure(Component.literal("请在空闲时使用，招式为 "+String.join(" / ",SHOW)));return 0;
        }
        preview.put(p,new Preview(ART[index],p.serverLevel(),p.tickCount+10));
        PacketDistributor.sendToPlayer(p,new StrokePayload(p.getId(),ART[index],-1,1f,10,CombatStroke.aim(p,5)));
        return 1;
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){preview.clear();}
    @SubscribeEvent public static void tick(ServerTickEvent.Post e){
        for(var it=preview.entrySet().iterator();it.hasNext();){
            var row=it.next();var p=row.getKey();var a=row.getValue();
            if(p==null||!p.isAlive()||p.isRemoved()||p.level()!=a.world()||p.isSpectator()
                    ||CombatStroke.winding(p)||!EpicArts.free(p)){it.remove();continue;}
            if(p.tickCount<a.due())continue;
            it.remove();
            PacketDistributor.sendToPlayer(p,new StrokePayload(p.getId(),a.art(),-1,-1f,0,CombatStroke.aim(p,5)));
        }
    }

    private QixiaFxCommand() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("qixiafx")
                .requires(source -> source.hasPermission(PERMISSION))
                .then(Commands.literal("form")
                .then(Commands.argument("name",StringArgumentType.word())
                    .suggests((ctx,b)->SharedSuggestionProvider.suggest(SHOW,b))
                    .executes(ctx->practice(ctx.getSource(),StringArgumentType.getString(ctx,"name")))))
            .then(Commands.argument("id", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(IDS, builder))
                        .executes(context -> run(context.getSource(),
                                StringArgumentType.getString(context, "id"), "hit", 2.4F))
                        .then(Commands.argument("segment", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        List.of("charge", "hit", "dissipate", "all"), builder))
                                .executes(context -> run(context.getSource(),
                                        StringArgumentType.getString(context, "id"),
                                        StringArgumentType.getString(context, "segment"), 2.4F))
                                .then(Commands.argument("scale", FloatArgumentType.floatArg(0.2F, 14.0F))
                                        .executes(context -> run(context.getSource(),
                                                StringArgumentType.getString(context, "id"),
                                                StringArgumentType.getString(context, "segment"),
                                                FloatArgumentType.getFloat(context, "scale")))))));
    }

    private static int run(CommandSourceStack source, String id, String segment, float scale) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("这条命令要在游戏里用（需要视线方向）"));
            return 0;
        }
        String fx = id.toLowerCase(java.util.Locale.ROOT);
        if (!IDS.contains(fx)) {
            source.sendFailure(Component.literal("§7没有这个编号：" + id + "（001–140，另有 129a–c、133a–d）"));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();
        if ("all".equals(segment)) {
            QixiaSkillFx.cast(level, player, fx, scale);
            source.sendSuccess(() -> Component.literal(
                    "§d整套：" + fx + "  尺寸 " + scale).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            return 1;
        }

        QixiaSkillParticles.Segment seg = QixiaSkillParticles.Segment.byName(segment);
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(2.9)).add(0.0, -0.15, 0.0);
        QixiaSkillFx.play(level, at, fx, seg, scale, QixiaSkillFx.SEGMENT_TICKS, 0.0F);
        source.sendSuccess(() -> Component.literal(
                "§d" + fx + " / " + seg.key + "  尺寸 " + scale).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return 1;
    }
}