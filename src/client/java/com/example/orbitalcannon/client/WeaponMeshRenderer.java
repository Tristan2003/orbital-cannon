package com.example.orbitalcannon.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.slf4j.LoggerFactory;
import java.util.function.Consumer;
/** Opt-in item renderer. Uses the engine's quad pipeline with a repeated final
 * vertex per triangle; geometry stays triangular rather than cuboid-approximated. */
final class WeaponMeshRenderer implements NoDataSpecialModelRenderer {
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("EventHorizon/WeaponMesh");
    private final WeaponTriangleMesh mesh;
    WeaponMeshRenderer(WeaponTriangleMesh mesh){this.mesh=mesh;}
    static void register(){
        SpecialModelRenderers.ID_MAPPER.put(Identifier.fromNamespaceAndPath("orbitalcannon","weapon_mesh"),Unbaked.CODEC);
    }
    @Override public void getExtents(Consumer<Vector3fc> out){
        float[] b=mesh.bounds;
        for(int i=0;i<8;i++)out.accept(new Vector3f(b[(i&1)==0?0:3],b[(i&2)==0?1:4],b[(i&4)==0?2:5]));
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,int overlay,boolean foil,int outline){
        for(var part:mesh.parts){
            Identifier texture=Identifier.fromNamespaceAndPath("orbitalcannon",part.texture());
            int illumination=part.emissive()?0xF000F0:light;
            var type=foil?RenderTypes.entitySolidGlint(texture):RenderTypes.entityCutout(texture);
            collector.submitCustomGeometry(pose,type,(p,buffer)->{
                var vs=part.vertices();
                for(int i=0;i<vs.size();i+=3){
                    vertex(p,buffer,vs.get(i),illumination,overlay);
                    vertex(p,buffer,vs.get(i+1),illumination,overlay);
                    vertex(p,buffer,vs.get(i+2),illumination,overlay);
                    vertex(p,buffer,vs.get(i+2),illumination,overlay);
                }
            });
        }
    }
    private static void vertex(PoseStack.Pose pose,VertexConsumer out,WeaponTriangleMesh.Vertex v,int light,int overlay){
        out.addVertex(pose,v.x(),v.y(),v.z()).setColor(-1).setUv(v.u(),v.v())
            .setOverlay(overlay).setLight(light).setNormal(pose,v.nx(),v.ny(),v.nz());
    }
    record Unbaked(Identifier mesh) implements NoDataSpecialModelRenderer.Unbaked {
        static final MapCodec<Unbaked> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Identifier.CODEC.fieldOf("mesh").forGetter(Unbaked::mesh)).apply(i,Unbaked::new));
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public WeaponMeshRenderer bake(SpecialModelRenderer.BakingContext context){
            try(var input=Minecraft.getInstance().getResourceManager().open(mesh)){
                return new WeaponMeshRenderer(WeaponTriangleMesh.load(input));
            }catch(Exception e){LOG.error("Cannot load optional weapon mesh {}; disable the prototype resource pack to restore the original model",mesh,e);return null;}
        }
    }
}
