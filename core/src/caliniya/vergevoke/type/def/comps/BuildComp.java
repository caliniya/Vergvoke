package caliniya.vergevoke.type.def.comps;

import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.game.data.*;
import caliniya.vergevoke.world.building.*;

/// 建造能力
@Component(name = "Build", index = 9)
public class BuildComp {

	/// 并非所有实体都有建造能力
	public boolean canBuild = true;

	/// 建造速度；辅助加成取所有参与单位此值之和
	public float buildSpeed = 1f;

	/// 消耗效率：>1 消耗更少物品（1 = 标准消耗）
	public float buildEfficiency = 1f;

	/// 建造半径
	public float buildRange = 7f * WorldData.TILE_SIZE;

	public void build(BuildPlan.Plan plan, float dt) {

	}
}
