package caliniya.vergevoke.type.ai;

import caliniya.vergevoke.base.ecs.*;
import arc.util.pooling.Pool.Poolable;

public abstract class AI implements Poolable {

	/// 玩家是否已给该单位下过指令（主线程置位；置了就不自动认领建造计划——玩家指令优先）
	public boolean ordered;

	/** 涉及库存结算的 AI 在主线程执行。 */
	public boolean mainThread() {
		return false;
	}

	/// 每帧思考（默认 AI 线程，mainThread() 可改为主线程）；delta 为 60TPS 基准帧时间倍率
	public abstract void update(Unit u, float delta);

	/// 类型原型 → 运行实例（UnitType.create 用；原型本身保持无状态）
	public abstract AI copy();

	@Override
	public void reset() {
		ordered = false;
	}
}
