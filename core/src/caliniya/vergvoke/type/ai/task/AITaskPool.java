package caliniya.vergvoke.type.ai.task;

import arc.struct.ObjectMap;
import arc.util.pooling.Pool;

/** 统一的 AI 任务对象池，按任务运行时类型保存对象池。 */
public final class AITaskPool {
    private static final ObjectMap<Class<?>, Pool<?>> pools = new ObjectMap<>();

    private AITaskPool() {
    }

    public static synchronized AITask obtain() {
        return obtain(AITask.class);
    }

    @SuppressWarnings("unchecked")
    public static synchronized <T extends AITask> T obtain(Class<T> type) {
        Pool<T> pool = (Pool<T>) pools.get(type);
        if (pool == null) {
            pool = new Pool<>(16, 4096) {
                @Override
                protected T newObject() {
                    try {
                        return type.getDeclaredConstructor().newInstance();
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException("Cannot create AI task: " + type.getName(), e);
                    }
                }
            };
            pools.put(type, pool);
        }
        return pool.obtain();
    }

    @SuppressWarnings("unchecked")
    public static synchronized void free(AITask task) {
        if (task == null) return;
        Pool<AITask> pool = (Pool<AITask>) pools.get(task.getClass());
        if (pool != null) pool.free(task);
    }

    public static synchronized void clear() {
        for (Pool<?> pool : pools.values()) pool.clear();
    }
}
