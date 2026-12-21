package caliniya.vergvoke.type.def.comps;

import caliniya.vergvoke.annotation.Annotations.Component;
import caliniya.vergvoke.annotation.Annotations.Updata;
import caliniya.vergvoke.base.api.EntityType;
import caliniya.vergvoke.base.game.Entity;
import caliniya.vergvoke.base.type.TeamType;

/** 通用内部生产进度。数量上限、绑定关系和产物特化数据由实体类型自行管理。 */
@Component(name = "Production", index = 13, proc = "main")
public class ProductionComp {
    /** 要生产的实体类型；null 表示当前没有生产目标。 */
    public EntityType product;
    /** 生产速度，单位为实体/秒。 */
    public float productionSpeed;
    /** 当前生产进度，单位为实体数量。 */
    public float productionProgress;

    @Updata
    public void update(float delta) {
        if (product != null && productionSpeed > 0f) {
            productionProgress += productionSpeed * delta / 60f;
        }
    }

    /** 取出一个已完成的生产额度。 */
    public boolean consume() {
        if (productionProgress < 1f) return false;
        productionProgress -= 1f;
        return true;
    }

    /** 消耗一个完整生产额度并创建目标实体；绑定和数量限制由调用方负责。 */
    public Entity<?, ?> produce(TeamType team, float x, float y) {
        if (product == null || !consume()) return null;
        return product.create(team, x, y);
    }
}
