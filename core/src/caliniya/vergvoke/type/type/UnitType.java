package caliniya.vergvoke.type.type;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.pooling.*;
import caliniya.vergvoke.base.api.*;
import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.base.effect.*;
import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.content.*;
import caliniya.vergvoke.core.meta.stat.*;
import caliniya.vergvoke.core.meta.ui.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.type.*;
import caliniya.vergvoke.type.ability.*;
import caliniya.vergvoke.type.ai.*;
import caliniya.vergvoke.type.module.*;
import caliniya.vergvoke.ui.*;

@SuppressWarnings({"unused"})
public class UnitType extends ContentType implements EntityType, DrawType<Unit>, TechNodeContent {

    public float speedt = 60f, // 格每秒
            health = 100f,
            speed, // 像素每帧（load() 里由 speedt 换算出来）
            rotationSpeed = 1f // 旋转速度(单位帧每度);
            ;

    // 物理数据，若碰撞盒为空 则使用size进行填充
    public float[] hitbox = null;
    public float size = 100f;

    //单位的感知范围,这用于战争迷雾和ai的一些判定
    public float perception = 200f;
    public float perceptiont;

    /** 导航占用（格，保留小数）：hitbox（无则 size）的最大边 ÷ TILE_SIZE，load() 里算。导航时向上取整。 */
    public float sizet = 2f;

    /** 空军不受地面障碍限制。 */
    public boolean flying;

    /** 跨越能力，0 为普通地面单位，对应导航层。 */
    public int capability;

    // 所有物品共用的总载荷
    public int itemCap = 200;
    public float mineSpeed, mineRange = 3f * WorldData.TILE_SIZE;
    public boolean drawMineBeam = true;
    public float mineBeamWidth = 6f, mineBeamLayer = Layer.effectHigh;
    public Color mineColor = Color.valueOf("a8e4ff");
    public float liquidCap;
    public float powerCap;

    /// AI （null = 无 AI）：create 时 copy 成实例，挂到生成实体的 AIComp.ai 字段
	public AI ai;

    // 防护（类型默认，实例可覆盖）
    public float armorMax; // 护甲容量上限
    public float armorValue; // 护甲强度（固定减伤）

    /** 护甲对各类伤害的百分比抗性（0~1），索引 = DamageType.ordinal()。 */
    public float[] armorResist = new float[DamageType.values().length];

    // 能量回充速率（每秒，类型默认）
    public float energyRegen;
    public float energyMax;

    public Ar<Ability> abilities = new Ar<>();

    public Ar<WeaponType> weapons = new Ar<>();

    // 渲染资源
    public TextureRegion region, cell;

    public UnitType(String name) {
        super(name, CType.Unit);
    }

    /** 编辑与导航采用相同的体积和跨越层判定。 */
    public boolean canPlace(int x, int y) {
        return WorldData.world != null && WorldData.world.isValidCoord(x, y)
                && (flying || RouteData.canPass(x, y, Mathf.ceil(sizet), capability));
    }

    @Override
    public TechNodeContent[] requirements() {
        return requirements; // ContentType 里的前置字段（默认 null）
    }

