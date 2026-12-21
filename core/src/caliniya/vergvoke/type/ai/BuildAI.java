package caliniya.vergvoke.type.ai;

import caliniya.vergvoke.base.ecs.*;

@caliniya.vergvoke.annotation.Annotations.AITyoe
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
