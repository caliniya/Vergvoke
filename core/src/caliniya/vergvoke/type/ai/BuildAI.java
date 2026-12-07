package caliniya.vergvoke.type.ai;

import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.world.building.*;

public class BuildAI extends AI {

	//public boolean


	@Override
	public void update(Unit u, float dt) {

		BuildPlan.Plan plan = null;

		if (!u.teamData.plan.plans.isEmpty()) {
			for (BuildPlan.Plan p : u.teamData.plan.plans) {
				//如果感知范围内没有敌人那么就可以去
				if (Entities.closestEnemy(u.team, p.x, p.y, u.type.perception) == null) {
					plan = p;
					break;
				}
			}
		}

		if (plan == null) return;
		plan.build = true;


	}

	@Override
	public AI copy() {
		return new BuildAI();
	}
}
