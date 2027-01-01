package com.baiqian.ifchat;

import com.google.gson.JsonObject;
import net.minecraft.commands.synchronization.ArgumentSerializer;
import net.minecraft.commands.synchronization.ArgumentTypes;
import net.minecraft.network.FriendlyByteBuf;

/**
 * 1.18.2 的参数类型注册。
 *
 * <p>1.19 之前没有 {@code ArgumentTypeInfo}，客户端命令树同步走的是
 * {@link ArgumentTypes} 静态表：服务端把参数类型按 id 序列化下发，
 * 客户端用同一张表反序列化。id 必须和 {@link ChatTextArgument} 的类绑定，
 * 两边注册一致才能正常解析命令树（Tab 补全）。
 */
public final class IfChatSetup {

    public static void register() {
        ArgumentTypes.register("ifchat:chat_text", ChatTextArgument.class, new ChatTextArgumentSerializer());
    }

    private static final class ChatTextArgumentSerializer implements ArgumentSerializer<ChatTextArgument> {

        @Override
        public void serializeToNetwork(ChatTextArgument argument, FriendlyByteBuf buffer) {
            // 参数不带额外数据，网络上只需要类型 id 就够了。
        }

        @Override
        public ChatTextArgument deserializeFromNetwork(FriendlyByteBuf buffer) {
            return ChatTextArgument.chatText();
        }

        @Override
        public void serializeToJson(ChatTextArgument argument, JsonObject json) {
            // 不带额外数据，json 里留空对象即可。
        }
    }

    private IfChatSetup() {
    }
}
