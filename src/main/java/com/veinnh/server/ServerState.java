package com.veinnh.server;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;

import com.veinnh.config.ServerConfig;
import com.veinnh.config.ServerSettings;

public final class ServerState {

    private static final Map<UUID, PlayerVeinState> STATES = new ConcurrentHashMap<UUID, PlayerVeinState>();

    private ServerState() {}

    public static PlayerVeinState peek(EntityPlayer p) {
        return STATES.get(p.getUniqueID());
    }

    public static PlayerVeinState get(EntityPlayer p) {
        PlayerVeinState st = STATES.get(p.getUniqueID());
        if (st == null) {
            st = new PlayerVeinState();
            ServerSettings s = ServerConfig.get();
            st.blockLimit = s.defaultBlockLimit;
            st.jumpLimit = s.defaultJumpLimit;
            st.searchRadius = s.defaultSearchRadius;
            STATES.put(p.getUniqueID(), st);
        }
        return st;
    }

    public static void remove(UUID id) {
        STATES.remove(id);
    }
}
