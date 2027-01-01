package com.rottencode.mod.registry;

import com.rottencode.mod.RottenCodeMod;
import com.rottencode.mod.entity.Entity0x00Blk;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITIES, RottenCodeMod.MODID);

    public static final RegistryObject<EntityType<Entity0x00Blk>> ENTITY_0X00_BLK = ENTITIES.register("entity_0x00_blk",
            () -> EntityType.Builder.of(Entity0x00Blk::new, EntityClassification.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(64)
                    .fireImmune()
                    .build(new ResourceLocation(RottenCodeMod.MODID, "entity_0x00_blk").toString()));
}
