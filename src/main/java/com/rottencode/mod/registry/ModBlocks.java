package com.rottencode.mod.registry;

import com.rottencode.mod.RottenCodeMod;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, RottenCodeMod.MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RottenCodeMod.MODID);

    public static final RegistryObject<Block> DEAD_GLOWSTONE = registerBlock("dead_glowstone",
            () -> new Block(AbstractBlock.Properties.of(Material.GLASS)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 0)));

    public static final RegistryObject<Block> DEAD_SHROOMLIGHT = registerBlock("dead_shroomlight",
            () -> new Block(AbstractBlock.Properties.of(Material.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.SHROOMLIGHT)
                    .lightLevel(state -> 0)));

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        RegistryObject<T> reg = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(reg.get(), new Item.Properties().tab(ItemGroup.TAB_BUILDING_BLOCKS)));
        return reg;
    }
}