    // 加载资源 (在 Assets 加载完成后调用)
    @Override
    public void load() {
        this.speed = (speedt * WorldData.TILE_SIZE) / 60f;
        // 导航占用：hitbox 优先（最大边按整格向上取整），无 hitbox 用 size
        float extent = size;
        if (hitbox != null && hitbox.length > 0) {
            extent = 0f;
            for (float v : hitbox) {
                extent = Math.max(extent, Math.abs(v));
            }
        }
        this.sizet = Math.max(1f, extent / WorldData.TILE_SIZE);
        this.perceptiont = Math.max(0f, perception / WorldData.TILE_SIZE);
        region = Core.atlas.find(name, "white");
        cell = Core.atlas.find(name + "-cell", "air");
        for (WeaponType weapon : weapons) {
            weapon.load(name);
        }
        // 基础
        stat.add(Stat.healthMax, health);
        stat.add(Stat.speed, speedt);
        stat.add(Stat.rotateSpeed, rotationSpeed);
        stat.add(Stat.energyMax, energyMax);
        stat.add(Stat.energyRegen, energyRegen);
        stat.add(Stat.perception, Math.max(0f, perception));
        stat.add(Stat.itemCapacity, Math.max(0, itemCap));
        // 防护
        stat.add(Stat.armorMax, armorMax);
        stat.add(Stat.armorValue, armorValue);
        for (DamageType t : DamageType.values()) {
            if (t.ordinal() < armorResist.length) {
                stat.add(
                        Core.bundle.format(
                                "stat.armorResist",
                                t.localizedName,
                                StatUnit.percent.format(armorResist[t.ordinal()])),
                        StatType.protect);
            }
        }
        abilities.each(e -> e.stats(stat));

        // 镜像副本与原武器合并展示。
        for (int i = 0; i < weapons.size; i++) {
            WeaponType w = weapons.get(i);
            int other = w.otherSide;
            WeaponType side = other >= 0 && other < weapons.size ? weapons.get(other) : null;
            boolean paired = side != null && side.otherSide == i && side.isMirror != w.isMirror;
            if (!paired || !w.isMirror) {
                w.stats(stat, name, paired);
            }
        }
    }

    /** {@link EntityType}：用本类型配置填充实体（生成工厂 create(type) 会调用）。 */
    @Override
    public Unit create(TeamType team, float x, float y) {

        Unit u = Pools.obtain(Unit.class, Unit::new);

        // Entity<?> 的 type 是捕获类型，这里经 raw 写入本类型
        u.type = this;
        u.maxHealth = health;
        u.health = health;
        u.armorMax = armorMax;
        u.armor = armorMax; // 满甲出生(armor 是运行态不序列化,读档也一律满甲)
        u.armorValue = armorValue;
        if (armorResist != null) {
            u.armorResist = armorResist.clone();
        }
        u.energyMax = energyMax;
        u.energy = energyMax;
        u.energyRegen = energyRegen;
        u.abilities.clear();
        for (Ability a : abilities) {
            u.addAbility(a.copy());
        }
        u.size = size;
        u.speedt = speedt;
        u.speed = speed;
        u.sizet = sizet;
        u.flying = flying;
        u.capability = Mathf.clamp(capability, 0, RouteData.MAX_CAPABILITY);
        u.perception = perception;
        u.perceptiont = perceptiont;
        u.mineSpeed = mineSpeed;
        u.mineRange = mineRange;
        u.mineProgress = 0f;
        u.mining = false;
        u.mineTime = 0f;
        u.mineItem = null;
        u.mineX = u.mineY = -1;
        u.targetX = x;
        u.targetY = y;
        u.speedX = u.speedY = 0f;
        u.path = null;
        u.pathIndex = 0;
        u.pathed = false;
        // AI 原型拷贝：对象池复用也每次重赋（上个实例可能还挂在旧计划上，不能串）
        u.ai = ai != null ? ai.copy() : null;
        // 物品模块：reset 会置空 item，这里重建并塞初始 100 Ge（建造消耗由 BuildAI 扣）
        if (u.item == null && itemCap > 0) {
            u.item = new ItemModule(itemCap);
            u.item.addItem(Items.Ge, 100);
        }
        u.team = team;
        u.x = x;
        u.y = y;
        u.id = Entities.assignID();
        // 运行时状态：对象池复用时不托底的话，上一个单位的残留会串到新单位身上
        // （这些字段在 StateComp 里只有声明初始化，而复用是不跑构造的）
        u.isSelected = false;
        // 单位级索敌半径默认取武器最大射程（无武器回落默认 400f）
        float maxRange = 0f;
        for (WeaponType wt : weapons) {
            maxRange = Math.max(maxRange, wt.range);
        }
        if (maxRange > 0f) {
            u.range = maxRange;
        }
        if (weapons != null) {
            if (u.weapons == null) {
                u.weapons = new Ar<>();
            } else {
                u.weapons.clear();
            }
            for (WeaponType wt : weapons) {
                u.weapons.add(new Weapon(wt, u));
            }
        }
        EntityArs.Unit.add(u);
        return u;
    }

