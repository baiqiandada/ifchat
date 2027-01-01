package com.baiqian.ifchat;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;

@Mod.EventBusSubscriber(modid = IfChat.MODID)
public final class ModEvents {

    private ModEvents() {
    }

    /** 命令树建好后，把 chat 分支挂到 execute 的 if / unless 上。 */
    @SubscribeEvent
    public static void onServerStarting(FMLServerStartingEvent event) {
        ExecuteChatCommand.inject(event.getCommandDispatcher());
    }

    /** 玩家发言时记录原文。1.13.2 的 ServerChatEvent 只有 getMessage()（String）。 */
    @SubscribeEvent
    public static void onServerChat(ServerChatEvent event) {
        EntityPlayerMP player = event.getPlayer();
        String raw = event.getMessage();
        if (player != null && raw != null) {
            ChatTracker.record(player.getUniqueID(), raw);
        }
    }

    /** 推进内部时钟，用于判断聊天记录是否过期。 */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ChatTracker.advanceTick();
        }
    }

    /** 服务器关闭时清空记录，避免集成服务器重开世界后残留。 */
    @SubscribeEvent
    public static void onServerStopped(FMLServerStoppedEvent event) {
        ChatTracker.clear();
    }
}
