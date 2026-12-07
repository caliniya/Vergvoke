package caliniya.vergvoke.ui.windows;

import arc.*;
import arc.math.*;
import arc.scene.ui.Label.LabelStyle;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import caliniya.vergvoke.*;
import caliniya.vergvoke.core.meta.stat.*;
import caliniya.vergvoke.ui.*;

/**
 * 统计信息展示窗口。按 {@link StatType} 分组显示。
 *
 * <p>
 * 先这样了
 */
public class DataWindow extends Window {

    @SuppressWarnings("FieldMayBeFinal")
    private static float maxLineWidth = 640f;

    private final StatStack stack;

    public DataWindow(StatStack data) {
        super("@statistics");
        stack = data;
    }

    @Override
    protected ScrollPane createScrollPane() {
        ScrollPane pane = new ScrollPane(main, Styles.dataScroll);
        pane.setScrollingDisabled(true, false);
        pane.setFadeScrollBars(false);
        return pane;
    }

    @Override
    public void main(Table t) {
        t.clear();
        t.center();
        if (stack == null) {
            return;
        }

        var font = Core.scene.getStyle(LabelStyle.class).font.getData();
        var space = font.getGlyph('\u3000');
        // 字形宽度已缩放，传给布局前先换算回 UI 单位。
        float indentStep = space != null && space != font.missingGlyph && space.xadvance > 0
                           ? 2f * space.xadvance * font.scaleX / Scl.scl()
                           : 48f;
        stack.eachRoot(d -> add(t, d, 0, indentStep));
    }

    private void add(Table t, StatData d, int baseLevel, float indentStep) {
        float indent = Math.max(0, d.level - baseLevel) * indentStep;
        // 自身无内容的空条目直接跳过；分组 (group) 即使自身为空也要继续渲染子节点
        boolean selfEmpty = d.raw == null || (d.icon == null && d.raw.isEmpty());
        if (selfEmpty && !d.group) {
            return;
        }

        if (!selfEmpty) {
            Label label = new Label(d.raw) {
                private final float pref = Math.min(Scl.scl(maxLineWidth), Mathf.ceil(super.getPrefWidth()));

                @Override
                public float getPrefWidth() {
                    // 换行只随实际宽度变，首选宽度不随布局结果变动。
                    return wrap ? pref : super.getPrefWidth();
                }
            };
            label.setWrap(true);
            label.setWidth(label.getPrefWidth());
            if (d.icon != null) {
                Cell<?> temp = t.image(d.icon).left().padLeft(indent).padBottom(2f);
                if (d.parent == null) {
                    temp.size(Variable.mainIconLarge);
                } else if (d.parent.parent == null) {
                    temp.size(Variable.iconLarge);
                } else {
                    temp.size(Variable.iconMed);
                }
            } else {
                t.add(label).left().padLeft(indent).padBottom(2f);
            }
            if (d.shouldRow) {
                t.row();
            }
        }

        Table sub = t;
        if (d.group && d.datas.any()) {
            sub = new Table(Core.atlas.drawable("Window-2")).left().margin(4f, 6f, 4f, 8f);
            t.add(sub).fillX().padLeft(indent).padBottom(4f).row();
            // 组内从子项的层级开始算，只缩进更深的条目。
            baseLevel = d.level + 1;
        }
        for (StatData child : d.datas) {
            add(sub, child, baseLevel, indentStep);
        }
    }
}
