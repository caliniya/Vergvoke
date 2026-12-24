package caliniya.vergevoke.type.def.comps;

import arc.struct.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.type.*;

/**
 * 战斗：武器组、开火开关。
 *
 * <p>每把武器自己索敌与锁定（见 {@code Weapon#update}），不再维护单位级目标。
 */
@Component(name = "Weapon", index = 5, proc = "main")
public class WeaponComp {

	public Ar<Weapon> weapons;

	public boolean canShoot = true;

	/** 主线程驱动武器：各自索敌 → 冷却 / 转向 / 开火。 */
	public void updateWeapons(float delta) {
		if (weapons == null) {
			return;
		}
		for (int i = 0; i < weapons.size; i++) {
			Weapon w = weapons.get(i);
			if (w != null) {
				w.update(delta, canShoot);
			}
		}
	}

	@Updata
	public void update(float delta) {
		// 武器逻辑由系统/实体侧显式调用 updateWeapons，这里不重复跑
	}
}
