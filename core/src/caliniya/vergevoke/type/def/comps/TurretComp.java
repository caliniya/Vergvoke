package caliniya.vergevoke.type.def.comps;

import arc.math.*;
import arc.struct.*;
import arc.util.io.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.game.Entity;
import caliniya.vergevoke.base.type.*;
import caliniya.vergevoke.game.*;
import caliniya.vergevoke.type.*;
import caliniya.vergevoke.type.type.*;

/**
 * 炮塔组件：自带索敌（Mindustry 式）
 *
 * <p>
 * 每帧廉价校验目标是否仍有效，按计时器重新索敌：有目标用 {@code newTargetInterval}， 无目标用 {@code targetInterval}。不再依赖单位级目标组件。
 *
 * <p>
 * {@code self} 指向宿主实体：组件被拍平后源码里拿不到 this-as-Entity， 而开火给子弹记击杀归属需要实体引用，工厂里赋
 * {@code b.self = b}。
 */
@Component(index = 6, name = "Turret")
public class TurretComp {

	/** 宿主实体（工厂里赋 b.self = b）。 */
	public Entity<?, ?> self;

	/** 装填进度。 */
	public float reload;

	public float reloadTime = 10f;
	public float rotateSpeed = 500f;
	public BulletType bullet;

	public Ar<Bullet> bullets;

	/** 当前锁定目标（瞬时状态，不入存档）。 */
	public Entity<?, ?> target;

	/** 索敌/开火半径。 */
	public float range = 400f;

	/** 距离下次重索敌的秒数。 */
	public float targetTimer = 0f;
	/** 无目标时的重索敌间隔（秒）。 */
	public float targetInterval = 0.5f;
	/** 已有目标时的重索敌间隔（秒）。 */
	public float newTargetInterval = 1f;

	@Import
	public float rotation; // Entity 基类
	@Import
	public float x; // Entity 基类
	@Import
	public float y; // Entity 基类
	@Import
	public TeamType team; // Entity 基类

	@Updata
	public void update(float delta) {
		if (!validateTarget()) {
			target = null;
		}

		float interval = target != null ? newTargetInterval : targetInterval;
		targetTimer += delta;
		if (targetTimer >= interval) {
			targetTimer %= interval;
			findTarget();
		}

		if (target == null) {
			return; // 没目标不转不装填
		}
		float targetAngle = Angles.angle(x, y, target.x, target.y);
		rotation = Angles.moveToward(rotation, targetAngle, rotateSpeed * delta);
		reload += delta;
		if (reload >= reloadTime && Angles.angleDist(rotation, targetAngle) < 5f) {
			shoot(rotation);
			reload = 0f;
		}
	}

	/** 目标是否仍有效：存在、存活、非同队、在射程内（按目标边缘判定）。 */
	public boolean validateTarget() {
		return target != null
				&& target.health > 0f
				&& target.team != team
				&& target.dst2Surface(x, y) <= range * range;
	}

	/** 在射程内找最近的敌人。 */
	protected void findTarget() {
		target = Entities.closestEnemy(team, x, y, range, true);
	}

	private void shoot(float angle) {
		if (bullet != null) {
			Bullet.create(bullet, self, x, y, angle, 0f, 0f);
			bullet.shootEffect.at(x, y, angle, bullet.frontColor);
		}
	}

	/** 存档写：炮塔只要状态量（配置 reloadTime/rotateSpeed/bullet 由 {@code type} 重建）。 */
	@Write
	public void write(Writes w) {
		w.f(rotation);
		w.f(reload);
	}

	@Read
	public void read(Reads r) {
		rotation = r.f();
		reload = r.f();
	}
}
