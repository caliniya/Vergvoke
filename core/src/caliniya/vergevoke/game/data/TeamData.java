package caliniya.vergevoke.game.data;

import arc.func.*;
import arc.math.*;
import arc.struct.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.base.game.*;
import caliniya.vergevoke.base.type.*;
import caliniya.vergevoke.world.building.*;
import caliniya.vergevoke.type.type.*;

/** 简而言之就是阵营数据以及相关的工具 */
public class TeamData {

	public TeamType team;

	public BuildPlan plan;
	/** 已完工仓库及其总库存，每帧由 Teams 更新。 */
	public final Ar<Building> storage = new Ar<>();
	public final ObjectIntMap<ItemType> stored = new ObjectIntMap<>();
	public long storageCapacity, storageUsed;

	public int stored(ItemType item) {
		return stored.get(item, 0);
	}

	public TeamData(TeamType team) {
		this.team = team;
		plan = new BuildPlan(team);
	}

	/**
	 * 查找半径内属于本阵营的实体
	 *
	 * @param filter 额外过滤谓词
	 */
	public void find(float x, float y, float r, Boolf<Entity<?, ?>> filter, Cons<Entity<?, ?>> con) {
		intersect(x, y, r, filter, e -> {
			if (Mathf.dst2(e.x, e.y, x, y) <= r * r) {
				con.get(e);
			}
		});
	}

	/** 查找半径内属于本阵营的实体 */
	public void find(float x, float y, float r, Cons<Entity<?, ?>> con) {
		find(x, y, r, null, con);
	}

	/**
	 * 查询包围盒内属于本阵营的实体,单位先于建筑
	 *
	 * @param filter 额外过滤谓词
	 */
	public void intersect(float x, float y, float r, Boolf<Entity<?, ?>> filter, Cons<Entity<?, ?>> con) {
		Boolf<Entity<?, ?>> f = filter != null
				? e -> e.team == team && filter.get(e)
				: e -> e.team == team;
		EntityArs.Unit.intersect(x - r, y - r, r * 2, r * 2, f::get, con::get);
		EntityArs.Building.intersect(x - r, y - r, r * 2, r * 2, f::get, con::get);
	}
}