    /** {@link EntityType}：类型级每帧钩子（委托 {@link #update(Unit, float)}）。 */
    @Override
    public void update(Entity<?, ?> entity, float dt) {
        if (entity instanceof Unit u) {
            update(u, dt);
        }
    }

    /** {@link EntityType}：类型级绘制（委托 {@link #draw(Unit)}）。 */
    @Override
    public void draw(Entity<?, ?> entity) {
        if (entity instanceof Unit u) {
            draw(u);
        }
    }

    @Override
    public void draw(Unit u) {
        if (u.isSelected) {
            Draw.color(Color.green);
            Lines.stroke(2f);
            Lines.circle(u.x, u.y, u.size + 4);
            Draw.color();
        }

        // 绘制资源在类型上，实体不持有 region/cell
        Draw.rect(region, u.x, u.y, u.rotation);
        if (cell != null) {
            Draw.rect(cell, u.x, u.y, u.rotation);
        }

        if (u.weapons != null) {
            for (Weapon weapon : u.weapons) {
                weapon.type.draw(weapon);
            }
        }
        Draw.color();
    }

    /** 独立提交光束，单位不在视野内时仍可看见矿点一端。 */
    public void drawMining(Unit u) {
        if (!drawMineBeam || !u.mining || u.health <= 0f || mineBeamWidth <= 0f || WorldData.world == null
                || !WorldData.world.isValidCoord(u.mineX, u.mineY)) return;
        float tx = (u.mineX + 0.5f) * WorldData.TILE_SIZE, ty = (u.mineY + 0.5f) * WorldData.TILE_SIZE;
        float angle = Angles.angle(u.x, u.y, tx, ty);
        float offset = Math.min(u.size * 0.35f, Mathf.dst(u.x, u.y, tx, ty) * 0.5f);
        float z = Draw.z();
        Draw.z(mineBeamLayer);
        Fx.mineBeam(u.x + Angles.trnsx(angle, offset), u.y + Angles.trnsy(angle, offset),
                tx, ty, u.mineTime, mineBeamWidth, mineColor);
        Draw.z(z);
    }

