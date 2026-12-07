package caliniya.vergvoke.ui.windows;

import arc.*;
import arc.scene.ui.layout.*;
import caliniya.vergvoke.core.meta.stat.*;

/**
 * 统计信息展示窗口。按 {@link StatType} 分组显示。
 *
 * <p>
 * 先这样了
 */
public class DataWindow extends Window {

	private static final float indentStep = 8 * 4f;

	private final StatStack stack;

	public DataWindow(StatStack data) {
		super("@statistics");
		stack = data;
	}

	@Override
	public void main(Table t) {
		t.clear();
		t.left();
		if (stack != null) stack.eachRoot(d -> add(t, d, 0));
	}

	private void add(Table t, StatData d, int baseLevel) {
		float indent = Math.max(0, d.level - baseLevel) * indentStep;
		if (d.raw != null && !d.raw.isEmpty()) t.add(d.raw).left().padLeft(indent).padBottom(2f);
		if (d.shouldRow) t.row();

		Table sub = t;
		if (d.group && d.datas.any()) {
			sub = new Table(Core.atlas.drawable("Window-2")).left().margin(4f, indentStep, 4f, 8f);
			t.add(sub).left().padLeft(indent).padBottom(4f).row();
			// 框的左内边距已经算了一层缩进。
			baseLevel = d.level + 1;
		}
		for (StatData child : d.datas) add(sub, child, baseLevel);
	}
}
