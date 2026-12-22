package caliniya.vergevoke.type.def.systems;

import arc.struct.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.game.data.*;
import caliniya.vergevoke.system.System;

/**
 *
 * 在后台并行的专用导航线程
 */
@ThreadDef(name = "route")
@SystemDef(name = "RouteSystem", thread = "route", index = 1)
public class RouteSystem extends System<RouteSystem> {

	/** 全局实例（构造器赋值；实例化由 Systems.startThreads 完成）。 */
	public static RouteSystem it;

	private final Ar<Unit> processList = new Ar<>();

	public RouteSystem() {
		it = this;
	}

	@Override
	public void update(float delta) {
		processList.clear();
		synchronized (WorldData.moveunits) {
			processList.addAll(WorldData.moveunits);
		}

		for (int i = 0; i < processList.size; ++i) {
			Unit u = processList.get(i);

			if (u == null || u.health <= 0) {
				synchronized (WorldData.moveunits) {
					WorldData.moveunits.remove(u);
				}
				continue;
			}

			u.updateRouteComp(delta);

			// 到达 / 不可达：组件已清速度并置空路径（path == null），摘出 moveunits
			if (u.path == null) {
				synchronized (WorldData.moveunits) {
					WorldData.moveunits.remove(u);
				}
			}
		}
	}
}
