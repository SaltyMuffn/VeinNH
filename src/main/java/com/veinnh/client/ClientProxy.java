package com.veinnh.client;

import java.io.File;

import net.minecraftforge.common.MinecraftForge;

import com.veinnh.CommonProxy;
import com.veinnh.config.ClientConfig;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent e) {
        super.preInit(e);
        ClientConfig.init(new File(e.getModConfigurationDirectory(), "veinnh-client.cfg"));
    }

    @Override
    public void init(FMLInitializationEvent e) {
        super.init(e);
        ClientRegistry.registerKeyBinding(KeyBindings.ACTIVATE);
        ClientRegistry.registerKeyBinding(KeyBindings.SETTINGS);
        ClientRegistry.registerKeyBinding(KeyBindings.CYCLE_SHAPE);
        FMLCommonHandler.instance()
            .bus()
            .register(new ClientHandler()); // ticks, connect/disconnect
        MinecraftForge.EVENT_BUS.register(new ClientRenderHandler()); // render, HUD, mouse wheel
    }
}
