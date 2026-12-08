package com.example.orbitalcannon.client;
import com.example.orbitalcannon.EdenAppleItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import net.minecraft.resources.Identifier;
import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.constant.DataTickets;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
/** GeckoLib owns model animation and normal item submission. Existing GPU
 * world ability visuals remain independent. */
final class EdenAppleRenderer extends GeoItemRenderer<EdenAppleItem>{
    EdenAppleRenderer(){super(new DefaultedItemGeoModel<EdenAppleItem>(Identifier.fromNamespaceAndPath("orbitalcannon","eden_apple")));}
    // Tint the luminous palette by the actual synchronized stack mode.
    @Override public int getRenderColor(EdenAppleItem item,RenderData data,float partialTick){
        return data==null?0xFFFFFFFF:EdenVisualStyle.color(EdenAppleItem.mode(data.itemStack()));
    }
    // Emissive appearance without altering the player's lighting or armour.
    @Override public void submit(GeoRenderState state,PoseStack pose,SubmitNodeCollector collector,int outlineColor){
        state.addGeckolibData(DataTickets.PACKED_LIGHT,0x00F000F0);
        super.submit(state,pose,collector,outlineColor);
    }
    static void register(){
        EdenAppleItem.setRenderProvider(new GeoRenderProvider(){
            private EdenAppleRenderer renderer;
            @Override public GeoItemRenderer<?> getGeoItemRenderer(){
                if(renderer==null)renderer=new EdenAppleRenderer();
                return renderer;
            }
        });
    }
}
