package caliniya.vergevoke.type.def.comps;

import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.api.*;
import caliniya.vergevoke.base.game.Entity;
import caliniya.vergevoke.base.type.*;

/** 通用内部生产进度。数量上限、绑定关系和产物特化数据由实体类型自行管理。 */
@Component(name = "Production", index = 13, proc = "main")
public class ProductionComp {
	/** 要生产的实体类型；null 表示当前没有生产目标。 */
	public EntityType product = null;
	/** 生产速度，单位为实体/秒。 */
	public float productionSpeed = 0f;
	/** 当前生产周期进度，达到 1 时立即完成并生成实体。 */
	public float productionProgress;
	/// 当前是否可以生产,为真时会一直尝试生产
	public boolean canProduct = false;

	@Import
	public float x;

	@Import
	public float y;

	@Import
	public TeamType team;

	@Import
	public EntityData data;


	@Updata
	public void update(float delta) {
		if (product == null) return;
		if (canProduct) {
			productionProgress = Math.min(1f, productionProgress + productionSpeed * delta / 60f);
		}
		if (productionProgress >= 1f) {
			Entity<?, ?> entity = product.create(team, x, y);
			productionProgress = 0f;
			data.setInt(1, entity.id);
		}
	}
}
