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
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.animation.state.BoneSnapshot;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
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
    @Override public void adjustRenderPose(RenderPassInfo<GeoRenderState> pass){
        // Imported vertices already use the working native item coordinate system.
        if(pass.getGeckolibData(EdenPolygonSpecialRenderer.POLYGON)==null)super.adjustRenderPose(pass);
    }
    private static BoneSnapshot snapshot(RenderPassInfo<GeoRenderState> pass,String name){
        var bone=pass.model().getBone(name).orElse(null);
        return bone==null?null:bone.frameSnapshot;
    }
    @Override public void submitRenderTasks(RenderPassInfo<GeoRenderState> pass,OrderedSubmitNodeCollector tasks,RenderType renderType){
        var polygon=pass.getGeckolibData(EdenPolygonSpecialRenderer.POLYGON);
        if(polygon==null||pass.model().getBone("float").isEmpty()){
            super.submitRenderTasks(pass,tasks,renderType);return;
        }
        int overlay=pass.packedOverlay(),tint=pass.renderColor();
        var state=pass.getOrDefaultGeckolibData(EdenPolygonSpecialRenderer.APOTHEOSIS,new EdenApotheosisPose.State(0,false,false));
        var context=pass.getOrDefaultGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE,net.minecraft.world.item.ItemDisplayContext.NONE);
        for(int i=0;i<polygon.mesh.parts.size();i++){
            var part=polygon.mesh.parts.get(i);var rig=polygon.rigs.get(i);
            var texture=Identifier.fromNamespaceAndPath("orbitalcannon",part.texture());
            var type=RenderTypes.entityCutout(texture);
            tasks.submitCustomGeometry(pass.poseStack(),type,(p,out)->pass.renderPosed(()->{
                // GeckoLib resolves idle/switch/attack/charge on the same instance
                // cache as the baked cuboid model. Consume snapshots only inside renderPosed.
                var pose=new PoseStack();pose.last().set(p);
                var root=snapshot(pass,"float");
                if(rig.role()==0&&root!=null)EdenAnimatedLens.capture(context,root.getTranslateY()/16f,root.getScaleY());
                if(root!=null)root.translate(pose);
                pose.translate(.5f,.94f,.5f);
                if(root!=null){root.rotate(pose);root.scale(pose);}
                var driver=snapshot(pass,EdenPolygonMesh.DRIVERS[rig.role()]);
                var style=EdenApotheosisPose.sample(state,rig.style(),root==null?1:root.getScaleY(),tint);
                if(driver!=null&&rig.role()!=0)
                    pose.mulPose(new Matrix4f().rotation(driver.getRotY()*rig.turns()+style.twist(),rig.x(),rig.y(),rig.z()));
                if(style.scale()!=1)pose.scale(style.scale(),style.scale(),style.scale());
                pose.translate(-.5f,-.94f,-.5f);
                int color=rig.role()==0?0xFFFFFFFF:style.color();
                var vs=part.vertices();
                for(int v=0;v<vs.size();v+=3){
                    vertex(pose.last(),out,vs.get(v),color,overlay);
                    vertex(pose.last(),out,vs.get(v+1),color,overlay);
                    vertex(pose.last(),out,vs.get(v+2),color,overlay);
                    vertex(pose.last(),out,vs.get(v+2),color,overlay);
                }
            }));
        }
        var plasma=EdenPlasmaRenderer.type();
        if(plasma!=null&&RelicPreferences.edenPlasma()&&context!=net.minecraft.world.item.ItemDisplayContext.GUI){
            double phase=Math.floorMod(System.nanoTime(),4_000_000_000L)/4_000_000_000.0*Math.PI*2;
            tasks.submitCustomGeometry(pass.poseStack(),plasma,(p,out)->pass.renderPosed(()->{
                var pose=new PoseStack();pose.last().set(p);
                var root=snapshot(pass,"float");
                if(root!=null)root.translate(pose);
                pose.translate(.5f,.94f,.5f);
                if(root!=null){root.rotate(pose);root.scale(pose);}
                pose.translate(-.5f,-.94f,-.5f);
                EdenPlasmaRenderer.emit(pose.last(),out,tint,phase);
            }));
        }
    }
    private static void vertex(PoseStack.Pose p,VertexConsumer out,WeaponTriangleMesh.Vertex v,int color,int overlay){
        out.addVertex(p,v.x(),v.y(),v.z()).setColor(color).setUv(v.u(),v.v()).setOverlay(overlay).setLight(0xF000F0).setNormal(p,v.nx(),v.ny(),v.nz());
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
