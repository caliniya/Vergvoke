package caliniya.vergevoke.type.ai;

import arc.func.*;
import arc.math.*;
import arc.math.geom.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.base.game.Entity;
import caliniya.vergevoke.game.*;
import caliniya.vergevoke.game.data.*;
import caliniya.vergevoke.type.ai.task.*;
import caliniya.vergevoke.type.type.*;
import caliniya.vergevoke.type.type.block.function.*;
import caliniya.vergevoke.world.*;
import caliniya.vergevoke.world.enverment.*;

@AIType
public class MinerAI extends AI {

	public int oreX = -1, oreY = -1;
	public boolean unloading, retreating;
	private float scan;
	private final Vec2 flee = new Vec2(), fallback = new Vec2();
	private int enemies;
	private final Vec2 dst = new Vec2();
	private Unit scanUnit;
	private float scanRadius;
	private final Cons<Unit> dangerUnitConsumer = this::dangerUnit;
	private final Cons<Building> dangerBuildingConsumer = this::dangerBuilding;

	@Override
	public boolean mainThread() {
		return true;
	}

	@Override
	public void update(Unit u, float dt) {
		World world = WorldData.world;
		if (ordered || world == null || u.type == null || u.health <= 0f || u.team == null || u.item == null) {
			return;
		}
		flee.setZero();
		fallback.setZero();
		enemies = 0;
		if (u.perception > 0f) {
			scanUnit = u;
			scanRadius = u.perception;
			EntityArs.Unit.intersect(u.x - u.perception, u.y - u.perception, u.perception * 2f, u.perception * 2f, dangerUnitConsumer);
			EntityArs.Building.intersect(u.x - u.perception, u.y - u.perception, u.perception * 2f, u.perception * 2f, dangerBuildingConsumer);
		}
		if (enemies > 0) {
			retreating = true;
			u.mineProgress = 0f;
			if (flee.len2() < 0.0001f) {
				flee.set(fallback);
			}
			if (flee.isZero()) {
				flee.set(1f, 0f);
			}
			flee.setLength(u.perception).add(u.x, u.y);
			move(u, flee.x, flee.y);
			return;
		}
		if (retreating) {
			retreating = false;
			stop(u);
			scan = 0f;
		}
		TeamData team = u.team.data();
		if (team == null || u.mineSpeed <= 0f) {
			return;
		}
		if (u.item.remaining() <= 0) {
			unloading = true;
		}
		if (unloading) {
			u.mineProgress = 0f;
			unload(u, team);
			return;
		}
		scan -= dt;
		if (!oreValid(u, oreX, oreY)) {
			oreX = oreY = -1;
		}
		if (scan <= 0f) {
			scan = 60f;
			choose(u, team);
		}
		if (oreX < 0) {
			if (u.item.total() > 0) {
				unloading = true;
				unload(u, team);
			} else {
				stop(u);
			}
			return;
		}
		if (!(u.currentTask instanceof MineTask) && !(u.pendingTask instanceof MineTask)) {
			MineTask task = AITaskPool.obtain(MineTask.class).setTarget(oreX, oreY, true);
			u.submitTask(task.ready());
		}
	}

	private void dangerUnit(Unit e) {
		danger(e);
	}

	private void dangerBuilding(Building e) {
		danger(e);
	}

	private void danger(Entity<?, ?> e) {
		Unit u = scanUnit;
		float radius = scanRadius;
		if (e.type == null || e.health <= 0f || e.team == null || e.team == u.team
				|| Mathf.dst2(u.x, u.y, e.x, e.y) > radius * radius) {
			return;
		}
		float angle = Angles.angle(e.x, e.y, u.x, u.y);
		float x = Mathf.cosDeg(angle), y = Mathf.sinDeg(angle);
		if (enemies++ == 0) {
			fallback.set(x, y);
		}
		flee.add(x, y);
	}

	private boolean oreValid(Unit u, int x, int y) {
		World w = WorldData.world;
		return w.isValidCoord(x, y) && !w.hasBuilding(x, y) && w.getENVBlock(x, y) instanceof Vein v
				&& v.item != null && u.item.accepts(v.item);
	}

