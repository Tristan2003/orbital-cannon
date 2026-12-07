package com.example.orbitalcannon;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Four-piece protection, evaluated from equipped stacks on both sides. */
public final class RiftArmor {
    public static Item HELMET,CHESTPLATE,LEGGINGS,BOOTS;
    private static final ArmorMaterial BASE=ArmorMaterials.NETHERITE;
    private static final ArmorMaterial MATERIAL=new ArmorMaterial(
            BASE.durability(),BASE.defense(),BASE.enchantmentValue(),BASE.equipSound(),
            BASE.toughness(),BASE.knockbackResistance(),BASE.repairIngredient(),
            ResourceKey.create(EquipmentAssets.ROOT_ID,Identifier.fromNamespaceAndPath("orbitalcannon","rift")));
    static void register(){
        HELMET=piece("rift_helmet",ArmorType.HELMET);
        CHESTPLATE=piece("rift_chestplate",ArmorType.CHESTPLATE);
        LEGGINGS=piece("rift_leggings",ArmorType.LEGGINGS);
        BOOTS=piece("rift_boots",ArmorType.BOOTS);
    }
    private static Item piece(String name,ArmorType type){
        var id=Identifier.fromNamespaceAndPath("orbitalcannon",name);
        var key=ResourceKey.create(Registries.ITEM,id);
        return Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties()
                .setId(key).humanoidArmor(MATERIAL,type).rarity(Rarity.EPIC)));
    }
    public static boolean fullSet(LivingEntity entity){
        return entity!=null&&HELMET!=null&&entity.getItemBySlot(EquipmentSlot.HEAD).is(HELMET)
            &&entity.getItemBySlot(EquipmentSlot.CHEST).is(CHESTPLATE)
            &&entity.getItemBySlot(EquipmentSlot.LEGS).is(LEGGINGS)
            &&entity.getItemBySlot(EquipmentSlot.FEET).is(BOOTS);
    }
    private RiftArmor(){}
}
