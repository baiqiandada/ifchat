package com.baiqian.ifchat;

import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * 26.4 的参数类型注册。
 *
 * <p>26.4 的注册表里存的是 {@link SerializableArgument.Type}（不是 1.19~1.21 的
 * {@code ArgumentTypeInfo}），并且 {@code DeferredRegister.register} 接收的是
 * {@link BusGroup}（{@code context.getModBusGroup()}）。
 */
public final class IfChatSetup {

    private static final DeferredRegister<SerializableArgument.Type<?>> ARGUMENT_TYPES =
            DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, IfChat.MODID);

    public static final RegistryObject<SerializableArgument.Type<?>> CHAT_TEXT =
            ARGUMENT_TYPES.register("chat_text", () -> ChatTextArgument.TYPE);

    public static void register(BusGroup modBusGroup) {
        ARGUMENT_TYPES.register(modBusGroup);
    }

    private IfChatSetup() {
    }
}