	private boolean accepts(TeamData team, ItemType item) {
		for (Building b : team.storage) {
			if (b.team == team.team && b.type instanceof Container c && c.available(b)
					&& b.item.accepts(item) && b.item.remaining() > 0) {
				return true;
			}
		}
		return false;
	}

	private void choose(Unit u, TeamData team) {
		oreX = oreY = -1;
		int stock = Integer.MAX_VALUE;
		float distance = Float.MAX_VALUE;
		World w = WorldData.world;
		for (int y = 0; y < w.H; y++) {
			for (int x = 0; x < w.W; x++) {
				if (!oreValid(u, x, y)) {
					continue;
				}
				Vein vein = (Vein) w.getENVBlock(x, y);
				int count = team.stored(vein.item);
				float d = Mathf.dst2(u.x, u.y, (x + 0.5f) * WorldData.TILE_SIZE, (y + 0.5f) * WorldData.TILE_SIZE);
				if (count > stock || count == stock && d >= distance || !accepts(team, vein.item)) {
					continue;
				}
				if (!u.flying && RouteData.nearestPassable((x + 0.5f) * WorldData.TILE_SIZE,
						(y + 0.5f) * WorldData.TILE_SIZE, Mathf.ceil(u.sizet), u.capability) == null) {
					continue;
				}
				stock = count;
				distance = d;
				oreX = x;
				oreY = y;
			}
		}
	}

	private void unload(Unit u, TeamData team) {
		Building best = null;
		float distance = Float.MAX_VALUE;
		for (int i = 0; i < Contents.items.length; i++) {
			var item = Contents.items[i];
			if (u.item.getAmount(item) <= 0) {
				continue;
			}
			Building b = Container.find(u, item, true, Float.MAX_VALUE);
			if (b == null) {
				continue;
			}
			Container c = (Container) b.type;
			if (c.canTransfer(b, u)) {
				int moved = c.deposit(b, u, item, Integer.MAX_VALUE);
				team.stored.put(item, (int) Math.min(Integer.MAX_VALUE, (long) team.stored(item) + moved));
				team.storageUsed += moved;
			} else {
				float d = Mathf.dst2(u.x, u.y, b.x, b.y);
				if (d < distance) {
					distance = d;
					best = b;
				}
			}
		}
		if (u.item.total() == 0) {
			unloading = false;
			scan = 0f;
			stop(u);
		} else if (best != null) {
			move(u, best.x, best.y);
		} else {
			stop(u);
		}
	}

	private void move(Unit u, float x, float y) {
		World w = WorldData.world;
		float edge = WorldData.TILE_SIZE * 0.5f;
		dst.set(Mathf.clamp(x, edge, w.W * WorldData.TILE_SIZE - edge),
				Mathf.clamp(y, edge, w.H * WorldData.TILE_SIZE - edge));
		if (!u.flying) {
			if (!RouteData.nearestPassable(dst.x, dst.y, Mathf.ceil(u.sizet), u.capability, dst)) {
				stop(u);
				return;
			}
		}
		if (sameMoveTarget(u, dst.x, dst.y)) {
			return;
		}
		MoveTask task = AITaskPool.obtain(MoveTask.class)
				.setTarget(dst.x, dst.y, Angles.angle(u.x, u.y, dst.x, dst.y));
		u.submitTask(task.ready());
	}

	private boolean sameMoveTarget(Unit u, float x, float y) {
		if (u.pendingTask instanceof MoveTask task
				&& Mathf.dst2(task.targetX, task.targetY, x, y) < 1f) {
			return true;
		}
		return u.currentTask instanceof MoveTask task
				&& Mathf.dst2(task.targetX, task.targetY, x, y) < 1f;
	}

	private void stop(Unit u) {
		synchronized (WorldData.moveunits) {
			WorldData.moveunits.remove(u);
			u.targetX = u.x;
			u.targetY = u.y;
			u.speedX = u.speedY = 0f;
			u.path = null;
			u.pathed = false;
		}
	}

	@Override
	public AI copy() {
		return new MinerAI();
	}

	@Override
	public void reset() {
		super.reset();
		oreX = oreY = -1;
		unloading = retreating = false;
		scan = 0f;
		enemies = 0;
		flee.setZero();
		fallback.setZero();
		dst.setZero();
	}
}