    /**
     * 绘制单位血条（默认样式）：单位右边缘垂直条， **固定分段 + 段内独立填充**。
     *
     * <p>
     * 1. 固定分段：总容量 = 核心Max + 护甲Max + 护盾原始Max， 各段宽 = 条长 × 该层Max/总容量（段位置固定，互不影响）；
     *
     * <p>
     * 2. 段内独立渲染：每段从左到右按「当前 / 该层最大」填充， 左侧固定、右侧随当前值缩；
     *
     * <p>
     * 3. 护盾段比例用等效容量：比例 = 当前/最大（接近线性）。 子类可覆写此方法定制血条。
     */
    public void drawHealthBar(Unit u) {

        float coreMax = Math.max(0f, u.maxHealth);
        float core = Math.max(0f, u.health);
        float armorMax = Math.max(0f, u.armorMax);
        float armor = Math.max(0f, u.armor);
        // 护盾段 = 所有护盾能力容量之和（单体护盾 + 力场等）
        float shieldMax = Math.max(0f, u.totalShieldMax());
        float shieldCur = Math.max(0f, u.totalShield());

        float totalMax = coreMax + armorMax + shieldMax;
        if (totalMax <= 0f) {
            return;
        }

        float barLen = u.size * 1.5f;
        float barW = 8f;
        // 以单位中心为原点：血条贴右边缘（半径 0.5×size），垂直居中于单位中心
        float startX = u.x + u.size * 0.5f;
        float startY = u.y - u.size * 0.75f; // 下端 -0.75×size，上端 +0.75×size（对称）

        // 底色
        Draw.color(Color.darkGray);
        Fill.rect(startX + barW / 2f, startY + barLen / 2f, barW, barLen);

        // 固定分段
        float coreSeg = barLen * coreMax / totalMax;
        float armorSeg = barLen * armorMax / totalMax;
        float shieldSeg = barLen * shieldMax / totalMax;

        // 核心段（最下，红）
        if (coreSeg > 0f && core > 0f) {
            float h = coreSeg * (core / coreMax);
            Draw.color(Color.scarlet);
            Fill.rect(startX + barW / 2f, startY + h / 2f, barW, h);
        }

        // 护甲段（中，白）
        if (armorSeg > 0f && armor > 0f) {
            float h = armorSeg * (armor / armorMax);
            Draw.color(Color.lightGray);
            Fill.rect(startX + barW / 2f, startY + coreSeg + h / 2f, barW, h);
        }

        // 护盾段（最上，蓝）：等效容量比例（= 当前/最大，线性）
        if (shieldSeg > 0f && shieldCur > 0f) {
            float h = shieldSeg * (shieldCur / shieldMax);
            Draw.color(Color.sky);
            Fill.rect(startX + barW / 2f, startY + coreSeg + armorSeg + h / 2f, barW, h);
        }

        // --- 能量条 + 热量条（血条右侧副条，从下往上填充）---
        float gap = -1f; // 条间距
        float energyW = 5f; // 能量条宽度
        float heatW = 3f; // 热量条宽度
        float energyX = startX + barW + gap; // 能量条左缘

        if (u.energyMax > 0f) {
            float energy = Math.max(0f, u.energy);
            float energyH = barLen * Math.min(1f, energy / u.energyMax);

            // 底色（空条，让玩家知道有这个槽位）
            Draw.color(Color.darkGray);
            Fill.rect(energyX + energyW / 2f, startY + barLen / 2f, energyW, barLen);
            // 金色填充，从下往上
            if (energyH > 0f) {
                Draw.color(Pal.light);
                Fill.rect(energyX + energyW / 2f, startY + energyH / 2f, energyW, energyH);
            }
        }

        // 热量条：仅有过热机制（heatable 且上限 > 0）的单位显示，位于能量条右侧
        if (u.heatable && u.heatMax > 0f) {
            float heatX = u.energyMax > 0f ? energyX + energyW + gap : energyX;
            float heatH = barLen * Math.min(1f, Math.max(0f, u.heat) / u.heatMax);

            Draw.color(Color.darkGray);
            Fill.rect(heatX + heatW / 2f, startY + barLen / 2f, heatW, barLen);
            if (heatH > 0f) {
                Draw.color(Color.orange);
                Fill.rect(heatX + heatW / 2f, startY + heatH / 2f, heatW, heatH);
            }
        }

        Draw.color();
    }

