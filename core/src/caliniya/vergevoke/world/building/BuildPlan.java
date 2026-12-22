package caliniya.vergevoke.world.building;

import arc.struct.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.base.type.*;
import caliniya.vergevoke.game.data.*;
import caliniya.vergevoke.type.type.*;

import java.util.*;

/// 适用于某个队伍的计划表
public class BuildPlan {

	public static final Object lock = new Object();

	public TeamType team;

	public Ar<Plan> plans;

	public Ar<Plan> freePlan;

	public BuildPlan(TeamType team) {
		this.team = team;
		plans = new Ar<>();
		freePlan = new Ar<>();
	}

	/** 预览和点击放置共用的合法性检查，坐标为瓦片锚点。 */
	public boolean canAdd(int x, int y, BuildingType type) {
		var world = WorldData.world;
		return type != null && type.buildable && world != null && world.isValidCoord(x, y)
				&& type.canPlace(x, y, 0) && !overlapsPlan(x, y, type);
	}

	/** 登记待建造项，不占用世界瓦片。 */
	public void add(int x, int y, BuildingType type) {
		if (!canAdd(x, y, type))
			return;

		plans.add(freePlan.isEmpty() ? new Plan(x, y, type) : freePlan.pop().set(x, y, type));
	}

	public void remove(Plan plan) {
		if (plans.remove(plan, true)) {
			freePlan.add(plan);
		}
	}

	/** 查找覆盖该瓦片的待建造项。 */
	public Plan planAt(int x, int y) {
		for (int i = 0; i < plans.size; i++) {
			Plan plan = plans.get(i);
			if (plan.build && plan.type != null && plan.occupies(x, y))
				return plan;
		}
		return null;
	}

//	/// 从一个实体查找最近的计划?
//	/// 或许我们应该从前往后判断
//	public void find(Cons<Entity<?, ?>> get) {
//		for (Plan plan : plans) {
//
//		}
//	}

	public boolean overlapsPlan(int x, int y, BuildingType type) {
		int[] offsets = type.shapeOffsets;
		if (offsets != null) {
			for (int i = 0; i < offsets.length; i += 2) {
				if (planAt(x + offsets[i], y + offsets[i + 1]) != null)
					return true;
			}
		} else {
			for (int dx = 0; dx < type.size; dx++) {
				for (int dy = 0; dy < type.size; dy++) {
					if (planAt(x + dx, y + dy) != null)
						return true;
				}
			}
		}
		return false;
	}


	public static class Plan {
		public int x;
		public int y;
		public BuildingType type;
		public boolean build = true;

		/// 对于拆除的目标
		public Building target = null;

		public Plan(int x, int y, BuildingType type) {
			this.x = x;
			this.y = y;
			this.type = type;
		}

		public Plan set(int x, int y, BuildingType type) {
			this.x = x;
			this.y = y;
			this.type = type;
			build = true;
			target = null;
			return this;
		}

		private boolean occupies(int tx, int ty) {
			int dx = tx - x, dy = ty - y;
			int[] offsets = type.shapeOffsets;
			if (offsets == null) {
				return dx >= 0 && dy >= 0 && dx < type.size && dy < type.size;
			}
			for (int i = 0; i < offsets.length; i += 2) {
				if (dx == offsets[i] && dy == offsets[i + 1])
					return true;
			}
			return false;
		}

		@Override
		public boolean equals(Object obj) {
			if (obj == this) return true;
			if (obj == null || obj.getClass() != this.getClass()) return false;
			var that = (Plan) obj;
			return this.x == that.x &&
					this.y == that.y &&
					Objects.equals(this.type, that.type);
		}

		@Override
		public int hashCode() {
			return Objects.hash(x, y, type);
		}

		@Override
		public String toString() {
			return "Plan[" +
					"x=" + x + ", " +
					"y=" + y + ", " +
					"type=" + type + ']';
		}


	}

}
