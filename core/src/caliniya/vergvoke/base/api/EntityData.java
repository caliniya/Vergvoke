package caliniya.vergvoke.base.api;

import arc.struct.FloatAr;
import arc.struct.IntAr;

/** 实体的无对象运行时数据槽。索引由使用方约定，实体创建时清理或覆盖。 */
public class EntityData {
    public final IntAr ints = new IntAr(false, 8);
    public final FloatAr floats = new FloatAr(false, 8);

    public void clear() {
        ints.clear();
        floats.clear();
    }

    public void setInt(int index, int value) {
        while (ints.size <= index) ints.add(0);
        ints.set(index, value);
    }

    public int getInt(int index, int fallback) {
        return index < ints.size ? ints.get(index) : fallback;
    }

    public void setFloat(int index, float value) {
        while (floats.size <= index) floats.add(0f);
        floats.set(index, value);
    }

    public float getFloat(int index, float fallback) {
        return index < floats.size ? floats.get(index) : fallback;
    }
}
