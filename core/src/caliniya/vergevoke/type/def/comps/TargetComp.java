package caliniya.vergevoke.type.def.comps;

import arc.func.*;
import arc.math.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.base.game.Entity;
import caliniya.vergevoke.base.type.*;

/** 索敌组件：持有并维护单位级战斗目标。update 随主线程实体更新驱动。 */
@Component(index = 4, name = "target")
public class TargetComp {

	public Entity<?, ?> target;

	/** 指向目标的绝对角度（度），固定武器开火的 shootCone 判定用。 */
	public float angleToTarget;

	/** 索敌半径（像素）。 */
	public float range = 400f;

	/** 周期性重索敌间隔（tick）。目标失效时无论如何都会立即重搜；<=0 表示仅在失效时重搜。 */
	public float retargetInterval = 60f;

	/** 重索敌计时器。 */
	public float retargetTimer;

	/** 目标过滤器，null 表示不过滤。 */
	public Boolf<Entity<?, ?>> filter;
	private float queryX, queryY, queryRadius2;
	private TeamType queryTeam;
	private Entity<?, ?> queryResult;
	private float queryMinDst2;
	private final Cons<Unit> unitQuery = this::checkUnit;
	private final Cons<Building> buildingQuery = this::checkBuilding;

	@Import
	public float x;
	@Import
	public float y;
	@Import
	public TeamType team;

	@Updata
	public void update(float delta) {
		retargetTimer -= delta;
		if (!targetValid(x, y) || (retargetInterval > 0f && retargetTimer <= 0f)) {
			if (retargetInterval > 0f) {
				retargetTimer = retargetInterval;
			}
			findTarget(x, y, team);
		}
		updateAngle(x, y);
	}

	/**
	 * 目标是否仍然有效：存在、存活、且在索敌半径内。
	 *
	 * <p>
	 * 射程算到目标边缘（{@code dst2Surface}）：按中心算的话，3×3 建筑的半边长 48 像素
	 * 全是"够不着"的死区，单位贴着墙站也不会开火。
	 */
	public boolean targetValid(float x, float y) {
		return target != null
				&& target.health > 0
				&& target.dst2Surface(x, y) <= range * range;
	}

	/** 默认索敌：范围内最近的敌人（不同阵营即敌人），可带过滤器。 特殊索敌策略（如优先脆皮、仅对空）可在调用侧提供 {@link #filter} 或整体替换本方法。 */
	public void findTarget(float x, float y, TeamType team) {
		if (team == null) {
			return;
		}
		queryX = x;
		queryY = y;
		queryTeam = team;
		queryRadius2 = range * range;
		queryMinDst2 = queryRadius2;
		queryResult = null;
		float r = Math.max(0f, range);
		EntityArs.Unit.intersect(x - r, y - r, r * 2f, r * 2f, unitQuery);
		EntityArs.Building.intersect(x - r, y - r, r * 2f, r * 2f, buildingQuery);
		target = queryResult;
	}

	private void checkUnit(Unit entity) {
		check(entity);
	}

	private void checkBuilding(Building entity) {
		check(entity);
	}

	private void check(Entity<?, ?> entity) {
		if (entity == null || entity.team == queryTeam || entity.health <= 0f
				|| (filter != null && !filter.get(entity))) return;
		float distance = entity.dst2Surface(queryX, queryY);
		if (distance <= queryRadius2 && distance < queryMinDst2) {
			queryMinDst2 = distance;
			queryResult = entity;
		}
	}

	/** 刷新指向目标的绝对角度（目标会移动，需每帧调用）。 */
	public void updateAngle(float x, float y) {
		if (target != null) {
			angleToTarget = Angles.angle(x, y, target.x, target.y);
		}
	}

}
