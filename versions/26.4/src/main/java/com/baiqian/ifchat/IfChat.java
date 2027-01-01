package com.baiqian.ifchat;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * IfChat —— 聊天相关的两件事，都在这一个模组里。
 *
 * <h2>1. {@code execute if chat} 条件分支</h2>
 * 给 {@code execute if} / {@code execute unless} 挂一个新的条件分支：
 * <pre>
 *   execute if     chat &lt;targets&gt; exact    "文本"
 *   execute if     chat &lt;targets&gt; contains "文本"
 *   execute unless chat &lt;targets&gt; exact    "文本"
 *   execute unless chat &lt;targets&gt; contains "文本"
 * </pre>
 * {@code exact} 完全相等，{@code contains} 包含；targets 里只要有一名玩家命中就算成立。
 *
 * <h2>2. 聊天签名掉线的规避</h2>
 * 把下发路径上的 {@code OutgoingChatMessage.Player} 换成
 * {@code OutgoingChatMessage.Disguised}，消息改走不校验签名的广播路径，
 * 规避"聊天消息验证失败"掉线。见 {@code mixin/ServerPlayerMixin}。
 */
@Mod(IfChat.MODID)
public class IfChat {

    public static final String MODID = "ifchat";

    public static final Logger LOGGER = LogUtils.getLogger();

    public IfChat(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        IfChatSetup.register(modBusGroup);
        context.registerConfig(ModConfig.Type.COMMON, IfChatConfig.SPEC);
        ModEvents.register();
        LOGGER.info("[ifchat] 已加载：execute if chat 分支 + 聊天未签名下发。");
    }

    /** 只在第一次真正剥离签名时打一条日志，避免刷屏；同时也是"混入是否生效"的探针。 */
    public static void logFirstChatStrip() {
        if (LOGGED_FIRST_CHAT_STRIP.compareAndSet(false, true)) {
            LOGGER.info("[ifchat] 已把一条签名聊天改写为未签名广播（客户端不会再做签名校验）。");
        }
    }

    private static final java.util.concurrent.atomic.AtomicBoolean LOGGED_FIRST_CHAT_STRIP =
            new java.util.concurrent.atomic.AtomicBoolean(false);
}
