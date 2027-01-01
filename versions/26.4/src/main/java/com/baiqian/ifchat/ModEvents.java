package com.baiqian.ifchat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/**
 * 26.4 的事件订阅。
 *
 * <p>26.4 的 EventBus 7 不用 {@code @SubscribeEvent}，而是直接往事件自己的
 * 静态 {@code BUS} 上 {@code addListener}。
 */
public final class ModEvents {

    private ModEvents() {
    }

    public static void register() {
        RegisterCommandsEvent.BUS.addListener(ModEvents::onRegisterCommands);
        ServerChatEvent.BUS.addListener(ModEvents::onServerChat);
        TickEvent.ServerTickEvent.Post.BUS.addListener(ModEvents::onServerTick);
        ServerStoppedEvent.BUS.addListener(ModEvents::onServerStopped);
    }

    /** 命令树建好后，把 chat 分支挂到 execute 的 if / unless 上。 */
    private static void onRegisterCommands(RegisterCommandsEvent event) {
        ExecuteChatCommand.inject(event.getDispatcher());
    }

    /** 玩家发言时记录原文。 */
    private static void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String raw = event.getRawText();
        if (player != null && raw != null) {
            ChatTracker.record(player.getUUID(), raw);
        }
    }

    /** 推进内部时钟，用于判断聊天记录是否过期。 */
    private static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        ChatTracker.advanceTick();
    }

    /** 服务器关闭时清空记录，避免集成服务器重开世界后残留。 */
    private static void onServerStopped(ServerStoppedEvent event) {
        ChatTracker.clear();
    }
}
