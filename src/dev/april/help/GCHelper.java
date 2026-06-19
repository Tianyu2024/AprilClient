package dev.april.help;

import static dev.april.util.MathUtil.runAsync;

/**
 * @Author: CN_tianyu
 */
public class GCHelper {
    private static long lastGcTime = 0;

    /**
     * 智能触发垃圾回收
     * 仅在游戏特定时机（如关闭菜单、断开服务器、加载完地图）调用
     * 带有冷却时间（Cooldown），防止频繁调用 System.gc() 反而卡顿
     */
    public static void triggerSmartGC() {
        long currentTime = System.currentTimeMillis();

        // 限制每 30 秒最多只能主动触发一次
        if (currentTime - lastGcTime > 30000) {
            lastGcTime = currentTime;

            // 🚀 在独立的守护线程里异步通知 JVM 进行垃圾回收和内存整理
            runAsync(() -> {
                System.out.println("[April] 正在游戏安全期悄悄清理内存垃圾...");
                System.gc();
            });
        }
    }
}
