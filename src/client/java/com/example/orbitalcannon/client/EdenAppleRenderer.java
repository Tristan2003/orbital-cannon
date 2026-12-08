package com.example.orbitalcannon.client;
import com.example.orbitalcannon.EdenAppleItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import net.minecraft.resources.Identifier;
import com.geckolib.model.DefaultedItemGeoModel;
/** GeckoLib owns model animation and normal item submission. Existing GPU
 * world ability visuals remain independent. */
final class EdenAppleRenderer extends GeoItemRenderer<EdenAppleItem>{
    EdenAppleRenderer(){super(new DefaultedItemGeoModel<EdenAppleItem>(Identifier.fromNamespaceAndPath("orbitalcannon","eden_apple")));}
    static void register(){
        EdenAppleItem.setRenderProvider(()->new GeoRenderProvider(){
            private EdenAppleRenderer renderer;
            @Override public GeoItemRenderer<?> getGeoItemRenderer(){
                if(renderer==null)renderer=new EdenAppleRenderer();
                return renderer;
            }
        });
    }
}
