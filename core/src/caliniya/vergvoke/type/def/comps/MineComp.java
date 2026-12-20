package caliniya.vergvoke.type.def.comps;

import arc.math.*;
import arc.util.io.*;
import caliniya.vergvoke.annotation.Annotations.*;
import caliniya.vergvoke.annotation.Annotations.Component;
import caliniya.vergvoke.annotation.Annotations.Import;
import caliniya.vergvoke.annotation.Annotations.Read;
import caliniya.vergvoke.annotation.Annotations.Write;
import caliniya.vergvoke.content.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.type.module.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.world.*;
import caliniya.vergvoke.world.enverment.*;

/** 采矿由主线程调用，速度单位为物品/秒，距离单位为像素。 */
@Component(name = "Mine", index = 11)
public class MineComp {

    public float mineSpeed, mineRange = 320f;
    public float mineProgress;
    public boolean mining;
    public float mineTime;
    public int mineX = -1, mineY = -1;
    public ItemType mineItem;
    @Import
    public float x;
    @Import
    public float y;
    @Import
    public ItemModule item;

    /** 尝试开采指定矿格，返回实际进入背包的数量。 */
    public int tryMine(int tx, int ty, float dt) {
        mining = false;
        World world = WorldData.world;
        if (mineX != tx || mineY != ty) {
            mineProgress = 0f;
        }
        mineX = tx;
        mineY = ty;
        if (world == null || !world.isValidCoord(tx, ty) || mineSpeed <= 0f || mineRange < 0f
                || dt <= 0f || !Float.isFinite(dt) || item == null || item.remaining() <= 0
                || !(world.getENVBlock(tx, ty) instanceof Vein vein) || vein.item == null
                || world.hasBuilding(tx, ty) || !item.accepts(vein.item)
                || Mathf.dst2(x, y, (tx + 0.5f) * WorldData.TILE_SIZE, (ty + 0.5f) * WorldData.TILE_SIZE) > mineRange * mineRange) {
            mineProgress = 0f;
            return 0;
        }
        if (mineItem != vein.item) {
            mineProgress = 0f;
        }
        mineItem = vein.item;
        mining = true;
        mineTime += dt;
        mineProgress += mineSpeed * dt / 60f;
        int amount = item.addItem(vein.item, (int) mineProgress);
        mineProgress -= amount;
        if (item.remaining() == 0) {
            mineProgress = 0f;
        }
        if (amount > 0) {
            Fx.mine.at((tx + 0.5f) * WorldData.TILE_SIZE, (ty + 0.5f) * WorldData.TILE_SIZE);
        }
        return amount;
    }

    /** 采矿单位保留运输中的载荷，普通单位不增加存档字段。 */
    @Write
    public void write(Writes w) {
        if (mineSpeed > 0f) {
            w.bool(item != null);
            if (item != null) {
                item.write(w);
            }
        }
    }

    @Read
    public void read(Reads r) {
        if (mineSpeed > 0f) {
            if (r.bool()) {
                if (item == null) {
                    item = new ItemModule(0);
                }
                item.read(r);
            } else {
                item = null;
            }
        }
    }
}
