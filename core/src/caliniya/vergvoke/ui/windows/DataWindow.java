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

    /**
     * 行内片段：图标 + （非空）文本，同一行共用列宽。
     */
    private void entry(Table line, StatData d, float indent) {
        if (d.icon != null) {
            iconCell(line, d, indent);
        }
        if (d.raw != null && !d.raw.isEmpty()) {
            line.add(new Label(d.raw)).left().padBottom(2f);
        }
    }

    private void iconCell(Table t, StatData d, float indent) {
        Cell<?> cell = t.image(d.icon).left().padLeft(indent).padRight(4f).padBottom(2f);
        if (d.parent == null) {
            cell.size(Variable.mainIconLarge);
        } else if (d.parent.parent == null) {
            cell.size(Variable.iconLarge);
        } else {
            cell.size(Variable.iconMed);
        }
    }

    private void add(Table t, StatData d, int baseLevel, float indentStep) {
        float indent = Math.max(0, d.level - baseLevel) * indentStep;
        // 自身无内容的空条目直接跳过；分组 (group) 即使自身为空也要继续渲染子节点
        boolean selfEmpty = d.raw == null || (d.icon == null && d.raw.isEmpty());
        if (selfEmpty && !d.group) {
            return;
        }

        if (!selfEmpty) {
            if (d.shouldRow) {
                if (d.icon != null) {
                    iconCell(t, d, indent);
                } else {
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
                    t.add(label).left().padLeft(indent).padBottom(2f);
                }
                t.row();
            } else {
                // 自身不换行：先起一行，后面的兄弟会拼进来
                Table line = new Table().left();
                entry(line, d, indent);
                t.add(line).left().padBottom(2f).row();
            }
        }

        Table sub = t;
        if (d.group && d.datas.any()) {
            sub = new Table(Styles.background).left().margin(4f, 6f, 4f, 8f);
            t.add(sub).fillX().padLeft(indent).padBottom(4f).row();
            // 组内从子项的层级开始算，只缩进更深的条目。
            baseLevel = d.level + 1;
        }
        for (int i = 0; i < d.datas.size; i++) {
            StatData child = d.datas.get(i);
            if (child.group
                    || child.shouldRow) { // 整行条目交给递归；带 shouldRow 的兄弟自己收尾
                add(sub, child, baseLevel, indentStep);
                continue;
            }
            // shouldRow=false 起始的片段：把后续兄弟并进同一个行 Table，列宽只按本行内容算
            Table line = new Table().left();
            entry(line, child, Math.max(0, child.level - baseLevel) * indentStep);
            while (i + 1 < d.datas.size) {
                StatData next = d.datas.get(i + 1);
                if (next.group) {
                    break;
                }
                i++;
                entry(line, next, Math.max(0, next.level - baseLevel) * indentStep);
                if (next.shouldRow) {
                    break;
                }
            }
            sub.add(line).left().padBottom(2f).row();
        }
    }
}
