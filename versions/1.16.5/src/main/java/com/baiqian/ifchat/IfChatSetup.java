package com.baiqian.ifchat;

import net.minecraft.command.arguments.ArgumentSerializer;
import net.minecraft.command.arguments.ArgumentTypes;

/**
 * 1.16.5 的参数类型注册。
 *
 * <p>1.19 之前没有 {@code ArgumentTypeInfo}，客户端命令树同步走的是
 * {@link ArgumentTypes} 静态表：服务端把参数类型按 id 序列化下发，
 * 客户端用同一张表反序列化。id 必须和 {@link ChatTextArgument} 的类绑定，
 * 两边注册一致才能正常解析命令树（Tab 补全）。
 *
 * <p>1.16.5 的 {@link ArgumentSerializer} 自带空参序列化实现，直接传构造器引用即可。
 */
public final class IfChatSetup {

    public static void register() {
        ArgumentTypes.register("ifchat:chat_text", ChatTextArgument.class,
                new ArgumentSerializer<>(ChatTextArgument::new));
    }

    private IfChatSetup() {
    }
}
