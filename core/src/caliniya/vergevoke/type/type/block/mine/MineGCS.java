package caliniya.vergevoke.type.type.block.mine;

import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.base.game.*;
import caliniya.vergevoke.base.type.*;
import caliniya.vergevoke.type.type.*;
import caliniya.vergevoke.type.type.unit.*;

/// 采矿无人机基站(GCS表示地面站的意思)
public class MineGCS extends BuildingType {

	public FuncUAV UAV;
	public int maxUAV = 4;
	public float productionSpeed = 1f;

	public MineGCS(String name) {
		super(name);
	}

	@Override
	public Building create(TeamType team, int tx, int ty, int angle) {
		Building b = super.create(team, tx, ty, angle);
		b.product = UAV;
		b.productionSpeed = productionSpeed;
		return b;
	}

	@Override
	public void update(Building b, float dt) {
		if ((id = b.data.getInt(1, 0)) != 0) {
			Unit u = EntityArs.Unit.getByID(id);
			/// 一般来说不可能是null
			if (u == null) {
				return;
			}
			if (!b.entities.contains(entity -> entity.id == id)) {
				b.entities.add(u);
			}
			b.data.setInt(1, 0);
		}

		int alive = 0;
		for (int i = b.entities.size - 1; i >= 0; i--) {
			Entity<?, ?> child = b.entities.get(i);
			if (child == null || child.type == null || child.health <= 0f) {
				b.entities.remove(i);
			} else {
				alive++;
			}
		}
		b.canProduct = alive < maxUAV;
	}

	@Override
	public void remove(Entity<?, ?> entity) {
		if (entity instanceof Building b) {
			for (int i = b.entities.size - 1; i >= 0; i--) {
				Entity<?, ?> child = b.entities.get(i);
				if (child != null && child.type != null) {
					child.remove();
				}
			}
			b.entities.clear();
		}
		super.remove(entity);
	}
}
