package com.baiqian.ifchat;

import java.util.Collection;
import java.util.Collections;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.arguments.EntityArgument;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * 往 {@code execute if} / {@code execute unless} 上挂一个 {@code chat} 条件分支。
 *
 * <p>语法（文本参数见 {@link ChatTextArgument}：中文可以不加引号，
 * 但文本本身含空格时必须加）：
 * <pre>
 *   execute if     chat &lt;targets&gt; exact    开门
 *   execute if     chat &lt;targets&gt; contains 开门
 *   execute if     chat &lt;targets&gt; contains "开 门"
 *   execute unless chat &lt;targets&gt; exact    开门
 * </pre>
 *
 * <p>实现方式与 vanilla 的 {@code ExecuteCommand.addConditionArguments} 完全一致：
 * 叶子节点用 {@code fork(execute根节点, 修饰器)} 把后续命令接到 execute 链上，
 * 同时用 {@code executes(...)} 处理"条件单独结尾"的用法（打印 Test passed / Test failed）。
 * 区别只是我们在命令树注册完成之后，用 Brigadier 公开的
 * {@link CommandNode#addChild(CommandNode)} 把节点挂上去，不需要 Mixin。
 */
public final class ExecuteChatCommand {

    private static final Logger LOGGER = LogManager.getLogger();

    private static final String ARG_TARGETS = "targets";
    private static final String ARG_TEXT = "text";

    private static final SimpleCommandExceptionType FAIL =
            new SimpleCommandExceptionType(new TextComponentTranslation("commands.execute.conditional.fail"));

    private ExecuteChatCommand() {
    }

    /** 由 RegisterCommandsEvent 调用。 */
    public static void inject(CommandDispatcher<CommandSource> dispatcher) {
        CommandNode<CommandSource> executeNode = dispatcher.getRoot().getChild("execute");
        if (executeNode == null) {
            LOGGER.warn("[ifchat] 找不到 /execute 命令节点，execute if chat 分支未注入。");
            return;
        }
        injectBranch(executeNode, "if", true);
        injectBranch(executeNode, "unless", false);
    }

    private static void injectBranch(CommandNode<CommandSource> executeNode, String branch, boolean isIf) {
        CommandNode<CommandSource> conditionNode = executeNode.getChild(branch);
        if (conditionNode == null) {
            LOGGER.warn("[ifchat] 找不到 /execute {} 命令节点，该分支未注入。", branch);
            return;
        }

        LiteralCommandNode<CommandSource> chatNode = Commands.literal("chat")
                .then(Commands.argument(ARG_TARGETS, EntityArgument.multiplePlayers())
                        .then(mode("exact", executeNode, isIf, true))
                        .then(mode("contains", executeNode, isIf, false)))
                .build();

        conditionNode.addChild(chatNode);
    }

    /**
     * 构造 {@code exact "文本"} / {@code contains "文本"} 这一层。
     *
     * @param exact true = 完全相等，false = 包含
     */
    private static ArgumentBuilder<CommandSource, ?> mode(String literal,
                                                               CommandNode<CommandSource> forkTarget,
                                                               boolean isIf,
                                                               boolean exact) {
        return Commands.literal(literal).then(
                Commands.argument(ARG_TEXT, ChatTextArgument.chatText())
                        .fork(forkTarget, ctx -> forkResult(ctx, isIf, exact))
                        .executes(ctx -> {
                            if (test(ctx, exact) == isIf) {
                                ctx.getSource().sendFeedback(
                                        new TextComponentTranslation("commands.execute.conditional.pass"),
                                        false);
                                return 1;
                            }
                            throw FAIL.create();
                        }));
    }

    /** 条件成立时把当前 source 交回 execute 链，否则中断（返回空集合）。 */
    private static Collection<CommandSource> forkResult(CommandContext<CommandSource> ctx,
                                                             boolean isIf,
                                                             boolean exact) throws CommandSyntaxException {
        if (test(ctx, exact) == isIf) {
            return Collections.singleton(ctx.getSource());
        }
        return Collections.emptyList();
    }

    /** 只要 targets 里有任意一名玩家的最近发言命中，就算条件成立。 */
    private static boolean test(CommandContext<CommandSource> ctx, boolean exact) throws CommandSyntaxException {
        String text = ChatTextArgument.getText(ctx, ARG_TEXT);
        // 用 getOptionalPlayers：没有玩家时返回空集合，而不是抛 NO_PLAYERS_FOUND，
        // 与 vanilla 的 execute if entity 行为一致（条件不成立而不是命令报错）。
        Collection<EntityPlayerMP> players = EntityArgument.getPlayersAllowingNone(ctx, ARG_TARGETS);
        for (EntityPlayerMP player : players) {
            if (ChatTracker.matches(player.getUniqueID(), text, exact,
                    IfChatConfig.windowTicks(), IfChatConfig.consumeOnMatch())) {
                return true;
            }
        }
        return false;
    }
}
