package com.guoman.dimension.client.tome;

import com.guoman.dimension.client.bestiary.QixiaBestiaryText;
import com.guoman.dimension.client.bestiary.CollectionArt;
import com.guoman.dimension.volumes.qixia.bestiary.FieldIndex;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryCatalog;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryEntry;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * 「七侠全录」：一册分章摊开的书。
 *
 * <p>版式沿用《山河图》那套——整册用色块与线画，不读贴图，窗口小的时候整体等比缩小。
 * 左页是章节页签 + 本页目录，右页是正文；两页各自滚轮独立，因为玩家翻目录和读正文
 * 是两件事（共用一个滚动条会互相顶掉）。
 *
 * <p>三处刻意的设计：
 * <ol>
 *   <li><b>正文在 JSON 里</b>：59 页文案不进 Java，改字不必编译（见 {@link QixiaTomeData}）；</li>
 *   <li><b>没收录的异兽照样占一行</b>，名字显示「？？？」——百科的一半用处是让人看见缺口；</li>
 *   <li><b>翻到哪一页就只读哪一页的补写文件</b>：逐帧读盘会把二十个小 json 读成每秒六十次。</li>
 * </ol>
 */
public class QixiaTomeScreen extends AbstractContainerScreen<QixiaBestiaryMenu> {

    private static final int W = 400;
    private static final int H = 232;

    private static final int PAGE_TINT = 0xFFEADFC4;
    private static final int PAGE_EDGE = 0xFFD6C6A2;
    private static final int INK = 0xFF3E2E1E;
    private static final int INK_SOFT = 0xFF6E5A42;
    private static final int INK_FAINT = 0xFF9A8A76;
    private static final int GOLD = 0xFFC79A3A;
    private static final int GOLD_DEEP = 0xFF8A6420;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int SPINE = 0xFF4A3728;
    private static final int HILITE = 0xFFF7EBD2;

    /** 左页：页签区与目录区。 */
    private static final int LIST_X = 16;
    private static final int LIST_W = W / 2 - 26;
    private static final int TAB_Y = 28;
    private static final int TAB_W = 40;
    private static final int TAB_H = 15;
    private static final int TAB_GAP = 2;
    private static final int TABS_PER_ROW = 4;
    private static final int ROW_H = 13;

    /** 右页：正文区。 */
    private static final int BODY_X = W / 2 + 14;
    private static final int BODY_W = W / 2 - 30;
    private static final int BODY_TOP = 32;
    private static final int BODY_BOTTOM = H - 24;
    private static final int ENTITY_TEXT_TOP = 108;

    /** 合成表：九宫格槽位与间距，右页宽度刚好放得下三格 + 箭头 + 成品。 */
    private static final int RECIPE_TOP = 38;
    private static final int RECIPE_SLOT = 20;
    private static final int RECIPE_PITCH = 22;
    private static final int RECIPE_TEXT_TOP = 140;

    /** 立绘源图尺寸：本工程实体贴图与立绘牌统一按 64×64 出。 */
    private static final int PORTRAIT_TEX = 64;
    private static final int CARD = 56;

    /** 一行画出来的正文：相对右页的偏移与颜色。{@code bar} 为真时左侧画一条题头色条。 */
    private record Line(String text, int dx, int dy, int color, boolean bar) {
    }

    private final List<int[]> tabRects = new ArrayList<>();
    private final List<int[]> pageRects = new ArrayList<>();

    private List<QixiaTomeData.Chapter> chapters;
    private int chapter;
    private int page;
    private int listScroll;
    private int bodyScroll;
    private int bodyHeight;

    protected final CollectionArt art=new CollectionArt();
    private final List<String> hidden=new ArrayList<>();
    private final java.util.Map<String,String> safeText=new java.util.HashMap<>();
    protected String mask(String raw){
        if(hidden.isEmpty())return raw;
        return safeText.computeIfAbsent(raw,text->{
            for(var name:hidden)text=text.replace(name,"□□");
            return text;
        });
    }
    private String recipeRow(String id){
        return id.startsWith("guoman:")?"item/"+id.substring(7):"";
    }
    private String sealed(QixiaTomeData.Page page){
        String id=page.isEntity()?page.entity():page.isRecipe()?recipeRow(page.recipe().result()):"";
        return id.isEmpty() || isUnlocked(id)?"":id;
    }
    private String textFor = "";
    private QixiaBestiaryText entityText = QixiaBestiaryText.blank();

