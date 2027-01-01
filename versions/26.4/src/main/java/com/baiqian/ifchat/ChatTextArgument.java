package com.baiqian.ifchat;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.SerializableArgument;

/**
 * 26.4 的聊天文本参数。
 *
 * <p>26.4 把命令参数体系换成了 {@link SerializableArgument}：
 * 参数类型要自带 {@code Type}（MapCodec + StreamCodec），注册到
 * {@code Registries.COMMAND_ARGUMENT_TYPE} 才能随命令树同步给客户端。
 * 所以这个版本不能和 1.13 ~ 1.21.1 共用 Brigadier 版的 {@code ChatTextArgument}。
 *
 * <p>解析规则不变：引号开头走原版 {@code readQuotedString()}，
 * 否则一直读到空白为止，中文、日文、emoji 都行。
 */
public class ChatTextArgument implements SerializableArgument<String> {

    public static final ChatTextArgument INSTANCE = new ChatTextArgument();

    /** 无状态参数，直接生成单例 Type。 */
    public static final SerializableArgument.Type<ChatTextArgument> TYPE =
            SerializableArgument.singletonType(INSTANCE);

    public static ChatTextArgument chatText() {
        return INSTANCE;
    }

    /** 泛型版 getText：不绑定具体的 CommandSourceStack 类型。 */
    public static <S> String getText(CommandContext<S> context, String name) {
        return context.getArgument(name, String.class);
    }

    @Override
    public String parse(StringReader reader, ParseContext context) throws CommandSyntaxException {
        if (reader.canRead() && (reader.peek() == '"' || reader.peek() == '\'')) {
            return reader.readQuotedString();
        }

        int start = reader.getCursor();
        while (reader.canRead() && !Character.isWhitespace(reader.peek())) {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    @Override
    public SerializableArgument.Type<? extends SerializableArgument<String>> type() {
        return TYPE;
    }
}
