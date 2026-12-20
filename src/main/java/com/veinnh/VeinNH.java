package com.veinnh;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.veinnh.command.CommandVeinNH;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

@Mod(
    modid = VeinNH.MODID,
    name = "VeinNH",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    acceptableRemoteVersions = "*",
    guiFactory = "com.veinnh.client.gui.VeinNHGuiFactory")
public class VeinNH {

    public static final String MODID = "veinnh";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static VeinNH instance;

    @SidedProxy(clientSide = "com.veinnh.client.ClientProxy", serverSide = "com.veinnh.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        proxy.preInit(e);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        proxy.init(e);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandVeinNH());
    }
}
