package com.watermelon0117.aicraft.items;

import com.watermelon0117.aicraft.client.renderer.MyBlockEntityWithoutLevelRenderer;
import com.watermelon0117.aicraft.init.ItemInit;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/**
 * Fresh AICraft armor output.
 *
 * The item is a real ArmorItem so vanilla/NeoForge equipment-slot,
 * durability, attribute and humanoid armor rendering paths remain active.
 * Its inventory icon is still rendered through the original AICraft dynamic
 * item renderer, while the worn armor layer is resolved from the selected
 * registered armor template when that source exposes a normal armor material.
 */
public final class AICraftArmorItem extends ArmorItem implements AICraftGeneratedOutput {
    public AICraftArmorItem(Holder<ArmorMaterial> material, Type type, Item.Properties properties) {
        super(material, type, properties);
    }

    @Override
    public net.minecraft.network.chat.Component getName(ItemStack stack) {
        return MainItem.getGeneratedDisplayName(stack, "Generated Armor");
    }

    @Override
    public void initializeAICraftOutput(
            ItemStack output, String generatedId, String displayName,
            com.watermelon0117.aicraft.gpt.opanai.ItemResult design) {
        MainItem.validateGeneratedIdentity(output, generatedId, displayName);
    }

    private static ArmorItem getTemplateArmor(ItemStack stack) {
        String templateId = MainItem.getAICraftData(stack).getString("templateRegistryId");
        ResourceLocation id = ResourceLocation.tryParse(templateId);
        if (id == null) return null;
        var template = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        return template instanceof ArmorItem armorTemplate ? armorTemplate : null;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        ArmorItem template = getTemplateArmor(stack);
        return template == null
                ? super.isValidRepairItem(stack, repair)
                : template.isValidRepairItem(stack, repair);
    }

    /**
     * NeoForge's stack-sensitive enchantment value keeps gold/leather/etc.
     * template enchantability instead of always using the iron output base.
     */
    @Override
    public int getEnchantmentValue(ItemStack stack) {
        ArmorItem template = getTemplateArmor(stack);
        return template == null
                ? super.getEnchantmentValue(stack)
                : template.getEnchantmentValue();
    }

    @Override
    public ResourceLocation getArmorTexture(
            ItemStack stack, Entity entity, EquipmentSlot slot,
            ArmorMaterial.Layer layer, boolean innerModel) {
        ArmorItem armorTemplate = getTemplateArmor(stack);
        if (armorTemplate != null) {
            List<ArmorMaterial.Layer> layers = armorTemplate.getMaterial().value().layers();
            if (!layers.isEmpty()) {
                    // The initial Stage 1 renderer transfers the selected
                    // template's first wearable texture layer. Extra custom
                    // overlays are recorded as partial visual provenance.
                return layers.get(0).texture(innerModel);
            }
        }
        return layer.texture(innerModel);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (MainItem.renderer == null) {
            MainItem.renderer = new MyBlockEntityWithoutLevelRenderer();
        }
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return MainItem.renderer;
            }
        });
    }
}
