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
}
