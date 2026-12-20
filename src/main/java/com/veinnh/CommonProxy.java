package com.veinnh;

import java.io.File;

import net.minecraftforge.common.MinecraftForge;

import com.veinnh.config.ServerConfig;
import com.veinnh.network.NetworkHandler;
import com.veinnh.server.ServerEvents;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent e) {
        ServerConfig.init(new File(e.getModConfigurationDirectory(), "veinnh-server.cfg"));
        NetworkHandler.init();
    }

    public void init(FMLInitializationEvent e) {
        ServerEvents events = new ServerEvents();
        MinecraftForge.EVENT_BUS.register(events); // BreakEvent, EntityJoinWorldEvent
        FMLCommonHandler.instance()
            .bus()
            .register(events); // login/logout, server tick
    }
}
