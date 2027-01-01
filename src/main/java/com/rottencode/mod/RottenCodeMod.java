package com.rottencode.mod;

import com.rottencode.mod.client.Entity0x00Renderer;
import com.rottencode.mod.command.RottenCommand;
import com.rottencode.mod.entity.Entity0x00Blk;
import com.rottencode.mod.events.RottenEventHandler;
import com.rottencode.mod.registry.ModBlocks;
import com.rottencode.mod.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(RottenCodeMod.MODID)
public class RottenCodeMod {
    public static final String MODID = "rottencode";

    public RottenCodeMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        modBus.addListener(this::registerAttributes);
        MinecraftForge.EVENT_BUS.register(new RottenEventHandler());
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.ENTITY_0X00_BLK.get(), Entity0x00Blk.createAttributes().build());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        RottenCommand.register(event.getDispatcher());
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            RenderingRegistry.registerEntityRenderingHandler(ModEntities.ENTITY_0X00_BLK.get(), Entity0x00Renderer::new);
        }
    }
}
