package com.baiqian.ifchat;

import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * IfChat —— 给 {@code execute if} / {@code execute unless} 挂一个新的条件分支：
 * <pre>
 *   execute if     chat &lt;targets&gt; exact    "文本"
 *   execute if     chat &lt;targets&gt; contains "文本"
 *   execute unless chat &lt;targets&gt; exact    "文本"
 *   execute unless chat &lt;targets&gt; contains "文本"
 * </pre>
 * {@code exact} 完全相等，{@code contains} 包含；targets 里只要有一名玩家命中就算成立。
 * 见 {@code ExecuteChatCommand}。
 *
 * <p>1.16.5 没有聊天签名机制，所以不需要 1.19+ 那套"强制未签名下发"的 Mixin。
 */
@Mod(IfChat.MODID)
public class IfChat {

    public static final String MODID = "ifchat";

    public static final Logger LOGGER = LogManager.getLogger();

    public IfChat() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, IfChatConfig.SPEC);
        LOGGER.info("[ifchat] 已加载：execute if chat 分支。");
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(IfChatSetup::register);
    }
}
