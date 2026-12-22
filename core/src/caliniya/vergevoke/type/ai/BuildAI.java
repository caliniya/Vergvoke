package caliniya.vergevoke.type.ai;

import caliniya.vergevoke.base.ecs.*;

@caliniya.vergevoke.annotation.Annotations.AIType
public class BuildAI extends AI {

	//public boolean
	@Override
	public void update(Unit u, float dt) {
	}

	@Override
	public AI copy() {
		return new BuildAI();
	}
}
