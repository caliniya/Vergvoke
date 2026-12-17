package caliniya.vergvoke.ui.layout;

import arc.func.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.ui.layout.*;
import arc.struct.*;

/**
 * 自上而下的科技树：多个根横向排列，子节点在父节点下方横向铺开，父节点居中于首尾子节点之上。
 */
public class TreeLayout extends Table {

    private final Ar<Slot> slots = new Ar<>();
    private final float nodeW, nodeH;
    private final float gapX = Scl.scl(20f), gapY = Scl.scl(36f), inset = Scl.scl(16f);
    private final Element links;
    private final Color researchColor;
    private float prefW;
    private int rows;

    public <T> TreeLayout(Ar<T> roots, Func<T, Ar<T>> children, Func<T, Element> view, Boolf<T> researched,
                          float nodeWidth, float nodeHeight, Color linkColor, Color researchedColor) {
        nodeW = Scl.scl(nodeWidth);
        nodeH = Scl.scl(nodeHeight);
        researchColor = researchedColor;

        links = new Element() {
            @Override
            public void draw() {
                drawLinks(this);
            }
        };
        links.touchable = Touchable.disabled;
        links.setColor(linkColor);
        addChild(links);

        float cursor = inset;
        for (int index = 0; index < roots.size; index++) {
            cursor = place(build(roots.get(index), children, view, researched, 0), cursor) + gapX;
        }
        prefW = Math.max(cursor - gapX + inset, inset * 2f + nodeW);
    }

    /**
     * 建槽位，深度决定行高。
     */
    private <T> Slot build(T node, Func<T, Ar<T>> children, Func<T, Element> view, Boolf<T> researched, int depth) {
        Slot slot = new Slot(view.get(node), () -> researched.get(node), inset + depth * (nodeH + gapY), depth);
        slots.add(slot);
        addChild(slot.view);
        rows = Math.max(rows, depth + 1);

        Ar<T> branches = children.get(node);
        if (branches.size > 0) {
            slot.kids = new Ar<>();
            for (int index = 0; index < branches.size; index++) {
                slot.kids.add(build(branches.get(index), children, view, researched, depth + 1));
            }
        }
        return slot;
    }

    /**
     * 叶子按列占位，父节点居中于首尾子节点之间，返回子树右边界。
     */
    private float place(Slot slot, float left) {
        if (slot.kids == null) {
            slot.left = left;
            return left + nodeW;
        }

        float cursor = left, first = 0f, last = 0f;
        for (int index = 0; index < slot.kids.size; index++) {
            Slot child = slot.kids.get(index);
            cursor = place(child, cursor) + gapX;
            if (index == 0) {
                first = child.left;
            }
            last = child.left;
        }
        cursor -= gapX;
        slot.left = (first + last) * 0.5f;
        return Math.max(cursor, slot.left + nodeW);
    }

    /**
     * self 是连线元素本身：用它的坐标，才不会把表格的平移量重复算一次。Fill.rect 取中心点坐标。
     */
    private void drawLinks(Element self) {
        float stroke = Scl.scl(2f);
        float height = self.getHeight();

        for (int idx = 0; idx < slots.size; idx++) {
            Slot slot = slots.get(idx);
            if (slot.kids == null) {
                continue;
            }
            float parentX = self.x + slot.left + nodeW * 0.5f;
            float parentBottom = self.y + height - slot.top - nodeH;

            for (int k = 0; k < slot.kids.size; k++) {
                Slot kid = slot.kids.get(k);
                Color tint = kid.researched.get() ? researchColor : color;
                Draw.color(tint, parentAlpha * tint.a);

                float kidX = self.x + kid.left + nodeW * 0.5f;
                float kidTop = self.y + height - kid.top;
                float bus = (parentBottom + kidTop) * 0.5f;

                Fill.rect(parentX, (parentBottom + bus) * 0.5f, stroke, parentBottom - bus);
                Fill.rect(kidX, (bus + kidTop) * 0.5f, stroke, kidTop - bus);
                Fill.rect((parentX + kidX) * 0.5f, bus, Math.abs(kidX - parentX) + stroke, stroke);
            }
        }
        Draw.color();
    }

    @Override
    public float getPrefWidth() {
        return prefW;
    }

    @Override
    public float getPrefHeight() {
        return 2f * inset + rows * nodeH + Math.max(0, rows - 1) * gapY;
    }

    @Override
    public void layout() {
        links.setSize(getWidth(), getHeight());
        for (int idx = 0; idx < slots.size; idx++) {
            Slot slot = slots.get(idx);
            slot.view.setBounds(slot.left, getHeight() - slot.top - nodeH, nodeW, nodeH);
        }
    }

    private static class Slot {

        final Element view;
        final Boolp researched;
        final float top;
        @SuppressWarnings("unused")
        final int depth;
        float left;
        Ar<Slot> kids;

        Slot(Element view, Boolp researched, float top, int depth) {
            this.view = view;
            this.researched = researched;
            this.top = top;
            this.depth = depth;
        }
    }
}
