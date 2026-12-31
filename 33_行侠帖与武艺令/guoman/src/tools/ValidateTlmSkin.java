import com.github.tartaricacid.simplebedrockmodel.client.bedrock.pojo.*;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.BedrockModel;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.github.tartaricacid.touhoulittlemaid.client.resource.pojo.*;
import net.minecraft.resources.ResourceLocation;
import java.util.zip.*;
import java.io.*;
/** Offline check against TLM and the generated NeoForge runtime classpath. */
public class ValidateTlmSkin {
  public static void main(String[] a) throws Exception {
    var gson=new GsonBuilder().registerTypeAdapter(ResourceLocation.class,new ResourceLocation.Serializer()).registerTypeAdapter(CubesItem.class,new CubesItem.Deserializer()).create();
    try(var zip=new ZipFile("src/main/resources/assets/guoman/guoman_qixia_native.zip")){
      var info=zip.getEntry("assets/guoman_qixia/maid_model.json");
      CustomModelPack<MaidModelInfo> pack=gson.fromJson(new InputStreamReader(zip.getInputStream(info)),
        new TypeToken<CustomModelPack<MaidModelInfo>>(){}.getType());
      pack.decorate("guoman_qixia");
      if(pack.getModelList().size()!=4)throw new AssertionError("missing models");
      for(var data:pack.getModelList()){
        System.out.println("registered: "+data.getModelId());
        for(var res:java.util.List.of(data.getTexture(),data.getModel())){
          if(zip.getEntry("assets/"+res.getNamespace()+"/"+res.getPath())==null)throw new AssertionError(res);
        }
      }
      for(var entry:zip.stream().filter(e->e.getName().contains("/models/entity/")&&e.getName().endsWith(".json")).toList()){
        var model=gson.fromJson(new InputStreamReader(zip.getInputStream(entry)),BedrockModelPOJO.class);
        if(!BedrockVersion.isNewVersion(model)||model.getGeometryModelNew()==null)throw new AssertionError(entry);
        System.out.println("parsed: "+entry);
        var instance=new BedrockModel<>(model,BedrockVersion.NEW);
        if(!instance.hasHead()||!instance.hasLeftArm()||!instance.hasRightArm())throw new AssertionError(entry);
        System.out.println("baked: "+entry);
      }
    }
  }
}

