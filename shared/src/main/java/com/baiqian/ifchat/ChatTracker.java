package com.baiqian.ifchat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 记录每个玩家最近一次发言，供 {@code execute if chat} 判定使用。
 *
 * <p>只保留"最近一条"，并且只在有效时间窗内有效（窗长由调用方传入，
 * 通常来自配置 {@code chat.chatWindowTicks}）；过期记录会在下次访问时顺手清掉，
 * 所以不会无限增长。
 *
 * <p>这个类不依赖任何 Minecraft / Forge 类，1.13 ~ 26.x 共用同一份源码。
 * 版本层的事件订阅负责把聊天原文 {@link #record(UUID, String)} 进来，
 * 并在每个服务端刻调用 {@link #advanceTick()}。
 */
public final class ChatTracker {

    private static final class Record {
        final String text;
        final long tick;

        Record(String text, long tick) {
            this.text = text;
            this.tick = tick;
        }
    }

    private static final Map<UUID, Record> RECORDS = new ConcurrentHashMap<>();

    /** 内部时钟，由服务端 tick 事件每刻推进一次（只在服务端线程写，读用 volatile 保证可见性）。 */
    private static volatile long currentTick;

    private ChatTracker() {
    }

    /** 推进内部时钟。 */
    public static void advanceTick() {
        currentTick++;
    }

    /** 记录"某个玩家刚说了一句 text"。 */
    public static void record(UUID uuid, String text) {
        RECORDS.put(uuid, new Record(text, currentTick));
    }

    /**
     * 判断该玩家最近一条发言是否命中。
     *
     * @param uuid           玩家 UUID
     * @param text           要比较的文本
     * @param exact          {@code true} = 完全相等，{@code false} = 包含
     * @param windowTicks    记录有效期（游戏刻）
     * @param consumeOnMatch 命中后是否立刻清除记录
     */
    public static boolean matches(UUID uuid, String text, boolean exact,
                                  int windowTicks, boolean consumeOnMatch) {
        Record record = RECORDS.get(uuid);
        if (record == null) {
            return false;
        }

        long age = currentTick - record.tick;
        if (age < 0L || age > windowTicks) {
            RECORDS.remove(uuid, record);
            return false;
        }

        boolean hit = exact ? record.text.equals(text) : record.text.contains(text);
        if (hit && consumeOnMatch) {
            RECORDS.remove(uuid, record);
        }
        return hit;
    }

    /** 清空全部记录（服务器关闭时调用）。 */
    public static void clear() {
        RECORDS.clear();
    }
}
