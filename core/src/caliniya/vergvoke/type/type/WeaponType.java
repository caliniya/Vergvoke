package caliniya.vergvoke.type.type;

import arc.*;
import arc.graphics.g2d.*;
import caliniya.vergvoke.base.api.*;
import caliniya.vergvoke.core.meta.stat.*;
import caliniya.vergvoke.core.meta.ui.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.type.*;

public class WeaponType implements Cloneable, DrawType<Weapon> {

    public String name;
    public TextureRegion region;

    // 基础属性
    public float range = 400f;
    public float rotateSpeed = 5f;
    public float reload = 60f;
    public float x = 0f, y = 0f;
    public float shootX = 0f, shootY = 0f;

    /**
     * 每发热量（向单位添加的热量；单位无过热机制时忽略）。
     */
    public float heatPerShot = 2f;

    // 镜像控制
    public boolean mirror = true;
    public boolean flipSprite = false;
    public boolean alternate = true;
    public int otherSide = -1;

    // 标记是否为生成的镜像副本
    public boolean isMirror = false;

    public BulletType bullet;

    public boolean rotate = true;
    public float shootCone = 2f;

    public WeaponType(String name) {
        this.name = name;
    }

    public void load(String UnitName) {
        String textureName = UnitName + "-" + this.name;
        region = Core.atlas.find(textureName, "air");
        if (bullet != null) {
            bullet.load();
        }
    }

    /**
     * 将同一武器的静态参数整理为一组；镜像组的射速按单管计算。
     */
    public void stats(StatStack stat, String unitName, boolean paired) {
        if (bullet == null) {
            return;
        }

        StatData group = StatData.with("", StatType.fight);
        group.group = true;
        StatData t = StatData.with("");
        t.icon = region;
        t.shouldRow = false;
        group.add(t);

        group
                .add(StatData.with(paired ? "x 2" : "").setLevel(1));

        group
                .add(StatData.with(Core.bundle.get("stat.fireRate") + ": " + (paired ? "2 x " : "") + (60f / reload) + Core.bundle.get("statUnit.shotsSecond")));

        group
                .add(StatData.with(Stat.damage, bullet.damage))
                .add(StatData.with(Stat.damageType.localizedName + ": " + bullet.damageType.localizedName));
        group
                .add(StatData.with(Stat.range, range))
                .add(StatData.with(Stat.bulletSpeed, bullet.speed * 60f / WorldData.TILE_SIZE));
        if (rotate) {
            group
                    .add(StatData.with(Stat.rotateSpeed, rotateSpeed * 60f));
        } else {
            group
                    .add(StatData.with(Stat.shootCone, shootCone));
        }
        if (heatPerShot > 0f) {
            group
                    .add(StatData.with(Stat.heatPerShot, heatPerShot));
        }

        if (paired) {
            group.add(StatData.with(Stat.alternateFire, alternate ? 1f : 0f));
        }

        if (bullet.damageType.knockback && bullet.knock > 0f) {
            group
                    .add(StatData.with(Stat.knockback, bullet.knock));
        }
        if (bullet.breakArmor) {
            group
                    .add(StatData.with(Pal.format(Pal.light, Stat.breakArmor.localizedName + "  ")).noRaw());
        }
        if (bullet.bypassArmor) {
            group
                    .add(StatData.with(Pal.format(Pal.light, Stat.bypassArmor.localizedName + "  ")).noRaw());
        }
        if (bullet.breakShield) {
            group
                    .add(StatData.with(Pal.format(Pal.light, Stat.breakArmor.localizedName + "  ")).noRaw());
        }
        if (bullet.bypassShield) {
            group
                    .add(StatData.with(Pal.format(Pal.light, Stat.bypassShield.localizedName + "  ")).noRaw());
        }
        stat.add(group);
    }

    // --- 目标查找 ---
    /**
     * 默认查找目标实现，使用武器射程进行索敌。 特殊武器（如导弹、激光）可覆写此方法实现自定义索敌逻辑。
     */
    public void findTarget(Weapon w, float wx, float wy) {
        w.target = null;
        // 因为lamba不可能会赋值出一个null，那么没有敌人的时候 下面这行代码实际上就会完全没有进行任何操作
        // byEdge：武器挂载点偏离单位中心（type.x/y），射程再只算到目标中心的话，
        // 单位明明站在射程内、武器却判定够不着，于是把目标丢掉——表现就是"有些敌人不打"。
        Entities.closestEnemy(w.owner.team, wx, wy, range, true, e -> w.target = e);
    }

    // --- 镜像 ---
    public void flip() {
        this.x *= -1;
        this.shootX *= -1;
        this.flipSprite = !this.flipSprite;
        this.isMirror = true;
    }

    public WeaponType copy() {
        try {
            return (WeaponType) super.clone();
        }
        catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    @Override
    public void draw(Weapon w) {
        float wRot = w.owner.rotation + w.rotation;
        Draw.rect(region, w.wx, w.wy, wRot);
    }

    @Override
    public void drawDebug(Weapon w) {
        Draw.color(Pal.light);
        Lines.circle(w.wx, w.wy, range);
    }
}
