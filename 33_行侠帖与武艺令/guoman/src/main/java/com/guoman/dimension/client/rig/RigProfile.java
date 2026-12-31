package com.guoman.dimension.client.rig;

import java.util.List;
import net.minecraft.world.entity.Mob;

/**
 * 一个角色的"动作配方"：用哪套骨头、多高、走/站/打/挨/跪分别放哪段动画。
 *
 * <p>动画名直接取 Blockbench 里作者起的那几个（idle / walk / attack / death …），
 * 这里只做映射，不在代码里另起一套名字——照着 bbmodel 就能对上。
 *
 * <p>{@code emotes} 是"闲着没事干"的小动作库（表情、抖腿、端酒、抱拳）。
 * 站着不动时隔几秒抽一段出来放，放完回 idle。GPT 版那几副模型每副都带 8–10 个
 * {@code face_*} / {@code expression_*} 段，不进这张表就永远看不到。
 */
public record RigProfile(String rig, float targetHeight,
                         String idle, String walk, String run,
                         String attack, String hurt, String death, String special,
                         List<String> emotes) {

    /** 老配方的九参写法：不带表情库。 */
    public RigProfile {
        if (run==null) run="run";
        if (attack==null || rig.equals("bai_mao")) attack="attack";
        if (hurt==null) hurt="hurt";
        if (death==null) death="death";
    }

    public RigProfile(String rig, float targetHeight,
                      String idle, String walk, String run,
                      String attack, String hurt, String death, String special) {
        this(rig, targetHeight, idle, walk, run, attack, hurt, death, special, null);
    }

    public RigModel.Clip pick(RigModel model, String name) {
        return name == null ? null : model.clip(name);
    }

    public boolean wantsRun(Mob entity) {
        return run != null;
    }
}