package caliniya.vergvoke.type.type.unit;

import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.type.ai.*;
import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.game.*;

public class MineUAV extends UnitType {
	public MineUAV(String name) {
		super(name);
		flying = true;
		mineSpeed = 1f;
		ai = new MinerAI();
	}

	@Override
	public Unit create(TeamType team, float x, float y) {
		Unit u = super.create(team, x, y);
		if (u.item != null) for (var item : Contents.items) {
			u.item.removeItem(item, Integer.MAX_VALUE);
		}
		return u;
	}
}
