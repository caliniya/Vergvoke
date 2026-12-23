package caliniya.vergevoke.game.data;

import caliniya.vergevoke.base.ecs.Unit;

/** 单位移动目标的统一入口。 */
public final class UnitMovement {
	private UnitMovement() {
	}

	/** 设置移动目标并加入导航队列。 */
	public static void move(Unit unit, float x, float y) {
		unit.targetX = x;
		unit.targetY = y;
		unit.path = null;
		unit.pathIndex = 0;
		unit.pathed = false;
		synchronized (WorldData.moveunits) {
			if (!WorldData.moveunits.array.contains(unit)) WorldData.moveunits.add(unit);
		}
	}
}