    private int ox;
    private int oy;
    private double scale = 1.0;

    public QixiaTomeScreen(QixiaBestiaryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
        this.chapters = QixiaTomeData.chapters();
        for(var row:menu.rows()){
            var e=FieldIndex.get(row.id());
            if(row.unlocked() || e==null || !e.key().getNamespace().equals("guoman"))continue;
            String name=e.title().getString();
            if(name.length()>=2)hidden.add(name);
        }
        hidden.sort((a,b)->Integer.compare(b.length(),a.length()));
    }

    @Override
    protected void init() {
        super.init();
        this.imageWidth = W;
        this.imageHeight = H;
        double s = Math.min(1.0, Math.min((this.width - 24.0) / W, (this.height - 24.0) / H));
        this.scale = s;
        this.ox = (int) Math.round((this.width - W * s) / 2.0);
        this.oy = (int) Math.round((this.height - H * s) / 2.0);
        this.leftPos = ox;
        this.topPos = oy;
        this.chapters = QixiaTomeData.chapters();
        clampSelection();
    }

    private void clampSelection() {
        chapter = Math.max(0, Math.min(chapters.size() - 1, chapter));
        List<QixiaTomeData.Page> pages = chapters.get(chapter).pages();
        page = Math.max(0, Math.min(pages.size() - 1, page));
    }

    private QixiaTomeData.Chapter now() {
        return chapters.get(chapter);
    }

    private QixiaTomeData.Page nowPage() {
        List<QixiaTomeData.Page> pages = now().pages();
        return pages.get(Math.min(page, pages.size() - 1));
    }

    // ------------------------------------------------------------------ 渲染

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(ox, oy, 0);
        pose.scale((float) scale, (float) scale, 1.0F);

        drawBook(g);
        drawSidebar(g);
        drawBody(g);
        drawFooter(g);

