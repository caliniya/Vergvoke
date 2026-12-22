package caliniya.vergevoke.base.game;

import arc.struct.*;
import arc.util.pooling.*;
import caliniya.vergevoke.type.ai.*;

/** 与单位生命周期同步的 AI 对象池。每种 AI 类型使用独立池，避免实例状态串用。 */
public final class AIPool {
	private static final ObjectMap<Class<?>, Pool<AI>> pools = new ObjectMap<>();

	private AIPool() {
	}

	private static Pool<AI> pool(AI prototype) {
		Class<?> type = prototype.getClass();
		Pool<AI> result = pools.get(type);
		if (result == null) {
			result = new Pool<>(16, 512) {
				@Override
				protected AI newObject() {
					return prototype.copy();
				}
			};
			pools.put(type, result);
		}
		return result;
	}

	/** 从原型对应的池获取运行时 AI。 */
	public static synchronized AI obtain(AI prototype) {
		return prototype == null ? null : pool(prototype).obtain();
	}

	/** 归还运行时 AI，并清除其可变状态。 */
	public static synchronized void free(AI ai) {
		if (ai == null) return;
		pool(ai).free(ai);
	}

	/** 清空所有 AI 的空闲对象。 */
	public static synchronized void clear() {
		pools.each((type, pool) -> pool.clear());
	}
}
