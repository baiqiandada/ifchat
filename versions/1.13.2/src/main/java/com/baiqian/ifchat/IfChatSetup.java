package com.baiqian.ifchat;

import com.google.gson.JsonObject;
import net.minecraft.command.arguments.ArgumentTypes;
import net.minecraft.command.arguments.IArgumentSerializer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;

/**
 * 1.13.2 的参数类型注册。
 *
 * <p>1.19 之前没有 {@code ArgumentTypeInfo}，客户端命令树同步走的是
 * {@link ArgumentTypes} 静态表：服务端把参数类型按 id 序列化下发，
 * 客户端用同一张表反序列化。id 必须和 {@link ChatTextArgument} 的类绑定，
 * 两边注册一致才能正常解析命令树（Tab 补全）。
 *
 * <p>1.13.2 的 {@link IArgumentSerializer} 方法名还没统一（{@code write/read}，
 * 写 JSON 的那个还是 SRG 名 {@code func_212244_a}）。
 */
public final class IfChatSetup {

    public static void register() {
        ArgumentTypes.register(new ResourceLocation("ifchat", "chat_text"),
                ChatTextArgument.class, new ChatTextArgumentSerializer());
    }

    private static final class ChatTextArgumentSerializer implements IArgumentSerializer<ChatTextArgument> {

        @Override
        public void write(ChatTextArgument argument, PacketBuffer buffer) {
            // 参数不带额外数据，网络上只需要类型 id 就够了。
        }

        @Override
        public ChatTextArgument read(PacketBuffer buffer) {
            return ChatTextArgument.chatText();
        }

        @Override
        public void func_212244_a(ChatTextArgument argument, JsonObject json) {
            // 不带额外数据，json 里留空对象即可。
        }
    }

    private IfChatSetup() {
    }
}
