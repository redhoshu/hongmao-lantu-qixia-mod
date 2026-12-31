package com.guoman.dimension.volumes.qixia.bestiary;

import com.guoman.dimension.GuomanMod;
import net.minecraft.resources.ResourceLocation;

/**
 * 一条异兽录条目。
 *
 * <p>字段分工照搬《星幻之旅》的设计：<b>数值由服务端现读实体类型</b>（见 {@link QixiaBestiaryMenu}），
 * <b>文字由作者写死</b>，两边不混。理由很实在——数值会随平衡调整变，写死就一定会过期；
 * 文字是设定，跟着版本走反而是优点。
 *
 * @param id      实体注册名（不含命名空间），例如 {@code qixia_hero_hongmao}
 * @param cn      册上写的名字
 * @param kind    分卷
 * @param behavior 行迹：打起来是什么样
 * @param story   传说：来历
 * @param finding 何处寻：怎么遇到它
 * @param portrait 立绘（可空）。空则画"一字牌"——用名字首字做版式，不硬凑一张丑图
 */
public record QixiaBestiaryEntry(String id, String cn, QixiaBestiaryKind kind,
                                 String behavior, String story, String finding,
                                 String portrait) {

    public boolean item(){return id.startsWith("item/");}
    public net.minecraft.network.chat.Component title(){
        if(item())return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(key()).getDescription();
        if(id.contains(":") || cn.isBlank())return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(key()).getDescription();
        return net.minecraft.network.chat.Component.literal(cn);
    }

    /** 完整资源位置，用于查 {@code EntityType}。 */
    public ResourceLocation key() {
        if(item())return ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,id.substring(5));
        return id.contains(":") ? ResourceLocation.parse(id) : ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, id);
    }

    /** 收录标记在玩家持久数据里的键。前缀和信物图鉴（{@code qixia:codex:*}）分开，互不干扰。 */
    public String flag() {
        return "qixia:bestiary:" + id;
    }

    /** 名字首字：没有立绘时当版式底纹用。 */
    public String initial() {
        return cn.isEmpty() ? "？" : cn.substring(0, 1);
    }
}