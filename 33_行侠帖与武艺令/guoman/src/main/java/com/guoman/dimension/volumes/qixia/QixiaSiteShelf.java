package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * 场地台地：让地形自己走到建筑脚下去，而不是把建筑搬进山里。
 *
 * <p>这个模组的地形是原版噪声（起伏 ±30 格），可全世界的"人定高度"只有两个数：
 * 环上 72、核心环 96。以前的做法是先量地形、再把建筑挪到"当地 85% 分位"，于是：
 * 建筑是平的、地形是斜的，交界处只能靠十几格缓坡硬接，接不住就成悬崖；而且建筑一挪，
 * 锚点平台、路面、长卷（都写死在 72）全跟它错位。
 *
 * <p>现在反过来：<b>先按 {@link QixiaSites} 把每一列地形改成该有的高度</b>，再让建筑落在
 * 它自己的 {@code oy} 上。三件事同时成立：
 * <ol>
 *   <li><b>台面</b>：占地外扩 {@link QixiaSites#PAD} 格内一律削成 {@code padY}，树冠草丛一起清；</li>
 *   <li><b>裙边</b>：往外按 smootherstep 落到天然高度，宽度随高差 24~72 格（约 1:2.6 的坡），
 *       中间叠值噪声起伏；陡处露石、缓处铺该群系地表；</li>
 *   <li><b>不改河湖</b>：天然是水面的列跳过，不把湖填成岛。</li>
 * </ol>
 *
 * <p>台面同步做（一万列出头，落位前必须到位），裙边排队逐 tick 铺（每 tick 最多 900 列，软预算 5 毫秒），
 * 玩家走到跟前时，台地与缓坡都已经在那儿了。
 */
public final class QixiaSiteShelf {

    /** 每 tick 处理的列数上限。 */
    private static final int COLUMNS_PER_TICK = 900;
    /** 柱状扫描的上下范围。 */
    private static final int SCAN_UP = 72;
    private static final int SCAN_DOWN = 96;

    private static final long SLICE_NANOS = 5_000_000L;

    /** 队列跟随当前七侠维度。写盘只记录未完行和前一行，整张地形无需复制。 */
    private static final class Pending extends SavedData {
        final Set<String> pads = new HashSet<>();
        final ArrayDeque<Job> jobs = new ArrayDeque<>();
        static Pending of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(
                    new Factory<>(Pending::new,Pending::load),"guoman_qixia_aprons");
        }
        static Pending load(CompoundTag tag,HolderLookup.Provider provider) {
            Pending data=new Pending();
            for (int i=0;i<Math.min(tag.getInt("n"),QixiaSites.all().size());i++) {
                CompoundTag t=tag.getCompound("job"+i);
                QixiaSites.Site site=QixiaSites.of(t.getString("path"));
                if (site==null) continue;
                Job job=new Job(site);
                int[] prev=t.getIntArray("prev"), curr=t.getIntArray("curr");
                if (prev.length==job.w && curr.length==job.w && t.getInt("depth")==job.d) {
                    job.cursor=Math.clamp(t.getInt("cursor"),0,job.d*job.w);
                    job.prev=prev;
                    job.curr=curr;
                }
                data.jobs.add(job);
            }
            return data;
        }
        @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider provider) {
            int n=0;
            for (Job job: jobs) {
                var t=new CompoundTag();
                t.putString("path",job.site.path());
                t.putInt("depth",job.d);
                t.putInt("cursor",job.cursor);
                t.putIntArray("prev",job.prev.clone());
                t.putIntArray("curr",job.curr.clone());
                tag.put("job"+n++,t);
            }
            tag.putInt("n",n);
            return tag;
        }
    }
    /** 自检对象：它们的裙边先铺、铺完先报。 */
    private static final Set<String> WATCHED = Set.of(QixiaV16Probe.WATCHED);

    private QixiaSiteShelf() {
    }

    // ---------------------------------------------------------------- 对外

    /**
     * 落位前把台面整出来，返回台面高度（就是建筑自己的 oy）。
     *
     * <p>同步执行：占地 + 外扩 6 格的方框，一座 90×90 的建筑约一万列，几十毫秒。
     */
    public static int raisePad(ServerLevel level, QixiaSites.Site site) {
        if (!Pending.of(level).pads.add(site.path())) {
            return site.padY();
        }
        int cut = 0;
        int fill = 0;
        int x0 = site.x0() - QixiaSites.PAD;
        int x1 = site.x0() + site.w() - 1 + QixiaSites.PAD;
        int z0 = site.z0() - QixiaSites.PAD;
        int z1 = site.z0() + site.d() - 1 + QixiaSites.PAD;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int cur = surface(level, x, z, site.padY());
                if (cur == Integer.MIN_VALUE) {
                    continue;
                }
                int[] count = levelColumn(level, x, z, site.padY(), cur);
                cut += count[0];
                fill += count[1];
                put(level, x, site.padY(), z, surfaceBlock(site.biomeId()));
            }
        }
        if ("qixia_yuchan_palace".equals(site.path()))levelCourt(level);
        GuomanMod.LOGGER.info("[七侠] 场地台地 {}：y={}，削 {} 块 / 垫 {} 块，台面 {}×{}（{}-{} / {}-{}）",
                site.title(), site.padY(), cut, fill, x1 - x0 + 1, z1 - z0 + 1, x0, x1, z0, z1);
        return site.padY();
    }

    private static void levelCourt(ServerLevel level){
        BlockPos p=QixiaScenery.UMBRELLA_COURT;
        int y=p.getY();
        for(int dx=-111;dx<=18;dx++)for(int dz=-19;dz<=18;dz++){
            int x=p.getX()+dx,z=p.getZ()+dz;
            if(!QixiaScenery.inCourt(x,z))continue;
            int cur=surface(level,x,z,y);
            if(cur==Integer.MIN_VALUE)cur=y-12;
            levelColumn(level,x,z,y,cur);
            put(level,x,y,z,(dx<-18?Blocks.SMOOTH_STONE:Blocks.SNOW_BLOCK).defaultBlockState());
            for(int dy=1;dy<=18;dy++){
                var state=level.getBlockState(new BlockPos(x,y+dy,z));
                if(!state.isAir() && !state.hasBlockEntity() && (dx>=-18 || !state.getFluidState().isEmpty()
                        || QixiaTerrainBlend.isNatural(state)))put(level,x,y+dy,z,Blocks.AIR.defaultBlockState());
            }
        }
        UmbrellaYard.build(level);
    }

    /** 裙边排队（落位之后逐 tick 铺，不卡主线程）。自检的那四座插到队首，先报数据。 */
    public static void queueApron(ServerLevel level, QixiaSites.Site site) {
        Pending data=Pending.of(level);
        Job job=new Job(site);
        if (WATCHED.contains(site.path())) data.jobs.addFirst(job);
        else data.jobs.addLast(job);
        data.setDirty();
    }

    public static void tick(ServerLevel level) {
        if (level.players().isEmpty() && !"1".equals(System.getenv("GUOMAN_SCENERY_TEST"))) return;
        advance(level,COLUMNS_PER_TICK,SLICE_NANOS);
    }
    static void advance(ServerLevel level,int budget,long nanos) {
        Pending data=Pending.of(level);
        if(data.jobs.isEmpty())return;
        long until=System.nanoTime()+nanos;
        data.setDirty();
        while (budget>0 && !data.jobs.isEmpty() && System.nanoTime()<until) {
            Job job=data.jobs.peek();
            budget=job.step(level,budget,until);
            if (!job.done) break;
            data.jobs.poll();
            if (job.watched && "1".equals(System.getenv("GUOMAN_SCENERY_TEST")))
                QixiaV16Probe.checkSite(level,job.site.path());
        }
    }

    public static int pending(ServerLevel level) {
        return Pending.of(level).jobs.size();
    }

    static String currentSite(ServerLevel level){
        Job job=Pending.of(level).jobs.peek();
        return job==null?"":job.site.path();
    }

    static int currentColumn(ServerLevel level) {
        Job job=Pending.of(level).jobs.peek();
        return job==null?0:job.cursor;
    }

    // ---------------------------------------------------------------- 单列

    /**
     * 把 (x,z) 这一列整到 {@code target}：target 以上（含树冠）清成空气，以下垫实。
     *
     * @return {削掉的块数, 垫上的块数}
     */
    private static int[] levelColumn(ServerLevel level, int x, int z, int target, int cur) {
        int cut = 0;
        int fill = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // 1) target 以上的植被、树冠、浮块：清掉（含 target 上方 40 格）；人造物一律不碰
        int top=Math.min(Math.max(cur,target)+40,level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z)-1);
        for (int y = top; y > target; y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            if (!QixiaTerrainBlend.isNatural(state)) {
                continue;
            }
            put(level, x, y, z, Blocks.AIR.defaultBlockState());
            cut++;
        }
        // 2) 低于 target：垫石头，最上三层是土（表层随后铺群系地表）
        for (int y = target; y > cur; y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                continue;
            }
            put(level, x, y, z, target - y < 3 ? Blocks.DIRT.defaultBlockState()
                    : Blocks.STONE.defaultBlockState());
            fill++;
        }
        return new int[]{cut, fill};
    }

    /** 群系地表方块。 */
    public static BlockState surfaceBlock(String biomeId) {
        return switch (biomeId) {
            case "qixia_jade_snow" -> Blocks.SNOW_BLOCK.defaultBlockState();
            case "qixia_purple_crossing" -> Blocks.PODZOL.defaultBlockState();
            case "qixia_thunder_valley" -> Blocks.COARSE_DIRT.defaultBlockState();
            default -> Blocks.GRASS_BLOCK.defaultBlockState();
        };
    }

    /** 找这一列的"地表"：从 target 以上 72 格往下，第一块实心、非草木的方块。 */
    private static int surface(ServerLevel level, int x, int z, int target) {
        LevelChunk chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top=Math.min(target+SCAN_UP,chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15));
        for (int y = top; y >= target - SCAN_DOWN; y--) {
            pos.set(x, y, z);
            BlockState state = chunk.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || !state.canOcclude()) {
                continue;
            }
            return y;
        }
        return Integer.MIN_VALUE;
    }

    /** 天然高度：直接问噪声生成器，不依赖区块是否已生成（落位前就能算）。 */
    public static int naturalHeight(ServerLevel level, int x, int z) {
        RandomState randomState = level.getChunkSource().randomState();
        return level.getChunkSource().getGenerator()
                .getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
    }

    /** 这一列在目标高度上是不是已经有我们自己的方块（路面 / 平台 / 回程门 / 建筑残片）。 */
    private static boolean built(ServerLevel level, int x, int y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; dy++) {
            pos.set(x, y + dy, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            if (!QixiaTerrainBlend.isNatural(state)) {
                return true;
            }
        }
        return false;
    }

    /** 这一列在 target 上下 12 格内有没有路面方块（土路 / 白石道）；有就返回它的 y。 */
    private static int roadUnder(ServerLevel level, int x, int z, int target) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = Math.min(level.getMaxBuildHeight() - 2, target + 12); y >= target - 12; y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.DIRT_PATH) || state.is(Blocks.SMOOTH_STONE)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static void put(ServerLevel level, int x, int y, int z, BlockState state) {
        LevelChunk chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        var pos=new BlockPos(x,y,z);
        var previous=chunk.setBlockState(pos,state,false);
        if(previous==null||previous==state)return;
        chunk.setUnsaved(true);
        // An atlas arrival can precede the final apron. Include these direct writes in the
        // normal chunk delta so clients don't keep standing on a grass block we just removed.
        level.getChunkSource().blockChanged(pos);
    }

    // ---------------------------------------------------------------- 裙边任务

    /** 一片裙边：目标高度按行预计算（省掉每列 4 次噪声），逐 tick 铺。 */
    private static final class Job {
        private final QixiaSites.Site site;
        private final int x0;
        private final int z0;
        private final int w;
        private final int d;
        private int[] prev;
        private int[] curr;
        private int cursor;
        private final double[] raw;
        private int sample;
        private int raised;
        private int carved;
        private int skipped;
        private boolean done;
        private final boolean watched;

        Job(QixiaSites.Site site) {
            this.site = site;
            this.watched = WATCHED.contains(site.path());
            int margin = QixiaSites.PAD + 20;
            this.x0 = site.x0() - margin;
            this.z0 = site.z0() - margin;
            this.w = site.w() + margin * 2;
            this.d = site.d() + margin * 2;
            this.raw = new double[w];
            this.prev = new int[w];
            this.curr = new int[w];
            java.util.Arrays.fill(prev, Integer.MIN_VALUE);
            java.util.Arrays.fill(curr, Integer.MIN_VALUE);
        }

        int step(ServerLevel level, int budget,long until) {
            int total=w*d;
            while (cursor<total && budget>0 && System.nanoTime()<until) {
                int i=cursor%w, j=cursor/w;
                int x=x0+i, z=z0+j;
                if (i==0) {
                    // 保留原四列间隔的采样和插值。一次只计算一个样点，尚未完成则下个 tick 继续。
                    // 一整行准备好才交换，存档停在半行采样时可安全重算这一行。
                    while (sample<w) {
                        if (System.nanoTime()>=until) return budget;
                        raw[sample]=rawTarget(level,x0+sample,z);
                        sample=sample==w-1?w:Math.min(sample+4,w-1);
                    }
                    sample=0;
                    if (j>0) {
                        int[] swap=prev;
                        prev=curr;
                        curr=swap;
                    }
                    for (int k=0;k<w;k++) {
                        int a=k/4*4, b=Math.min(a+4,w-1);
                        double value=raw[k];
                        if (k!=a && k!=b) {
                            double t=(double)(k-a)/(b-a);
                            value=raw[a]*(1.0-t)+raw[b]*t;
                        }
                        curr[k]=Double.isNaN(value)?Integer.MIN_VALUE:(int)Math.round(value);
                    }
                }
                cursor++;
                budget--;
                int tg = curr[i];
                if (tg == Integer.MIN_VALUE) {
                    skipped++;
                    continue;
                }
                if(QixiaScenery.inCourt(x,z)){skipped++;continue;}
            // 台面自己那一圈已经在 raisePad 里铺过
                int padDx = Math.max(0, Math.max(site.x0() - QixiaSites.PAD - x,
                        x - (site.x0() + site.w() - 1 + QixiaSites.PAD)));
                int padDz = Math.max(0, Math.max(site.z0() - QixiaSites.PAD - z,
                        z - (site.z0() + site.d() - 1 + QixiaSites.PAD)));
                double dist = Math.sqrt((double) padDx * padDx + (double) padDz * padDz);
                if (dist <= 0.0D) {
                    skipped++;
                    continue;
                }
                // 天然是水面：整列不动，别把湖填成岛
                if(level.getChunkSource().getChunkNow(x>>4,z>>4)==null){skipped++;continue;}
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z)-1;
                if (!level.getBlockState(new BlockPos(x,surfaceY,z)).getFluidState().isEmpty()) {
                    skipped++;
                    continue;
                }
                // 这一列上已经有我们自己的东西（路面、落点平台、回程门、建筑包残片）：整列让开
                if (built(level, x, tg, z)) {
                    skipped++;
                    continue;
                }
                // 这一列里压着路（土路 / 白石道）：把地面改成跟路面齐平，别把路埋进坡里
                int roadY = roadUnder(level, x, z, tg);
                if (roadY != Integer.MIN_VALUE) {
                    tg = roadY;
                }
                int cur = surface(level, x, z, tg);
                if (cur == Integer.MIN_VALUE || cur==tg) {skipped++;continue;}
                int[] count = levelColumn(level, x, z, tg, cur);
                if (cur > tg) {
                    carved++;
                } else if (cur < tg) {
                    raised++;
                }
                int slope = Math.max(Math.abs(tg - (i > 0 ? curr[i - 1] : tg)),
                        Math.abs(tg - (prev[i] == Integer.MIN_VALUE ? tg : prev[i])));
                put(level, x, tg, z, slope >= 2 ? Blocks.STONE.defaultBlockState()
                        : surfaceBlock(site.biomeId()));
                if (count[0] == 0 && count[1] == 0) {
                    skipped++;
                }
            }
            if (cursor >= total) {
                done = true;
                GuomanMod.LOGGER.info("[七侠] 场地裙边 {}：垫高 {} 列 / 削坡 {} 列 / 跳过 {} 列（水面与界外）",
                        site.title(), raised, carved, skipped);
            }
            return budget;
        }

        /** 一列的目标高度；出裙边返回 MIN_VALUE。 */
        private int targetAt(ServerLevel level, int x, int z) {
            double t = rawTarget(level, x, z);
            return Double.isNaN(t) ? Integer.MIN_VALUE : (int) Math.round(t);
        }

        /** 未取整的目标高度，NaN = 出裙边。 */
        private double rawTarget(ServerLevel level, int x, int z) {
            if(x>=site.x0() && x<site.x0()+site.w() && z>=site.z0() && z<site.z0()+site.d())return site.padY();
            // 原版噪声已处理远缘。附加修坡不得为取样拉入视距外的区块。
            if(level.getChunkSource().getChunkNow(x>>4,z>>4)==null)return Double.NaN;
            int nat = surface(level,x,z,site.padY());
            if(nat==Integer.MIN_VALUE || Math.abs(nat-site.padY())>14)return Double.NaN;
            return QixiaSites.targetHeight(site, x, z, nat);
        }
    }
}
