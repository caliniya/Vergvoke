package caliniya.vergevoke.type.def.comps;

import arc.util.io.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.base.type.*;

@Component(name = "State", index = 1, proc = "main")
public class StateComp {

	/** 是否被玩家选中。 */
	public boolean isSelected;

	/** 阵营（@Import 借 Entity 基类字段；@Write/@Read 方法体里引用它做存档恢复）。 */
	@Import
	public TeamType team;

	@Import
	public int id;

	/** 组件里有 @Save 字段就不能再用 @Write/@Read，所以选中位 + 阵营一起走方法式序列化。 */
	@Write
	public void write(Writes w) {
		w.bool(isSelected);
		w.i(id);
		w.b((byte) (team == null ? -1 : team.ordinal()));
	}

	@Read
	public void read(Reads r) {
		isSelected = r.bool();
		id = r.i();
		int ord = r.b();
		TeamType[] values = TeamType.values();
		team = (ord >= 0 && ord < values.length) ? values[ord] : null;
	}
}
