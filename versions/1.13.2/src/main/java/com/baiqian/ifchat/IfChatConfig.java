package com.baiqian.ifchat;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 通用配置。访问器在配置尚未加载时会退回内置默认值，避免命令提前执行时抛异常。
 */
public final class IfChatConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue CHAT_WINDOW_TICKS;
    public static final ForgeConfigSpec.BooleanValue CONSUME_ON_MATCH;

    private static final int DEFAULT_WINDOW_TICKS = 100;
    private static final boolean DEFAULT_CONSUME_ON_MATCH = true;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment(
                "execute if chat / execute unless chat 分支的设置。",
                "Settings for the 'execute if chat' / 'execute unless chat' branch."
        ).push("chat");

        CHAT_WINDOW_TICKS = builder
                .comment(
                        "一条聊天记录的有效期，单位是游戏刻（20 刻 = 1 秒）。",
                        "超过这个时间之后，这条发言不再被 execute if chat 命中。",
                        "100 刻 = 5 秒；设为 0 表示只在发言的当刻有效。",
                        "How long a chat message stays detectable, in game ticks (20 ticks = 1 second)."
                )
                .defineInRange("chatWindowTicks", DEFAULT_WINDOW_TICKS, 0, 72000);

        CONSUME_ON_MATCH = builder
                .comment(
                        "匹配成功后是否立刻清除这条聊天记录。",
                        "开启（默认）：循环命令方块只会触发一次，不会被同一句话反复触发。",
                        "关闭：在有效期内每一刻都会判定成功，方便同时被多个条件读取。",
                        "If true, a matching chat record is consumed immediately so that a repeating",
                        "command block fires only once. If false, the condition stays true until the",
                        "window expires, so several conditions can all read the same message."
                )
                .define("consumeOnMatch", DEFAULT_CONSUME_ON_MATCH);

        builder.pop();

        SPEC = builder.build();
    }

    private IfChatConfig() {
    }

    public static int windowTicks() {
        try {
            return CHAT_WINDOW_TICKS.get();
        } catch (RuntimeException e) {
            return DEFAULT_WINDOW_TICKS;
        }
    }

    public static boolean consumeOnMatch() {
        try {
            return CONSUME_ON_MATCH.get();
        } catch (RuntimeException e) {
            return DEFAULT_CONSUME_ON_MATCH;
        }
    }
}
