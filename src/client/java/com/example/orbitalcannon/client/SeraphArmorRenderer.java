package com.example.orbitalcannon.client;

import com.example.orbitalcannon.RiftArmor;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import java.util.EnumMap;
import java.util.HashMap;

/** Native equipment submission: cached cuboids, inherited animated pose, no scene pass. */
final class SeraphArmorRenderer implements ArmorRenderer {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("orbitalcannon","textures/block/seraph_armor.png");
    private final EnumMap<EquipmentSlot,Model.Simple> models=new EnumMap<>(EquipmentSlot.class);
    static void register(){
        ArmorRenderer.register((ArmorRenderer.Factory)context->new SeraphArmorRenderer(),
            RiftArmor.HELMET,RiftArmor.CHESTPLATE,RiftArmor.LEGGINGS,RiftArmor.BOOTS);
    }
    private SeraphArmorRenderer(){
        for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET})
            models.put(slot,bake(slot));
    }
    private static Model.Simple bake(EquipmentSlot slot){
        var mesh=new MeshDefinition();
        var root=mesh.getRoot();
        var bones=new HashMap<String,PartDefinition>();
        for(String name:new String[]{"head","body","right_arm","left_arm","right_leg","left_leg"})
            bones.put(name,root.addOrReplaceChild(name,CubeListBuilder.create(),PartPose.ZERO));
        int index=0;
        for(var p:SeraphArmorGeometry.PIECES){
            int plate=index++;
            if(!p.slot().equals(slot.name()))continue;
            int u=SeraphArmorUv.u(plate),v=SeraphArmorUv.v(plate);
            var cube=CubeListBuilder.create().texOffs(u,v)
                .addBox(-p.w()/2,-p.h()/2,-p.d()/2,p.w(),p.h(),p.d());
            bones.get(p.bone()).addOrReplaceChild("seraph_"+plate,cube,
                PartPose.offsetAndRotation(p.x(),p.y(),p.z(),p.rx(),p.ry(),p.rz()));
        }
        return new Model.Simple(LayerDefinition.create(mesh,SeraphArmorUv.WIDTH,SeraphArmorUv.HEIGHT).bakeRoot(),RenderTypes::armorCutoutNoCull);
    }
    @Override public void render(PoseStack pose,SubmitNodeCollector queue,ItemStack stack,HumanoidRenderState state,
            EquipmentSlot slot,int light,HumanoidModel<HumanoidRenderState> contextModel){
        var model=models.get(slot);
        if(model==null)return;
        var type=stack.hasFoil()?RenderTypes.armorCutoutNoCullGlint(TEXTURE):RenderTypes.armorCutoutNoCull(TEXTURE);
        // Fabric copies matching source bone transforms at deferred model render,
        // including head turns, crouching, arm movement and the walking pose.
        ArmorRenderer.submitTransformCopyingModel(contextModel,state,model,Unit.INSTANCE,false,
            queue.order(0),pose,type,light,OverlayTexture.NO_OVERLAY,state.outlineColor);
    }
}