    @Override
    public void drawDebug(Unit u) {

        Draw.color(Color.yellow);
        Lines.stroke(2f);

        if (u.hitboxData != null) {
            for (int i = 0; i < u.hitboxData.length; i += 3) {
                float cx = u.hitboxData[i];
                float cy = u.hitboxData[i + 1];
                float s = u.hitboxData[i + 2];
                Lines.rect(cx - s / 2f, cy - s / 2f, s, s);
            }
        }

        // 绘制计算出的外接圆 (新增，用于验证 size 计算是否正确)
        Draw.color(Color.sky);
        float radius = u.size / 2f;
        Lines.circle(u.x, u.y, radius);
        Draw.color(Color.yellow); // 还原颜色

        if (Math.abs(u.speedX) > 0.001f || Math.abs(u.speedY) > 0.001f) {
            Draw.color(Color.magenta);
            float scale = 20f;
            Lines.line(u.x, u.y, u.x + u.speedX * scale, u.y + u.speedY * scale);
            Fonts.def.draw(Strings.format(u.speedX + " " + u.speedY), u.x, u.y + size + 8f, Align.center);
        }

        if (u.targetX != 0 || u.targetY != 0) {
            Draw.color(Color.orange);
            Lines.line(u.x, u.y, u.targetX, u.targetY);
            float s = 8f;
            Lines.line(u.targetX - s, u.targetY - s, u.targetX + s, u.targetY + s);
            Lines.line(u.targetX - s, u.targetY + s, u.targetX + s, u.targetY - s);
        }
        // 战斗目标（TargetComp）
        if (u.target != null) {
            Draw.color(Color.scarlet);
            Lines.line(u.x, u.y, u.target.x, u.target.y);
            Lines.circle(u.target.x, u.target.y, 6f);
        }
        if (u.path != null && !u.path.isEmpty()) {
            Draw.color(Color.cyan);

            float lastX = u.x;
            float lastY = u.y;

            for (int i = u.pathIndex; i < u.path.size; i++) {
                Point2 p = u.path.get(i);
                float wx = p.x * WorldData.TILE_SIZE + WorldData.TILE_SIZE / 2f;
                float wy = p.y * WorldData.TILE_SIZE + WorldData.TILE_SIZE / 2f;

                Lines.line(lastX, lastY, wx, wy);
                Fill.square(wx, wy, 3f);
                lastX = wx;
                lastY = wy;
            }
        }

        for (Weapon weapon : u.weapons) {
            weapon.type.drawDebug(weapon);
        }
        Draw.color();
    }

    public void update(Unit u, float dt) {
        // 实体侧逻辑跑完后的类型级钩子；默认空
    }

    public void addWeapons(WeaponType... newWeapons) {
        for (WeaponType weapon : newWeapons) {
            // 添加主武器
            weapon.isMirror = false;
            weapons.add(weapon);

            // 处理镜像
            if (weapon.mirror) {
                WeaponType copy = weapon.copy();
                copy.flip();
                weapon.otherSide = weapons.size;
                copy.otherSide = weapons.size - 1;

                weapons.add(copy);
            }
        }
    }

    /**
     * 摧毁单位：把所有还握着它的地方逐一摘掉 → 回收 ID → 回池。
     *
     * <p>
     * 顺序不能反过来——回池后的对象立刻会被下一个 {@link #create} 复用，
     * 任何残留引用都会变成"操作到别人身上"的野指针（选中态尤其危险：会对着别人下命令）。
     *
     * <p>
     * 只在主线程执行（伤害结算可能在后台线程，但那里只登记不销毁，
     * 由 {@code GameProcess} 统一调到这里）。摸 {@code moveunits} 必须持它原有的那把锁
     * （RouteSystem / Input 在各自线程里共用）；{@code EntityArs} 自带读写锁，不用额外加。
     */
    @Override
    public void remove(Entity<?, ?> entity) {
        if (!(entity instanceof Unit u)) {
            return;
        }
        // 双重击杀防护：同一单位会同时出现在 deadUnits 与 freshKilled 里。
        // 回池时 reset() 已把 type 置空，第二次进来据此跳过，否则会对同一个对象 free 两次。
        if (u.type == null) {
            return;
        }

        // 选中态（UI / 指挥会持续按它下命令）
        CommandData.checkedUnits.remove(u, true);

        // 寻路队列：RouteSystem 与 Input 都在各自的线程里持这把锁操作它
        if (WorldData.moveunits != null) {
            synchronized (WorldData.moveunits) {
                WorldData.moveunits.remove(u);
            }
        }

        EntityArs.Unit.remove(u);
        u.id = Entities.freeID(u.id);
        Pools.free(u);
    }
}
