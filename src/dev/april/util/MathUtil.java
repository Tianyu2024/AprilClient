package dev.april.util;

import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.util.AxisAlignedBB;

/**
 * @Author: CN_tianyu
 */
public class MathUtil {
    private static final ThreadLocal<AxisAlignedBB[]> AABB_POOL = ThreadLocal.withInitial(() -> new AxisAlignedBB[]{
            new AxisAlignedBB(0,0,0,0,0,0),
            new AxisAlignedBB(0,0,0,0,0,0),
            new AxisAlignedBB(0,0,0,0,0,0),
            new AxisAlignedBB(0,0,0,0,0,0)
    });

    // 线程局部的索引计数器
    private static final ThreadLocal<Integer> POOL_INDEX = ThreadLocal.withInitial(() -> 0);

    /**
     * 安全获取一个免回收、高并发安全的临时 AABB 实例
     * 注意：该实例仅用于局部临时计算（如当前的碰撞检查），不要将其长期保存在实体或集合中。
     */
    public static AxisAlignedBB getTemporaryAABB(double x1, double y1, double z1, double x2, double y2, double z2) {
        AxisAlignedBB[] pool = AABB_POOL.get();
        int index = POOL_INDEX.get();

        // 循环复用 4 个槽位，防止同一行代码里嵌套调用冲突
        AxisAlignedBB aabb = pool[index];

        // 更新并循环索引 (0 -> 1 -> 2 -> 3 -> 0)
        POOL_INDEX.set((index + 1) & 3);

        // 刷新 AABB 的边界数值，0 内存开销！
        return aabb.setBounds(
                Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2)
        );
    }

    private static final float[] SIN_TABLE = new float[65536];
    private static final float RAD_TO_INDEX = 65536.0F / ((float)Math.PI * 2F);

    static {
        // 预先初始化正弦查找表
        for (int i = 0; i < 65536; ++i) {
            SIN_TABLE[i] = (float) Math.sin((double) i * Math.PI * 2.0 / 65536.0);
        }
    }

    /**
     * 高性能正弦计算（平替 MathHelper.sin）
     * 消除原版的浮点数乘法溢出与复杂的强转逻辑
     */
    public static float fastSin(float rad) {
        return SIN_TABLE[(int) (rad * RAD_TO_INDEX) & 65535];
    }

    /**
     * 高性能余弦计算（平替 MathHelper.cos）
     */
    public static float fastCos(float rad) {
        return SIN_TABLE[(int) (rad * RAD_TO_INDEX + 16384.0F) & 65535];
    }
    public static boolean isBoxInFrustum(double[][] frustumPlanes, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        for (int i = 0; i < 6; ++i) {
            double[] plane = frustumPlanes[i];
            if (plane[0] * (plane[0] > 0 ? maxX : minX) +
                    plane[1] * (plane[1] > 0 ? maxY : minY) +
                    plane[2] * (plane[2] > 0 ? maxZ : minZ) + plane[3] <= 0.0) {
                return false; // 完全在某一个裁剪面外面，直接踢掉，不渲染！
            }
        }
        return true;
    }
    public static boolean isBoxInCamera(ICamera camera, AxisAlignedBB aabb) {
        if (camera == null || aabb == null) return false;

        // 纯数字快速边界提取，配合短路求值
        return camera.isBoundingBoxInFrustum(aabb);
    }

    private static final java.util.concurrent.ExecutorService NETWORK_EXECUTOR =
            java.util.concurrent.Executors.newFixedThreadPool(
                    Math.max(2, Runtime.getRuntime().availableProcessors() / 2), // 根据 CPU 核心数动态分配线程
                    new java.util.concurrent.ThreadFactory() {
                        private int counter = 0;
                        @Override
                        public Thread newThread(Runnable r) {
                            Thread t = new Thread(r, "April-Network-Worker-" + counter++);
                            t.setDaemon(true); // 设置为守护线程，游戏关闭时自动销毁
                            t.setPriority(Thread.NORM_PRIORITY - 1); // 略低于主线程优先级，防止抢占渲染资源
                            return t;
                        }
                    }
            );

    /**
     * 提交一个异步任务到 April 核心线程池
     */
    public static void runAsync(Runnable task) {
        NETWORK_EXECUTOR.execute(task);
    }
}
