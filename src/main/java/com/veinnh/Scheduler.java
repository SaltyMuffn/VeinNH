package com.veinnh;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Hands work from netty threads to the server / client main threads (1.7.10 has no addScheduledTask). */
public final class Scheduler {

    private static final Queue<Runnable> SERVER = new ConcurrentLinkedQueue<Runnable>();
    private static final Queue<Runnable> CLIENT = new ConcurrentLinkedQueue<Runnable>();

    private Scheduler() {}

    public static void server(Runnable r) {
        SERVER.add(r);
    }

    public static void client(Runnable r) {
        CLIENT.add(r);
    }

    public static void drainServer() {
        drain(SERVER);
    }

    public static void drainClient() {
        drain(CLIENT);
    }

    private static void drain(Queue<Runnable> q) {
        Runnable r;
        while ((r = q.poll()) != null) {
            try {
                r.run();
            } catch (Throwable t) {
                VeinNH.LOG.error("VeinNH scheduled task failed", t);
            }
        }
    }
}
