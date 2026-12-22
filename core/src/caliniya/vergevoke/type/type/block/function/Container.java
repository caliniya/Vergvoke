package caliniya.vergevoke.type.type.block.function;

import arc.*;
import arc.graphics.g2d.*;
import arc.math.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.game.data.*;
import caliniya.vergevoke.type.module.*;
import caliniya.vergevoke.type.type.*;

/** 独立仓库；存取由主线程结算，查询不会预占库存。 */
public class Container extends BuildingType {

	public float transferRange = WorldData.TILE_SIZE;

	public Container(String name) {
		super(name);
		category = BlockCategory.logistics;
		capacity = 1000;
	}

	@Override
	public void load() {
		super.load();
		if (!Core.atlas.has(name)) {
			region = new TextureRegion(region);
			region.scale = psize() / region.width;
		}
	}

	public boolean available(Building b) {
		return b != null && b.type == this && b.health > 0f && b.finished && b.item != null
				&& EntityArs.Building.getByID(b.id) == b;
	}

	/** 距离按实际占位边缘计算，地面单位不用走进建筑。 */
	public boolean canTransfer(Building b, Unit u) {
		return available(b) && u != null && u.type != null && u.health > 0f && u.item != null
				&& u.team != null && u.team == b.team && EntityArs.Unit.getByID(u.id) == u
				&& dist2(b, u.x, u.y) <= Mathf.sqr(u.buildRange + u.hitboxSize() / 2f);
	}

	/** 单位卸货到仓库，返回实际转移数量。 */
	public int deposit(Building b, Unit u, ItemType type, int amount) {
		return canTransfer(b, u) ? u.item.transfer(b.item, type, amount) : 0;
	}

	/** 单位从仓库取货，返回实际转移数量。 */
	public int withdraw(Building b, Unit u, ItemType type, int amount) {
		return canTransfer(b, u) ? b.item.transfer(u.item, type, amount) : 0;
	}

	/** 查找范围内可卸货或取货的最近友军仓库；到达后仍需复核并结算。 */
	public static Building find(Unit u, ItemType type, boolean deposit, float range) {
		if (u == null || u.type == null || u.health <= 0f || u.team == null || u.item == null || type == null || range < 0f) {
			return null;
		}
		Building[] best = {null};
		float[] distance = {range * range};
		EntityArs.Building.each(b -> {
			if (!(b.type instanceof Container c) || !c.available(b) || b.team != u.team) {
				return;
			}
			ItemModule src = deposit ? u.item : b.item, dst = deposit ? b.item : u.item;
			if (src.getAmount(type) <= 0 || !dst.accepts(type) || dst.remaining() <= 0) {
				return;
			}
			float d = dist2(b, u.x, u.y);
			if (d <= distance[0]) {
				best[0] = b;
				distance[0] = d;
			}
		});
		return best[0];
	}

	private static float dist2(Building b, float x, float y) {
		float ts = WorldData.TILE_SIZE;
		if (b.shapeOffsets == null) {
			return Mathf.dst2(x, y, Mathf.clamp(x, b.tx * ts, (b.tx + b.tileSize) * ts),
					Mathf.clamp(y, b.ty * ts, (b.ty + b.tileSize) * ts));
		}
		float dist = Float.MAX_VALUE;
		for (int i = 0; i < b.shapeOffsets.length; i += 2) {
			float tx = (b.tx + b.shapeOffsets[i]) * ts, ty = (b.ty + b.shapeOffsets[i + 1]) * ts;
			dist = Math.min(dist, Mathf.dst2(x, y, Mathf.clamp(x, tx, tx + ts), Mathf.clamp(y, ty, ty + ts)));
		}
		return dist;
	}
}
