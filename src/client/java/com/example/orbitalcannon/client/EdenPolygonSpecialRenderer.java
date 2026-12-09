package com.example.orbitalcannon.client;
import com.example.orbitalcannon.EdenAppleItem;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.util.function.Consumer;
import org.slf4j.LoggerFactory;
/** GeckoLib's own item extraction is retained, including owner and display context.
 * Mesh is attached to the immutable per-pass render data at model bake/extraction. */
final class EdenPolygonSpecialRenderer extends GeckolibItemSpecialRenderer<EdenAppleItem> {
    static final DataTicket<EdenPolygonMesh> POLYGON=DataTicket.create("event_horizon_eden_polygon",EdenPolygonMesh.class);
    static final DataTicket<EdenApotheosisPose.State> APOTHEOSIS=DataTicket.create("event_horizon_eden_apotheosis",EdenApotheosisPose.State.class);
    private final EdenPolygonMesh polygon;
    EdenPolygonSpecialRenderer(EdenPolygonMesh polygon){this.polygon=polygon;}
    static void register(){SpecialModelRenderers.ID_MAPPER.put(Identifier.fromNamespaceAndPath("orbitalcannon","eden_polygon"),Unbaked.CODEC);}
    @Override public RenderData<EdenAppleItem> extractArgument(ItemStack stack,ItemStackRenderState state,ItemDisplayContext context,ClientLevel level,ItemOwner owner){
        if(!EdenAppleItem.isApple(stack))return null;
        var data=super.extractArgument(stack,state,context,level,owner);
        if(data!=null&&polygon!=null){
            data.renderState().addGeckolibData(POLYGON,polygon);
            boolean charging=false,guarding=false;
            if(owner instanceof net.minecraft.world.entity.player.Player player){
                charging=player.isUsingItem()&&EdenAppleItem.isApple(player.getUseItem());
                guarding=player.isShiftKeyDown();
            }
            data.renderState().addGeckolibData(APOTHEOSIS,new EdenApotheosisPose.State(EdenAppleItem.mode(stack).ordinal(),charging,guarding));
        }
        return data;
    }
    @Override public void getExtents(Consumer<Vector3fc> out){
        // Conservative bounds for rotation, hover and triggered expansion.
        for(int i=0;i<8;i++)out.accept(new Vector3f((i&1)==0?-.38f:1.38f,(i&2)==0?-.02f:1.90f,(i&4)==0?-.38f:1.38f));
    }
    record Unbaked(Identifier mesh,Identifier rig) implements SpecialModelRenderer.Unbaked<RenderData<EdenAppleItem>>{
        static final MapCodec<Unbaked> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Identifier.CODEC.fieldOf("mesh").forGetter(Unbaked::mesh),Identifier.CODEC.fieldOf("rig").forGetter(Unbaked::rig)).apply(i,Unbaked::new));
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public EdenPolygonSpecialRenderer bake(SpecialModelRenderer.BakingContext context){
            var rm=Minecraft.getInstance().getResourceManager();
            try(var geo=rm.open(mesh);var drivers=rm.open(rig)){
                var polygon=EdenPolygonMesh.load(geo,drivers);
                LoggerFactory.getLogger("EventHorizon/Eden").info("Animated Eden polygon baked: {} independent parts",polygon.rigs.size());
                return new EdenPolygonSpecialRenderer(polygon);
            }catch(Exception ex){
                LoggerFactory.getLogger("EventHorizon/Eden").error("Invalid polygon assets; restoring GeckoLib cuboid renderer",ex);
                return new EdenPolygonSpecialRenderer(null);
            }
        }
    }
}
