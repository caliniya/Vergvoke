package caliniya.vergevoke.type.def.systems;

import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.system.System;

/**
 * 在并行线程上统一驱动所有单位 AI
 * <p>
 * 总之不在前台了AI可以往死里造
 *
 */
@ThreadDef(name = "AI")
@SystemDef(name = "AISystem", thread = "AI", index = 2)
public class AISystem extends System<AISystem> {

	/** 全局实例（构造器赋值；实例化由 Systems.startThreads 完成）。 */
	public static AISystem it;

	public AISystem() {
		it = this;
	}

	@Override
	public void update(float delta) {
		EntityArs.Unit.each(u -> {
			if (u.type == null || u.health <= 0f) {
				return;
			}
			if (u.ai != null && !u.ai.mainThread()) {
				u.ai.update(u, delta);
			}
		});
	}
}
