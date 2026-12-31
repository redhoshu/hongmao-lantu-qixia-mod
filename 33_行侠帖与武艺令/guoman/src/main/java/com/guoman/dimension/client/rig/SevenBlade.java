package com.guoman.dimension.client.rig;

import com.google.gson.Gson;
import com.guoman.dimension.volumes.qixia.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.*;
import org.joml.Matrix4f;
import java.io.*;
import java.util.*;

/** The seven meshes share their hilt origins across every view, including held and dropped items. */
@EventBusSubscriber(modid="guoman", value=Dist.CLIENT)
public final class SevenBlade {
    private SevenBlade(){}
    // Mesh keys only. Equipped sword schools and powers are decided by QixiaWeaponGrades.
    public static final int ELDER=7;
    public static int ink(int slot) {
        return switch (slot) {
            case 0 -> 0xff5029; case 1 -> 0x55dfff; case 2 -> 0xd77bff; case 3 -> 0x619aff;
            case 4 -> 0xffb536; case 5 -> 0x36ffad; case 6 -> 0x8beddf; case ELDER -> 0xffbf68;
            default -> 0xf1ebde;
        };
    }
    private static final ResourceLocation PLAIN=ResourceLocation.fromNamespaceAndPath("guoman","textures/item/bai_mao_sword.png");
    private static final float[] HILT={4.07f,4.03f,3.72f,4.94f,6.27f,4.68f,3.98f,0};
    private static final float[] TIP=new float[HILT.length],TAIL=new float[HILT.length];
    private static float[][] swords;
    private static final ResourceLocation SWORD=ResourceLocation.fromNamespaceAndPath("guoman","textures/item/seven_swords.png");
    private static final Map<QixiaWeaponGrades.Grade,ResourceLocation> METAL=new EnumMap<>(QixiaWeaponGrades.Grade.class);
    static {
        for(var grade:QixiaWeaponGrades.Grade.values()) if(!grade.id().equals("true"))
            METAL.put(grade,ResourceLocation.fromNamespaceAndPath("guoman","textures/item/seven_swords_"+grade.id()+".png"));
    }
    public static int slot(ItemStack stack){
        if(stack==null||stack.isEmpty()||!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("guoman"))return -1;
        if(stack.is(QixiaItems.ELDER_SWORD.get()))return ELDER;
        return switch(QixiaWeaponGrades.swordIdentity(stack)){
            case HONGMAO -> 0; case LANTU -> 1; case SHALI -> 2; case DOUDOU -> 3;
            case DABEN -> 4; case TIAOTIAO -> 5; case DADA -> 6; case null -> -1;
        };
    }
    public static float tail(int slot){tip(slot);return TAIL[slot];}
    public static float tip(int slot){
        if(swords==null)swords=loadSwords();
        return TIP[slot];
    }
    private static <T> T read(String name,Class<T> type){
        try(var reader=Minecraft.getInstance().getResourceManager().openAsReader(ResourceLocation.fromNamespaceAndPath("guoman","triggered/"+name))){
            return new Gson().fromJson(reader,type);
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    private record Face(String[] vertices,Map<String,float[]> uv) {}
    private record Mesh(String uuid,Map<String,float[]> vertices,Map<String,Face> faces) {}
    private record Group(String[] children) {}
    private record Project(Mesh[] elements,Group[] outliner) {}
    @SubscribeEvent public static void weapons(RegisterClientExtensionsEvent event) {
        var ext=new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                var mc=Minecraft.getInstance();
                if(renderer==null) renderer=new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(),mc.getEntityModels()) {
                    @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource out,int light,int overlay) {
                        int index=slot(stack); if(index<0)return;
                        boolean held=context.firstPerson() || context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                        Matrix4f transform=new Matrix4f(pose.last().pose()).translate(.5f,.5f,.5f);
                        if(!held)transform.translate(0,-.35f,0);
                        transform.scale(held?.031f:.026f);
                        sword(out,transform,index,light,stack);
                    }
                };
                return renderer;
            }
        };
        event.registerItem(ext,QixiaItems.ELDER_SWORD.get());
        for(var identity:QixiaIdentity.values()){
            event.registerItem(ext,QixiaItems.sword(identity).get());
            for(var grade:QixiaWeaponGrades.Grade.values())
                event.registerItem(ext,QixiaWeaponGrades.swordOf(identity,grade).get());
        }
    }
    private static void emit(VertexConsumer buf,Matrix4f m,float x,float y,float z,float u,float v,int shade,int light) {
        buf.addVertex(m,x,y,z).setColor(shade,shade,shade,255).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0,1,0);
    }
    private static float[][] loadSwords() {
        float[][] result=new float[HILT.length][];
        loadProject(result,0,ELDER,"seven_swords.bbmodel");
        loadProject(result,ELDER,1,"bai_mao_sword.bbmodel");
        return result;
    }
    private static void loadProject(float[][] result,int base,int count,String file){
        Project doc=read(file,Project.class);
        Map<String,Mesh> meshes=new HashMap<>();
        for(Mesh m:doc.elements)meshes.put(m.uuid,m);
        for(int i=base;i<base+count;i++) {
            List<Float> raw=new ArrayList<>();
            for(String id:doc.outliner[i-base].children) {
                Mesh mesh=meshes.get(id);
                for(Face f:mesh.faces.values()) for(int j=0;j<4;j++) {
                    String key=f.vertices[Math.min(j,f.vertices.length-1)];
                    float[] p=mesh.vertices.get(key),uv=f.uv.get(key);
                    TAIL[i]=Math.max(TAIL[i],HILT[i]-p[1]);
                    TIP[i]=Math.max(TIP[i],p[1]-HILT[i]);
                    raw.add(p[0]);raw.add(p[1]-HILT[i]);raw.add(p[2]);raw.add(uv[0]/128);raw.add(uv[1]/128);
                }
            }
            result[i]=new float[raw.size()];
            for(int j=0;j<raw.size();j++)result[i][j]=raw.get(j);
        }
    }
    public static void sword(MultiBufferSource out,Matrix4f matrix,int index,int light) {
        sword(out,matrix,index,light,ItemStack.EMPTY);
    }
    public static void sword(MultiBufferSource out,Matrix4f matrix,int index,int light,ItemStack stack) {
        if(swords==null)swords=loadSwords();
        float[] mesh=swords[index];
        var material=index==ELDER?PLAIN:METAL.getOrDefault(QixiaWeaponGrades.gradeOf(stack),SWORD);
        VertexConsumer buf=out.getBuffer(RenderType.entityCutoutNoCull(material));
        for(int j=0;j<mesh.length;j+=5) emit(buf,matrix,mesh[j],mesh[j+1],mesh[j+2],mesh[j+3],mesh[j+4],255,light);
    }
}