        pose.popPose();
    }

    private void drawBook(GuiGraphics g) {
        g.fill(3, 4, W + 3, H + 4, 0x66000000);
        g.fill(-3, -3, W + 3, H + 3, SEAL);
        g.fill(-2, -2, W + 2, H + 2, 0xFF6E241C);
        g.fill(0, 0, W / 2 - 3, H, PAGE_TINT);
        g.fill(W / 2 + 3, 0, W, H, PAGE_TINT);
        g.fill(W / 2 - 3, 0, W / 2 + 3, H, SPINE);
        g.fill(W / 2 - 3, 0, W / 2 - 2, H, 0xFF2A1C12);
        frame(g, 6, 6, W / 2 - 8, H - 6, PAGE_EDGE);
        frame(g, W / 2 + 8, 6, W - 6, H - 6, PAGE_EDGE);
    }

    private void drawFooter(GuiGraphics g) {
        String left = (chapter + 1) + "/" + chapters.size() + " 章 · 第 " + (page + 1) + "/"
                + now().pages().size() + " 页";
        g.drawString(font, left, 18, H - 17, INK_FAINT, false);
        String right = "左键选页 · 滚轮翻 · 潜行右键生物可收录";
        g.drawString(font, right, W / 2 + 14, H - 17, INK_FAINT, false);
    }

    // ------------------------------------------------------------ 左页

    private void drawSidebar(GuiGraphics g) {
        tabRects.clear();
        pageRects.clear();

        g.drawString(font, QixiaTomeData.title(), LIST_X, 12, INK, false);
        String done = menu.unlockedCount() + "/" + menu.rows().size() + " 已录";
        g.drawString(font, done, LIST_X + LIST_W - font.width(done), 12, GOLD_DEEP, false);
        g.fill(LIST_X, 24, LIST_X + LIST_W, 25, 0x668A6420);

        // ---- 章节页签
        for (int i = 0; i < chapters.size(); i++) {
            int col = i % TABS_PER_ROW;
            int row = i / TABS_PER_ROW;
            int x = LIST_X + col * (TAB_W + TAB_GAP);
            int y = TAB_Y + row * (TAB_H + TAB_GAP);
            QixiaTomeData.Chapter c = chapters.get(i);
            boolean on = i == chapter;
            g.fill(x, y, x + TAB_W, y + TAB_H, on ? HILITE : 0x18000000);
            frame(g, x, y, x + TAB_W, y + TAB_H, on ? GOLD : 0x33D6C6A2);
            g.fill(x + 3, y + TAB_H / 2 - 2, x + 5, y + TAB_H / 2 + 2, c.color());
            g.drawString(font, c.cn(), x + 8, y + 4, on ? INK : INK_SOFT, false);
            tabRects.add(new int[]{x, y, x + TAB_W, y + TAB_H, i});
        }

        // ---- 本页目录
        int tabs = (chapters.size() + TABS_PER_ROW - 1) / TABS_PER_ROW;
        int top = TAB_Y + tabs * (TAB_H + TAB_GAP) + 4;
        int bottom = H - 24;
        List<QixiaTomeData.Page> pages = now().pages();
        listScroll = Math.max(0, Math.min(maxListScroll(top, bottom), listScroll));

        int cursor = top;
        for (int i = listScroll; i < pages.size(); i++) {
            if (cursor + ROW_H > bottom) {
                break;
            }
            QixiaTomeData.Page p = pages.get(i);
            boolean sel = i == page;
            boolean locked = !sealed(p).isEmpty();
            if (sel) {
                g.fill(LIST_X - 2, cursor - 1, LIST_X + LIST_W, cursor + ROW_H - 3, HILITE);
                frame(g, LIST_X - 2, cursor - 1, LIST_X + LIST_W, cursor + ROW_H - 3, GOLD);
            }
            g.fill(LIST_X, cursor + 2, LIST_X + 2, cursor + ROW_H - 5, now().color());
            String label = locked ? "尚未收录" : p.isEntity() || p.isRecipe()?p.title():mask(p.title());
            g.drawString(font, label, LIST_X + 7, cursor + 2, locked ? INK_FAINT : INK, false);
            if (p.isEntity()) {
                String mark = locked ? "未录" : "✔";
                g.drawString(font, mark, LIST_X + LIST_W - 4 - font.width(mark), cursor + 2,
                        locked ? INK_FAINT : GOLD_DEEP, false);
            } else if (p.isRecipe()) {
                String mark = "方";
                g.drawString(font, mark, LIST_X + LIST_W - 4 - font.width(mark), cursor + 2,
                        0x99C79A3A, false);
            }
            pageRects.add(new int[]{LIST_X - 2, cursor - 1, LIST_X + LIST_W, cursor + ROW_H - 3, i});
            cursor += ROW_H;
        }

        if (maxListScroll(top, bottom) > 0) {
            String hint = (listScroll > 0 ? "▲" : "") + (listScroll < maxListScroll(top, bottom) ? "▼ 滚轮" : "");
            g.drawString(font, hint, LIST_X + LIST_W - font.width(hint), bottom + 2, INK_FAINT, false);
        }
    }

    private int listTop() {
        int tabs = (chapters.size() + TABS_PER_ROW - 1) / TABS_PER_ROW;
        return TAB_Y + tabs * (TAB_H + TAB_GAP) + 4;
    }

    private int maxListScroll(int top, int bottom) {
        int rows = Math.max(1, (bottom - top) / ROW_H);
        return Math.max(0, now().pages().size() - rows);
    }

    private boolean isUnlocked(String entityId) {
        QixiaBestiaryMenu.Row row = menu.row(entityId);
        return row != null && row.unlocked();
    }

    // ------------------------------------------------------------ 右页

    private void drawBody(GuiGraphics g) {
        QixiaTomeData.Page p = nowPage();
        String id=sealed(p);
        if(!id.isEmpty()){
            g.drawString(font,"尚未收录",BODY_X,14,INK,false);
            g.fill(BODY_X,26,BODY_X+BODY_W,27,SEAL);
            var entry=FieldIndex.get(id);
            if(entry!=null)art.sealed(g,entry,BODY_X,35,BODY_W,101);
            g.drawString(font,p.isRecipe()?"取得实物后解锁配方。":"交互、持册潜行观察或击败。",BODY_X,151,INK_SOFT,false);
            g.drawString(font,"返回图鉴可查看收录进度。",BODY_X,169,GOLD_DEEP,false);
            bodyHeight=0;bodyScroll=0;
            return;
        }
        g.drawString(font,selectedName(),BODY_X,14,INK,false);
        g.fill(BODY_X, 26, BODY_X + BODY_W, 27, (now().color() & 0x00FFFFFF) | 0x88000000);

        if (p.isEntity()) {
            drawEntityPage(g, p);
        } else if (p.isRecipe()) {
            drawRecipePage(g, p);
        } else {
            drawTextPage(g, p);
        }
    }

    private void drawTextPage(GuiGraphics g, QixiaTomeData.Page p) {
        List<Line> lines = new ArrayList<>();
        int cursor = 0;
        for (String source : p.body()) {
            String raw=mask(source);
            if (raw.isBlank()) {
                cursor += 6;
                continue;
            }
            if (raw.startsWith("## ")) {
                cursor += 3;
                lines.add(new Line(raw.substring(3), 0, cursor, SEAL, true));
                cursor += 13;
                continue;
            }
            if (raw.startsWith("- ")) {
                List<String> wrapped = wrap(raw.substring(2), BODY_W - 10);
                for (int i = 0; i < wrapped.size(); i++) {
                    lines.add(new Line((i == 0 ? "· " : "  ") + wrapped.get(i), 2, cursor, INK, false));
                    cursor += 11;
                }
                cursor += 1;
                continue;
            }
            for (String wrapped : wrap(raw, BODY_W - 2)) {
                lines.add(new Line(wrapped, 2, cursor, INK_SOFT, false));
                cursor += 11;
            }
        }
        bodyHeight = cursor;
        int limit = BODY_BOTTOM - BODY_TOP;
        bodyScroll = Math.max(0, Math.min(Math.max(0, bodyHeight - limit), bodyScroll));

        for (Line line : lines) {
            int y = BODY_TOP + line.dy() - bodyScroll;
            if (y < BODY_TOP - 12 || y > BODY_BOTTOM) {
                continue;
            }
            if (line.bar()) {
                g.fill(BODY_X + line.dx(), y + 1, BODY_X + line.dx() + 3, y + 8, SEAL);
            }
            g.drawString(font, line.text(), BODY_X + line.dx() + (line.bar() ? 6 : 0), y, line.color(), false);
        }
        scrollHint(g, BODY_X + BODY_W, BODY_BOTTOM, bodyHeight > limit, bodyScroll);
    }

    private void drawEntityPage(GuiGraphics g, QixiaTomeData.Page p) {
        QixiaBestiaryEntry entry = QixiaBestiaryCatalog.byId(p.entity());
        if (entry == null) {
            g.drawString(font, "这一条在名册里找不到。", BODY_X, BODY_TOP, INK_FAINT, false);
            return;
        }
        QixiaBestiaryMenu.Row row = menu.row(entry.id());
        boolean unlocked = row != null && row.unlocked();
        if (!entry.id().equals(textFor)) {
            textFor = entry.id();
            entityText = QixiaBestiaryText.of(entry);
        }
        QixiaBestiaryText text = entityText;

        // ---- 立绘牌 / 一字牌
        int cy = BODY_TOP;
        g.fill(BODY_X, cy, BODY_X + CARD, cy + CARD, 0xFF2A1C12);
        if (unlocked) {
            ResourceLocation background = text.background();
            if (background != null) {
                g.blit(background, BODY_X, cy, CARD, CARD, 0F, 0F, PORTRAIT_TEX, PORTRAIT_TEX,
                        PORTRAIT_TEX, PORTRAIT_TEX);
            } else {
                g.fill(BODY_X, cy, BODY_X + CARD, cy + CARD, (entry.kind().color() & 0x00FFFFFF) | 0xCC000000);
                var pose = g.pose();
                pose.pushPose();
                pose.translate(BODY_X + 10, cy + 8, 0);
                pose.scale(4F, 4F, 1F);
                g.drawString(font, entry.initial(), 0, 0, 0xFFF6E3A1, false);
                pose.popPose();
            }
            frame(g, BODY_X, cy, BODY_X + CARD, cy + CARD, GOLD_DEEP);
        } else {
            g.fill(BODY_X, cy, BODY_X + CARD, cy + CARD, 0xFF3A3026);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(BODY_X + 16, cy + 8, 0);
            pose.scale(4F, 4F, 1F);
            g.drawString(font, "？", 0, 0, 0xFF6E6252, false);
            pose.popPose();
            frame(g, BODY_X, cy, BODY_X + CARD, cy + CARD, 0xFF6E6252);
        }

        // ---- 名字与分卷
        int tx = BODY_X + CARD + 10;
        g.drawString(font, unlocked ? entry.cn() : "尚未收录", tx, cy + 2, unlocked ? INK : INK_FAINT, false);
        g.drawString(font, "卷 · " + entry.kind().cn(), tx, cy + 16, entry.kind().color(), false);
        g.drawString(font, unlocked ? "已录" : "缺", tx, cy + 30, unlocked ? GOLD_DEEP : SEAL, false);
        g.drawString(font, unlocked ? "气血/护甲/攻击" : "潜行右键或击败", tx, cy + 42, INK_FAINT, false);

        // ---- 数值
        if (unlocked && row != null) {
            String stats = "血 " + num(row.health()) + "　甲 " + num(row.armor()) + "　攻 " + num(row.damage());
            g.drawString(font, stats, BODY_X, cy + CARD + 5, INK_SOFT, false);
        } else {
            g.drawString(font, "收进录里才看得到真值", BODY_X, cy + CARD + 5, INK_FAINT, false);
        }
        g.fill(BODY_X, cy + CARD + 17, BODY_X + BODY_W, cy + CARD + 18, 0x448A6420);

        // ---- 三段文字（可滚）
        int top = ENTITY_TEXT_TOP;
        List<Line> lines = new ArrayList<>();
        int cursor = 0;
        if (!unlocked) {
            for (String s : wrap("这一页还空着。收进录里之后，行迹、传说与何处寻都会补上。", BODY_W)) {
                lines.add(new Line(s, 0, cursor, INK_FAINT, false));
                cursor += 11;
            }
        } else {
            cursor = entitySection(lines, cursor, "行迹", text.behaviorOr(entry.behavior()), INK);
            cursor = entitySection(lines, cursor, "传说", text.storyOr(entry.story()), INK_SOFT);
            entitySection(lines, cursor, "何处寻", text.findingOr(entry.finding()), INK_SOFT);
        }
        bodyHeight = cursor;
        int limit = BODY_BOTTOM - top;
        bodyScroll = Math.max(0, Math.min(Math.max(0, bodyHeight - limit), bodyScroll));
        for (Line line : lines) {
            int y = top + line.dy() - bodyScroll;
            if (y < top - 12 || y > BODY_BOTTOM) {
                continue;
            }
            if (line.bar()) {
                g.fill(BODY_X + line.dx(), y + 1, BODY_X + line.dx() + 3, y + 8, SEAL);
            }
            g.drawString(font, line.text(), BODY_X + line.dx() + (line.bar() ? 6 : 0), y, line.color(), false);
        }
        scrollHint(g, BODY_X + BODY_W, BODY_BOTTOM, bodyHeight > limit, bodyScroll);
    }

    /**
     * 合成表页：左边九宫格（有序配方）或一排材料（无序配方），右边箭头与成品。
     *
     * <p>图标用 {@code renderItem} 现场画，不读贴图：这样书里写的是物品 id，
     * 换材质包、换语言都跟着走，也不会因为某张 icon 改名就让整页变紫黑格。
     */
    private void drawRecipePage(GuiGraphics g, QixiaTomeData.Page p) {
        QixiaTomeData.Recipe recipe = p.recipe();
        boolean shaped = recipe.shaped();

        // 底板：让九宫格从纸色里托出来一层
        g.fill(BODY_X - 4, RECIPE_TOP - 8, BODY_X + RECIPE_SLOT + RECIPE_PITCH * 2 + 6,
                RECIPE_TOP + RECIPE_SLOT + RECIPE_PITCH * 2 + 4, 0x1E8A6420);

        int cells = shaped ? 9 : Math.min(9, recipe.items().size());
        for (int i = 0; i < cells; i++) {
            int cx = BODY_X + (i % 3) * RECIPE_PITCH;
            int cy = RECIPE_TOP + (i / 3) * RECIPE_PITCH;
            g.fill(cx, cy, cx + RECIPE_SLOT, cy + RECIPE_SLOT, 0x33FFF6E2);
            frame(g, cx, cy, cx + RECIPE_SLOT, cy + RECIPE_SLOT, 0x66A88A56);
            String id = shaped ? recipe.grid().get(i) : recipe.items().get(i);
            ItemStack stack = icon(id);
            var ingredient=FieldIndex.get(recipeRow(id));
            if(ingredient!=null && !isUnlocked(ingredient.id())){
                art.sealed(g,ingredient,cx+1,cy+1,18,18);
            }else if (!stack.isEmpty()) {
                g.renderItem(stack, cx + 2, cy + 2);
            } else if (!id.isEmpty()) {
                // 标签类材料（例如 #minecraft:planks）画一个"料"字，不硬塞一个具体物品
                g.drawString(font, "料", cx + 7, cy + 6, INK_FAINT, false);
            }
        }

        // 箭头 + 成品
        int ax = BODY_X + RECIPE_SLOT + RECIPE_PITCH * 2 + 12;
        int ay = RECIPE_TOP + RECIPE_SLOT + RECIPE_PITCH - 8;
        g.drawString(font, "→", ax, ay, GOLD_DEEP, false);
        int rx = ax + 14;
        g.fill(rx, ay - 8, rx + 24, ay + 16, 0x44C79A3A);
        frame(g, rx, ay - 8, rx + 24, ay + 16, GOLD);
        ItemStack result = icon(recipe.result());
        if (!result.isEmpty()) {
            g.renderItem(result, rx + 4, ay - 4);
            if (recipe.count() > 1) {
                String n = String.valueOf(recipe.count());
                g.drawString(font, n, rx + 19 - font.width(n), ay + 9, INK, false);
            }
        }

        // 成品名与"有序/无序"
        String name = result.isEmpty() ? recipe.result() : result.getHoverName().getString();
        g.drawString(font, name, BODY_X, RECIPE_TOP + RECIPE_SLOT + RECIPE_PITCH * 2 + 6, INK, false);
        g.drawString(font, shaped ? "有序合成" : "无序合成 · 摆放随意",
                BODY_X, RECIPE_TOP + RECIPE_SLOT + RECIPE_PITCH * 2 + 18, INK_FAINT, false);

        // 说明正文（可滚）
        List<Line> lines = new ArrayList<>();
        int cursor = 0;
        for (String source : p.body()) {
            String raw=mask(source);
            if (raw.isBlank()) {
                cursor += 6;
                continue;
            }
            if (raw.startsWith("## ")) {
                cursor += 3;
                lines.add(new Line(raw.substring(3), 0, cursor, SEAL, true));
                cursor += 13;
                continue;
            }
            if (raw.startsWith("- ")) {
                for (String s : wrap(raw.substring(2), BODY_W - 10)) {
                    lines.add(new Line("· " + s, 2, cursor, INK, false));
                    cursor += 11;
                }
                cursor += 1;
                continue;
            }
            for (String s : wrap(raw, BODY_W - 2)) {
                lines.add(new Line(s, 2, cursor, INK_SOFT, false));
                cursor += 11;
            }
        }
        bodyHeight = cursor;
        int limit = BODY_BOTTOM - RECIPE_TEXT_TOP;
        bodyScroll = Math.max(0, Math.min(Math.max(0, bodyHeight - limit), bodyScroll));
        for (Line line : lines) {
            int y = RECIPE_TEXT_TOP + line.dy() - bodyScroll;
            if (y < RECIPE_TEXT_TOP - 12 || y > BODY_BOTTOM) {
                continue;
            }
            if (line.bar()) {
                g.fill(BODY_X + line.dx(), y + 1, BODY_X + line.dx() + 3, y + 8, SEAL);
            }
            g.drawString(font, line.text(), BODY_X + line.dx() + (line.bar() ? 6 : 0), y, line.color(), false);
        }
        scrollHint(g, BODY_X + BODY_W, BODY_BOTTOM, bodyHeight > limit, bodyScroll);
    }

    /** 物品 id → 图标。查不到就回空（页面画"料"字或留白，不抛异常）。 */
    private static ItemStack icon(String id) {
        if (id == null || id.isEmpty() || id.startsWith("#")) {
            return ItemStack.EMPTY;
        }
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** 正文起点：图鉴页给立绘让位，合成表页给九宫格让位。 */
    private int contentTop() {
        QixiaTomeData.Page p = nowPage();
        if (p.isEntity()) {
            return ENTITY_TEXT_TOP;
        }
        return p.isRecipe() ? RECIPE_TEXT_TOP : BODY_TOP;
    }

    private int entitySection(List<Line> lines, int cursor, String title, String text, int color) {
        if(text!=null)text=mask(text);
        lines.add(new Line(title, 0, cursor, SEAL, true));
        cursor += 13;
        for (String s : wrap(text, BODY_W - 6)) {
            lines.add(new Line(s, 4, cursor, color, false));
            cursor += 11;
        }
        return cursor + 4;
    }

    private void scrollHint(GuiGraphics g, int right, int bottom, boolean needed, int scroll) {
        if (!needed) {
            return;
        }
        String hint = "滚轮";
        g.drawString(font, hint, right - font.width(hint), bottom + 2, INK_FAINT, false);
    }

    private static String num(float value) {
        if (value < 0) {
            return "—";
        }
        return value == Math.round(value) ? String.valueOf((int) value) : String.format("%.1f", value);
    }

    /** 按像素宽断行。中英混排都按字宽算，够用；这里不追求两端对齐。 */
    private List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return out;
        }
        StringBuilder line = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (font.width(line.toString() + c) > width && line.length() > 0) {
                out.add(line.toString());
                line.setLength(0);
            }
            line.append(c);
        }
        if (line.length() > 0) {
            out.add(line.toString());
        }
        return out;
    }

    // ------------------------------------------------------------------ 输入

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int[] rect : tabRects) {
                if (inside(mouseX, mouseY, rect)) {
                    chapter = rect[4];
                    page = 0;
                    listScroll = 0;
                    bodyScroll = 0;
                    return true;
                }
            }
            for (int[] rect : pageRects) {
                if (inside(mouseX, mouseY, rect)) {
                    page = rect[4];
                    bodyScroll = 0;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY);
        double x = (mouseX - ox) / scale;
        if (x < W / 2.0) {
            int max = maxListScroll(listTop(), H - 24);
            listScroll = Math.max(0, Math.min(max, listScroll - step));
        } else {
            int top = contentTop();
            int limit = BODY_BOTTOM - top;
            int max = Math.max(0, bodyHeight - limit);
            bodyScroll = Math.max(0, Math.min(max, bodyScroll - step * 12));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 263) { // ←
            return move(-1);
        }
        if (keyCode == 262) { // →
            return move(1);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean move(int delta) {
        List<QixiaTomeData.Page> pages = now().pages();
        int next = page + delta;
        if (next < 0) {
            if (chapter == 0) {
                return true;
            }
            chapter--;
            next = now().pages().size() - 1;
        } else if (next >= pages.size()) {
            if (chapter == chapters.size() - 1) {
                return true;
            }
            chapter++;
            next = 0;
        }
        page = next;
        bodyScroll = 0;
        int top = listTop();
        int rows = Math.max(1, (H - 24 - top) / ROW_H);
        listScroll = Math.max(0, Math.min(Math.max(0, now().pages().size() - rows), page - 1));
        return true;
    }

    private boolean inside(double mx, double my, int[] rect) {
        double x = (mx - ox) / scale;
        double y = (my - oy) / scale;
        return x >= rect[0] && x <= rect[2] && y >= rect[1] && y <= rect[3];
    }

    private static void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // 书名与页码都画在页内，这里不重复
    }

    @Override
    protected void containerTick() {
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        super.containerTick();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 自检用：当前页标题。 */
    public String selectedName() {
        var p=nowPage();
        if(!sealed(p).isEmpty())return "尚未收录";
        return p.isEntity() || p.isRecipe()?p.title():mask(p.title());
    }
}


