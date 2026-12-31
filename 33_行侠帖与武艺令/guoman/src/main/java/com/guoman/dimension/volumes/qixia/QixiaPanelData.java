package com.guoman.dimension.volumes.qixia;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * 面板内容：标题 + 若干"左标签右值"的行 + 一排按钮 + 页脚。
 *
 * <p>为什么用一张纸而不是一屏控件：七侠的东西大多是"看一眼就走"——
 * 试剑簿看谁胜过、求艺看三门价钱、请战看规则。给它们做成可翻的列表，
 * 比在聊天栏刷七行强，也比做七个专用 Screen 省事。
 *
 * <p>数据只在打开那一刻下发一次（不接数据槽）：这些页面没有实时状态，
 * 关掉重开就是最新的。
 */
public final class QixiaPanelData {

    public static final int INK = 0xFF3E2E1E;
    public static final int GOLD = 0xFFC79A3A;
    public static final int SEAL = 0xFF9B3A2E;
    public static final int QUIET = 0xFF7A6549;
    public static final int JADE = 0xFF6CAC92;

    /** 界面宽度，Screen 与按钮坐标共用。 */
    public static final int W = 272;

    public record Row(String label, String value, int color) {
    }

    public record Btn(String label, String action, boolean enabled) {
    }

    private final String title;
    private final String subtitle;
    private String footer;
    private final List<Row> rows = new ArrayList<>();
    private final List<Btn> buttons = new ArrayList<>();

    public QixiaPanelData(String title) {
        this(title, null, null);
    }

    public QixiaPanelData(String title, String subtitle, String footer) {
        this.title = title == null ? "" : title;
        this.subtitle = subtitle;
        this.footer = footer;
    }

    public QixiaPanelData row(String label, String value, int color) {
        rows.add(new Row(label, value, color));
        return this;
    }

    public QixiaPanelData btn(String label, String action, boolean enabled) {
        buttons.add(new Btn(label, action, enabled));
        return this;
    }

    public QixiaPanelData footer(String text) {
        this.footer = text;
        return this;
    }

    public String title() {
        return title;
    }

    public String subtitle() {
        return subtitle;
    }

    public String footerText() {
        return footer;
    }

    public List<Row> rows() {
        return rows;
    }

    public List<Btn> buttons() {
        return buttons;
    }

    public int columns() {
        return buttons.size() >= 2 ? 2 : 1;
    }

    /** 按钮区高度（含上方留白）。 */
    public int buttonArea() {
        if (buttons.isEmpty()) {
            return 0;
        }
        int perCol = (buttons.size() + columns() - 1) / columns();
        return 10 + perCol * 26;
    }

    /** 整块面板高度，Menu 与 Screen 都按这个来。 */
    public int height() {
        int h = 10;
        h += 26;
        if (subtitle != null && !subtitle.isEmpty()) {
            h += 14;
        }
        h += 8;
        h += rows.size() * 14;
        h += 4;
        h += buttonArea();
        if (footer != null && !footer.isEmpty()) {
            h += 16;
        }
        h += 10;
        return h;
    }

    /** 服务端写、客户端读。 */
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(title, 200);
        buf.writeUtf(subtitle == null ? "" : subtitle, 200);
        buf.writeUtf(footer == null ? "" : footer, 200);
        buf.writeVarInt(rows.size());
        for (Row row : rows) {
            buf.writeUtf(row.label(), 200);
            buf.writeUtf(row.value(), 200);
            buf.writeInt(row.color());
        }
        buf.writeVarInt(buttons.size());
        for (Btn btn : buttons) {
            buf.writeUtf(btn.label(), 120);
            buf.writeUtf(btn.action(), 120);
            buf.writeBoolean(btn.enabled());
        }
    }

    public static QixiaPanelData read(FriendlyByteBuf buf) {
        String title = buf.readUtf(200);
        String subtitle = buf.readUtf(200);
        String footer = buf.readUtf(200);
        QixiaPanelData data = new QixiaPanelData(title, subtitle, footer);
        int rows = buf.readVarInt();
        for (int i = 0; i < rows; i++) {
            data.row(buf.readUtf(200), buf.readUtf(200), buf.readInt());
        }
        int buttons = buf.readVarInt();
        for (int i = 0; i < buttons; i++) {
            String label = buf.readUtf(120);
            String action = buf.readUtf(120);
            boolean enabled = buf.readBoolean();
            if (!label.isEmpty()) {
                data.btn(label, action, enabled);
            }
        }
        return data;
    }

    /** 离线样本：界面自检用。 */
    public static QixiaPanelData demo() {
        QixiaPanelData data = new QixiaPanelData("七侠试剑簿", "胜过本人 · 原地授艺 · 三门开书", null);
        data.row("◆ 虹猫　长虹剑", "胜过 / 授艺 / 3/3", 0xFFE05A4A);
        data.row("◆ 蓝兔　冰魄剑", "胜过 / 授艺 / 2/3", 0xFF6CA8E0);
        data.row("◆ 莎丽　紫云剑", "胜过 / 没入驻 / 1/3", 0xFFB07AD0);
        data.row("◇ 逗逗　雨花剑", "未试 / 未结交", QUIET);
        data.row("◇ 大奔　奔雷剑", "未试 / 未结交", QUIET);
        data.row("◇ 跳跳　青光剑", "未试 / 未结交", QUIET);
        data.row("◇ 达达　旋风剑", "未试 / 未结交", QUIET);
        data.btn("合上", "close", true);
        data.footer("手持试剑帖切磋，持武艺令请教。");
        return data;
    }

    /** 离线样本：请教一剑那张。 */
    public static QixiaPanelData demoDuel() {
        QixiaPanelData data = new QixiaPanelData("请教一剑 · 虹猫", "他执长虹剑，行火之道", null);
        data.row("剑围", "32 格 · 出围即弃剑", INK);
        data.row("时限", "一炷香，六十秒", INK);
        data.row("败了", "不罚不扣，随时再来", QUIET);
        data.row("胜了", "原地授艺 · 三门开书", GOLD);
        data.row("彩头", "侠义声望 +", GOLD);
        data.footer("剑影是本尊分身：同一具身子、会追、会出本门看家本事");
        data.btn("请战", "duel:hongmao", true);
        data.btn("罢手", "close", true);
        return data;
    }
}
