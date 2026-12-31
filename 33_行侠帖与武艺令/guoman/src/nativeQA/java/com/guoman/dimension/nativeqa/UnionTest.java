package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.prologue.*;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.core.BlockPos;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook;
import com.guoman.dimension.volumes.qixia.bestiary.FieldIndex;
import com.guoman.dimension.volumes.qixia.QixiaConsole.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class UnionTest {
    @GameTest(template="native_arena",batch="union",timeoutTicks=32)
    public static void memory_sites(GameTestHelper h){
        Map<String,Integer> slots=Map.of("yuchan_palace",2,"jinbianxi_kezhan",2,"liuqi_ge",3,"benlei_fort",4,
            "bamboo_shrine",5,"longquan_pubu",5,"shili_gallery",6,"seven_sword_valley",7);
        int found=0;
        for(var ref:QixiaScenery.refs()){
            String id=ref.path().replaceFirst("^qixia_","");
            if(!slots.containsKey(id))continue;
            found++;
            h.assertTrue(QixiaUnionMemory.at(ref.center())==slots.get(id),"site "+id+" "+ref.center());
            h.assertTrue(QixiaUnionMemory.at(ref.center().above(67))==0,"out of range "+id);
        }
        h.assertTrue(found==8&&QixiaUnionMemory.at(new BlockPos(27500,0,27500))==0,"memory catalogue");
        var p=FakePlayerFactory.getMinecraft(h.getLevel());
        var data=p.getPersistentData();var original=data.get(QixiaPlayerData.TOKENS);
        data.remove(QixiaPlayerData.TOKENS);
        try{
            var order=List.of(QixiaIdentity.HONGMAO,QixiaIdentity.LANTU,QixiaIdentity.SHALI,QixiaIdentity.DOUDOU,
                              QixiaIdentity.DABEN,QixiaIdentity.TIAOTIAO,QixiaIdentity.DADA);
            int i=0;
            for(var who:order){
                h.assertTrue(QixiaUnionMemory.missing(p,7)==who,"seat order "+who);
                var key=who.tokenItemId(QixiaItems.KIND_XINYIN);
                h.assertTrue(QixiaItems.token(key).get() instanceof QixiaItems.QixiaTokenItem token&&token.owner()==who,"bad token");
                QixiaPlayerData.grantToken(p,key);
                if(++i>=2)h.assertTrue(QixiaUnionMemory.missing(p,i)==null,"cannot view "+i);
            }
        }finally{
            data.remove(QixiaPlayerData.TOKENS);
            if(original!=null)data.put(QixiaPlayerData.TOKENS,original);
        }
        System.out.println("[UnionQA] SERVER 8 recollection sites, 6 chapters and seal order passed");
        h.succeed();
    }
    @GameTest(template="native_arena",batch="union",timeoutTicks=72)
    public static void anthology(GameTestHelper h){
        try(var data=new DataInputStream(new BufferedInputStream(Objects.requireNonNull(UnionTest.class.getResourceAsStream("/guoman/union/scroll.bin"))));
            var grade=new DataInputStream(new BufferedInputStream(Objects.requireNonNull(UnionTest.class.getResourceAsStream("/guoman/union/scroll_grade.bin"))));
            var labels=new BufferedReader(new InputStreamReader(Objects.requireNonNull(UnionTest.class.getResourceAsStream("/guoman/union/scroll.csv")),StandardCharsets.UTF_8))){
            int n=7250;
            h.assertTrue(data.readInt()==0x51585331&&data.readInt()==n&&data.readInt()==30&&data.readInt()==206,"anthology header");
            var cuts=new TreeMap<Integer,String>();
            labels.lines().forEach(row->{int k=row.indexOf(',');cuts.put(Integer.valueOf(row.substring(0,k)),row.substring(k+1));});
            h.assertTrue(cuts.size()==206&&cuts.keySet().containsAll(List.of(0,95,1318,2504,4290,5726,6249)),"missing cues");
            h.assertTrue(grade.readInt()==n,"missing lighting");
            int match=-1,poses=0;
            for(int f=0;f<n;f++){
                int i=data.readShort(),key=data.readShort(),head=data.readShort(),mapped=data.readShort();
                if(i!=f||head!=cuts.floorKey(i)||key<head||key>f||mapped<match||mapped>1409||(f<6249)!=(mapped==-1))
                    throw new AssertionError("inconsistent clock "+f);
                match=mapped;
                if(key==f)poses++;
                for(int k=0;k<51;k++)if(!Float.isFinite(data.readFloat()))throw new AssertionError("colour "+f);
                float prev=0;
                for(int k=0;k<8;k++){
                    float v=grade.readFloat();
                    if(!Float.isFinite(v)||Math.abs(v)>2||k<4&&v<=prev)throw new AssertionError("light "+f);
                    prev=v;
                }
            }
            h.assertTrue(poses==5422&&data.read()==-1&&grade.read()==-1,"pose/size "+poses);
            for(String path:List.of("sounds/union/scroll.ogg","sounds/union/scroll_alt.ogg","textures/gui/desk/anthology.png","shaders/core/union_scroll.fsh"))
                h.assertTrue(UnionTest.class.getResource("/assets/guoman/"+path)!=null,"missing "+path);
            System.out.println("[UnionQA] SERVER anthology length="+n+" poses="+poses+" cues="+cuts.size());
        }catch(IOException ex){throw new AssertionError(ex);}
        h.succeed();
    }

    @GameTest(template="native_arena",batch="union",timeoutTicks=32)
    public static void end_route(GameTestHelper h){
        var level=h.getLevel();
        h.assertTrue(EndVisitor.CUT==2584&&EndVisitor.IMPACT<EndVisitor.LANDED&&EndVisitor.SWALLOW<EndVisitor.HEALED,"cutscene beats");
        var actor=EndVisitor.TYPE.get().create(level);
        h.assertTrue(actor!=null&&actor.stage()==EndVisitor.DUE&&!actor.isPickable(),"invalid preview entity defaults");
        var center=actor.position();
        h.assertTrue(actor.inside(center,1.8,.30)&&!actor.inside(center.add(1.38,0,0),1.8,.30)
                &&!actor.inside(center.add(0,0,1),1.8,.30),"rift ellipse/reach");
        var input=CraftingInput.of(3,2,List.of(new ItemStack(Items.GOLD_INGOT),new ItemStack(Items.GLASS),
                new ItemStack(Items.AMETHYST_SHARD),new ItemStack(Items.ENDER_PEARL),new ItemStack(Items.AMETHYST_SHARD),new ItemStack(Items.GOLD_INGOT)));
        var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
        var made=recipe.value().assemble(input,level.registryAccess());
        h.assertTrue(made.is(QixiaItems.MIRROR_BLANK.get())&&made.getCount()==1,"mirror bypassed the End quest");
        var old=Set.of("qixia_seven_hall","qixia_duel_stage","qixia_blood_altar","qixia_lava_rift","qixia_qilin_terrace","hub");
        h.assertTrue(QixiaScenery.refs().stream().noneMatch(s->old.contains(s.path()))&&Collections.disjoint(old,QixiaRoads.topologyNodes()),"dangling retired portal");
        h.assertTrue(QixiaScenery.refs().stream().anyMatch(s->s.path().equals("qixia_seven_sword_valley")),"lost sword valley");
        System.out.println("[UnionQA] SERVER ritual cut="+EndVisitor.CUT+" recipe="+made+" sites="+QixiaScenery.refs().size());
        h.succeed();
    }
    @GameTest(template="native_arena",batch="union",timeoutTicks=32)
    public static void bamboo_cottage(GameTestHelper h){
        var set=new HashSet<BlockPos>();
        var home=BambooHome.plan(BlockPos.ZERO);
        int last=-1;
        for(var part:home){
            var a=part.p();
            h.assertTrue(set.add(a)&&Math.abs(a.getX())<=4&&a.getZ()<=0&&a.getZ()>=-8&&a.getY()>=last&&a.getY()<=8,
                    "duplicate, out of bounds or unordered piece "+a);
            last=a.getY();
        }
        for(int i=2;i<4;i++)for(int y=1;y<=2;y++){
            BlockPos a=new BlockPos(1,y,-i);
            h.assertTrue(!set.contains(a),"resident blocked");
        }
        for(int z=0;z>=-2;z--)for(int y=1;y<=2;y++)h.assertTrue(!set.contains(new BlockPos(0,y,z)),"steps blocked");
        h.assertTrue(home.size()==241&&set.contains(new BlockPos(1,0,-3)),"missing floor");
        System.out.println("[UnionQA] SERVER cottage="+home.size()+" center route and indoor standing pose open");
        h.succeed();
    }
    @GameTest(template="native_arena",batch="union",timeoutTicks=32)
    public static void console_permissions(GameTestHelper h){
        var p=FakePlayerFactory.getMinecraft(h.getLevel());
        var previous=p.getMainHandItem();
        var mode=p.gameMode.getGameModeForPlayer();
        try{
            p.setGameMode(GameType.SURVIVAL);
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.CONSOLE.get()));
            for(var op:Action.values()){
                h.assertTrue(!QixiaConsole.handle(p,new Request(op,op==Action.REHEARSE?7:0)),"Survival accepted "+op);
            }
            h.assertTrue(!QixiaUltimatePerformance.start(p,7,"",true),"survival demo");
            p.setGameMode(GameType.CREATIVE);
            h.assertTrue(QixiaConsole.holds(p),"creative did not see token");
            for(var op:Action.values())for(int i:new int[]{-1,Integer.MIN_VALUE,Integer.MAX_VALUE})
                h.assertTrue(!QixiaConsole.handle(p,new Request(op,i)),"invalid argument "+op);
            p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            h.assertTrue(!QixiaConsole.handle(p,new Request(Action.PROP,0)),"no item");
            h.assertTrue(!QixiaConsole.handle(p,new Request(Action.RESET,0)),"no item reset");
        }finally{
            p.setItemSlot(EquipmentSlot.MAINHAND,previous);
            p.setGameMode(mode);
        }
        h.succeed();
    }
    @GameTest(template="native_arena",batch="union",timeoutTicks=32)
    public static void console_catalog(GameTestHelper h){
        var unique=new HashSet<Item>();
        for(var who:QixiaIdentity.values()){
            for(var g:QixiaWeaponGrades.Grade.values()){
                var sword=QixiaConsole.blade(who,g.ordinal());
                h.assertTrue(QixiaWeaponGrades.swordIdentity(new ItemStack(sword))==who,"wrong school "+sword);
                h.assertTrue(QixiaWeaponGrades.gradeOf(new ItemStack(sword))==g,"wrong material "+sword);
                h.assertTrue(unique.add(sword),"duplicate sword "+sword);
            }
            var original=QixiaConsole.blade(who,QixiaConsole.ORIGINAL);
            h.assertTrue(original==QixiaItems.sword(who).get()&&unique.add(original),"missing original "+who);
            h.assertTrue(unique.add(QixiaItems.raiment(who).get()),"duplicate outfit");
        }
        for(var prop:Prop.values())h.assertTrue(unique.add(prop.item()),"duplicate prop "+prop);
        h.assertTrue(unique.size()==75,"item picker "+unique.size());
        for(var item:unique)h.assertTrue(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("guoman"),"not in guoman "+item);
        h.assertTrue(FieldIndex.byItem(QixiaItems.CONSOLE.get())==null,"debug tool in collection");
        h.assertTrue(QixiaUltimatePerformance.locations().size()==7,"location gate");
        h.succeed();
    }
    private static List<String> lines(String path){
        try(var stream=Objects.requireNonNull(UnionTest.class.getResourceAsStream("/guoman/"+path));
            var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
            return reader.lines().filter(l->!l.isBlank()&&!l.startsWith("#")).toList();
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    @GameTest(template="native_arena",batch="union",timeoutTicks=32)
    public static void cast_coverage(GameTestHelper h){
        var styles=new HashMap<String,String>();
        for(String line:lines("player_arts.tsv")){
            var v=line.split("\t");h.assertTrue(v.length==6&&styles.put(v[0],v[4])==null,"duplicate style "+v[0]);
            if(!v[4].equals("UNION")&&!v[4].equals("PASSIVE"))
                h.assertTrue(!v[2].equals("-")&&!v[3].equals("-"),"empty pair "+v[0]);
        }
        for(var a:QixiaArtBook.all()){
            h.assertTrue(styles.containsKey(a.id()),"no effect mapping "+a.id());
            h.assertTrue(a.passive()=="PASSIVE".equals(styles.get(a.id())),"passive mismatch "+a.id());
        }
        for(var tech:QixiaTechnique.Tech.values())
            h.assertTrue(styles.keySet().stream().anyMatch(id->id.endsWith("."+tech.id())),"no classic mapping "+tech.id());
        h.assertTrue(styles.size()==QixiaArtBook.all().size()+QixiaTechnique.Tech.values().length,"unmatched skills");
        var id=QixiaUltimatePerformance.ART;
        h.assertTrue("UNION".equals(styles.get(id))&&QixiaArtBook.get(id).cd()==36000,"wrong ultimate path");
        var frames=lines("union/rhythm.csv");
        h.assertTrue(frames.size()==1410,"missing frames");
        var grades=lines("union/grade.csv");
        h.assertTrue(grades.size()==frames.size(),"missing exposure corrections");
        int prev=-1;
        for(int i=0;i<frames.size();i++){
            String[] row=frames.get(i).split(",");
            int which=Integer.parseInt(row[1]);
            h.assertTrue(Integer.parseInt(row[0])==i&&which>=prev&&which<=i,"bad frame "+i);
            for(var s:row)h.assertTrue(Double.isFinite(Double.parseDouble(s)),"non-finite trace "+i);
            var g=grades.get(i).split(",");
            h.assertTrue(g.length==9&&Integer.parseInt(g[0])==i,"bad exposure timecode "+i);
            double stop=0;
            for(int j=1;j<g.length;j++){
                double x=Double.parseDouble(g[j]);
                h.assertTrue(Double.isFinite(x)&&Math.abs(x)<2&&(j>4||x>stop),"invalid colour curve "+i);
                stop=x;
            }
            prev=which;
        }
        System.out.println("[UnionQA] SERVER styles="+styles.size()+" frames="+frames.size());
        h.succeed();
    }
}
