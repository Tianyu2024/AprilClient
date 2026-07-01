package dev.april.util;

import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.util.AxisAlignedBB;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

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

    private static final ThreadLocal<Integer> POOL_INDEX = ThreadLocal.withInitial(() -> 0);

    public static AxisAlignedBB getTemporaryAABB(double x1, double y1, double z1, double x2, double y2, double z2) {
        AxisAlignedBB[] pool = AABB_POOL.get();
        int index = POOL_INDEX.get();
        AxisAlignedBB aabb = pool[index];
        POOL_INDEX.set((index + 1) & 3);
        return aabb.setBounds(
                Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2)
        );
    }

    private static final float[] SIN_TABLE = new float[65536];
    private static final float RAD_TO_INDEX = 65536.0F / ((float) Math.PI * 2F);

    static {
        for (int i = 0; i < 65536; ++i) {
            SIN_TABLE[i] = (float) Math.sin((double) i * Math.PI * 2.0 / 65536.0);
        }
    }

    public static float fastSin(float rad) {
        return SIN_TABLE[(int) (rad * RAD_TO_INDEX) & 65535];
    }

    public static float fastCos(float rad) {
        return SIN_TABLE[(int) (rad * RAD_TO_INDEX + 16384.0F) & 65535];
    }

    public static boolean isBoxInFrustum(double[][] frustumPlanes, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (frustumPlanes == null) return true;
        for (int i = 0; i < 6; ++i) {
            double[] plane = frustumPlanes[i];
            if (plane == null || plane.length < 4) continue;
            double dot = plane[0] * (plane[0] > 0 ? maxX : minX)
                    + plane[1] * (plane[1] > 0 ? maxY : minY)
                    + plane[2] * (plane[2] > 0 ? maxZ : minZ) + plane[3];
            if (dot <= 0.0) {
                return false;
            }
        }
        return true;
    }

    public static boolean isBoxInCamera(ICamera camera, AxisAlignedBB aabb) {
        if (camera == null || aabb == null) return false;
        return camera.isBoundingBoxInFrustum(aabb);
    }

    private static final ExecutorService NETWORK_EXECUTOR = Executors.newFixedThreadPool(
            Math.max(2, Runtime.getRuntime().availableProcessors() / 2),
            new ThreadFactory() {
                private int counter = 0;
                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "April-Network-Worker-" + counter++);
                    t.setDaemon(true);
                    t.setPriority(Thread.NORM_PRIORITY - 1);
                    return t;
                }
            }
    );

    public static void runAsync(Runnable task) {
        if (task == null) return;
        try {
            NETWORK_EXECUTOR.execute(() -> {
                try {
                    task.run();
                } catch (Throwable t) {
                    System.err.println("[April] 异步任务执行异常: " + t.getMessage());
                    t.printStackTrace();
                }
            });
        } catch (Exception e) {
            System.err.println("[April] 提交异步任务失败，线程池已满");
        }
    }

    public static void shutdownThreadPool() {
        NETWORK_EXECUTOR.shutdown();
        try {
            if (!NETWORK_EXECUTOR.awaitTermination(1, TimeUnit.SECONDS)) {
                NETWORK_EXECUTOR.shutdownNow();
            }
        } catch (InterruptedException e) {
            NETWORK_EXECUTOR.shutdownNow();
        }
    }
}