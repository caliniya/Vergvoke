package caliniya.vergvoke.type.ai;

import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.world.building.*;

public class BuildAI extends AI {

	//public boolean


	@Override
	public void update(Entity<?, ?> e, float dt) {

		BuildPlan.Plan plan = null;

		if (!e.teamData.plan.plans.isEmpty()) {
			for (BuildPlan.Plan p : e.teamData.plan.plans) {
				//如果感知范围内没有敌人那么就可以去
				if (Entities.closestEnemy(e.team, p.x, p.y, e.perception) == null) {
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
