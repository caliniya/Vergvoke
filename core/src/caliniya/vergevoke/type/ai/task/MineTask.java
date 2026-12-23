package caliniya.vergevoke.type.ai.task;

import caliniya.vergevoke.base.ecs.Unit;
import caliniya.vergevoke.game.data.RouteData;
import caliniya.vergevoke.game.data.WorldData;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import caliniya.vergevoke.world.World;
import caliniya.vergevoke.world.enverment.Vein;

/** 在指定矿格持续采矿，直到矿格失效或单位载荷已满。 */
public class MineTask extends AITask {
	public int tileX, tileY;
	/** 是否自动移动到矿脉外侧的最大采矿距离。 */
	public boolean moveToMine;
	private final Vec2 moveTarget = new Vec2();

	public MineTask setTarget(int tileX, int tileY) {
		return setTarget(tileX, tileY, false);
	}

	/** 设置矿格，并可选地让单位自动移动到最大采矿距离。 */
	public MineTask setTarget(int tileX, int tileY, boolean moveToMine) {
		this.tileX = tileX;
		this.tileY = tileY;
		this.moveToMine = moveToMine;
		complete = false;
		finished = false;
		return this;
	}

	@Override
	public void run(Unit unit, float delta) {
		frameTime = delta;
		if (unit.item == null || unit.item.remaining() <= 0) {
			finish();
			return;
		}
		if (!valid(unit)) {
			unit.mineProgress = 0f;
			finish();
			return;
		}
		float oreX = (tileX + 0.5f) * WorldData.TILE_SIZE;
		float oreY = (tileY + 0.5f) * WorldData.TILE_SIZE;
		float distance = Mathf.dst(unit.x, unit.y, oreX, oreY);
		if (moveToMine && unit.mineRange > 0f && (distance > unit.mineRange || distance < unit.mineRange - 2f)) {
			if (!setMiningPosition(unit, oreX, oreY)) {
				unit.mineProgress = 0f;
				finish();
			}
			return;
		}
		unit.tryMine(tileX, tileY, delta);
		if (!unit.mining || unit.item.remaining() <= 0) finish();
	}

	/** 计算矿脉外侧的目标点并提交导航。 */
	private boolean setMiningPosition(Unit unit, float oreX, float oreY) {
		float dx = unit.x - oreX, dy = unit.y - oreY;
		if (dx * dx + dy * dy < 0.0001f) {
			dx = Mathf.cosDeg(unit.rotation);
			dy = Mathf.sinDeg(unit.rotation);
		} else {
			float len = Mathf.sqrt(dx * dx + dy * dy);
			dx /= len;
			dy /= len;
		}
		moveTarget.set(oreX + dx * unit.mineRange, oreY + dy * unit.mineRange);
		World world = WorldData.world;
		float edge = WorldData.TILE_SIZE * 0.5f;
		moveTarget.x = Mathf.clamp(moveTarget.x, edge, world.W * WorldData.TILE_SIZE - edge);
		moveTarget.y = Mathf.clamp(moveTarget.y, edge, world.H * WorldData.TILE_SIZE - edge);
		if (!unit.flying) {
			Vec2 passable = RouteData.nearestPassable(moveTarget.x, moveTarget.y, Mathf.ceil(unit.sizet), unit.capability);
			if (passable == null) return false;
			moveTarget.set(passable);
		}
		if (Mathf.dst2(unit.targetX, unit.targetY, moveTarget.x, moveTarget.y) < 1f
				&& (unit.path != null || unit.pathed || Mathf.dst2(unit.x, unit.y, moveTarget.x, moveTarget.y) > 4f)) {
			return true;
		}
		synchronized (WorldData.moveunits) {
			unit.targetX = moveTarget.x;
			unit.targetY = moveTarget.y;
			unit.path = null;
			unit.pathIndex = 0;
			unit.pathed = false;
			if (!WorldData.moveunits.array.contains(unit)) WorldData.moveunits.add(unit);
		}
		return true;
	}

	private boolean valid(Unit unit) {
		if (WorldData.world == null || !WorldData.world.isValidCoord(tileX, tileY)) return false;
		if (!(WorldData.world.getENVBlock(tileX, tileY) instanceof Vein vein) || vein.item == null) return false;
		return !WorldData.world.hasBuilding(tileX, tileY) && unit.item.accepts(vein.item)
				&& unit.mineSpeed > 0f
				&& unit.mineRange >= 0f;
	}

	@Override
	public void reset() {
		super.reset();
		tileX = tileY = -1;
		moveToMine = false;
		moveTarget.setZero();
	}
}
