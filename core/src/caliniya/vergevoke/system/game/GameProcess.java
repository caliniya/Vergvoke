package caliniya.vergevoke.system.game;

import arc.struct.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.base.game.Entity;
import caliniya.vergevoke.game.*;
import caliniya.vergevoke.type.ai.task.*;

// 在这里进行主线程游戏内容的更新
@SystemDef(name = "GameProcess", thread = "main", index = 5)
public class GameProcess extends caliniya.vergevoke.system.System<GameProcess> {

	/** 全局实例（由 Data.loadSystems() 创建）。 */
	public static GameProcess it;

	public Ar<Unit> deadUnits;
	public Ar<Building> deadBuildings;
	/** 待销毁实体（伤害结算可能在后台线程登记，真正的销毁只在这里做）。 */
	public Ar<Entity<?, ?>> freshKilled;
	/** 位置变化的单位列表，跨帧复用，避免每帧分配数组。 */
	private final Ar<Unit> moved = new Ar<>(false, 64);

	@Override
	public GameProcess init() {
		index = 5;
		deadUnits = new Ar<>();
		deadBuildings = new Ar<>();
		freshKilled = new Ar<>();
		return super.init(false);
	}

	@Override
	public void update(float delta) {

		// 先处理刚判死的实体（延迟最小化，防止血量变负才死）。
		// 这是**唯一的销毁出口**：伤害结算可能在 BulletProcess 线程发生，那里只登记不销毁，
		// 注销容器 / 回收 ID / 回池一律在这里（主线程）做。
		Entities.drainDead(freshKilled);
		for (Entity<?, ?> e : freshKilled) {
			e.kill();
		}
		freshKilled.clear();
		Teams.update();

		// 读锁遍历执行逻辑（update 只更新位置字段，不写四叉树，避免读锁内写锁死锁）
		moved.clear();
		EntityArs.Unit.each(
				u -> {
					if (u == null) {
						return;
					}
					if (u.health <= 0) {
						deadUnits.add(u);
					} else {
						u.mining = false;
						// 新目标就绪后立即放弃当前目标并切换。
						AITask next = u.pollTask();
						if (next != null) {
							if (u.currentTask instanceof FireTask fire) fire.clearCommand(u);
							if (u.currentTask != null) AITaskPool.free(u.currentTask);
							u.currentTask = next;
						}
						if (u.currentTask != null) {
							u.currentTask.run(u, delta);
							if (u.currentTask.finished) {
								if (u.currentTask instanceof FireTask fire) fire.clearCommand(u);
								AITaskPool.free(u.currentTask);
								u.currentTask = null;
							}
						}
						if (u.ai != null && u.ai.mainThread()) u.ai.update(u, delta);
						u.update(delta);
						u.canShoot = true;
						u.updateWeapons(delta);
						if (u.velocityDirty) {
							moved.add(u);
						}
					}
				});
		// 对位置变化的单位逐个短暂写锁更新四叉树（写锁不长时间持有，读方几乎不阻塞）
		for (Unit u : moved) {
			EntityArs.Unit.move(u, u.x, u.y);
			u.velocityDirty = false;
		}
		for (Unit u : deadUnits) {
			u.kill();
		}
		deadUnits.clear();

		EntityArs.Building.each(
				b -> {
					if (b == null) {
						return;
					}
					if (b.health <= 0) {
						deadBuildings.add(b);
					} else {
						b.update(delta);
						// 类型级钩子（BuildingType.update，给非炮塔的自有行为留入口）
						if (b.type != null) {
							b.type.update(b, delta);
						}
					}
				});
		for (Building b : deadBuildings) {
			b.kill();
		}
		deadBuildings.clear();
	}

}
