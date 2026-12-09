package caliniya.vergvoke.ui.layout;

import arc.func.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.ui.layout.*;
import arc.struct.*;

/**
 * A left-to-right forest whose branches grow downward.
 */
public class TreeLayout extends Table {

    private final Ar<Slot> slots = new Ar<>();
    private final float nodeW, nodeH;
    private final float gapX = Scl.scl(44f), gapY = Scl.scl(16f), inset = Scl.scl(12f);
    private final Element links;
    private float prefW;
    private int leafRows;

    public <T> TreeLayout(Ar<T> roots, Func<T, Ar<T>> children, Func<T, Element> view, Boolf<T> researched,
                          float nodeWidth, float nodeHeight, Color linkColor, Color researchedColor) {
        nodeW = Scl.scl(nodeWidth);
        nodeH = Scl.scl(nodeHeight);
        links = new Element() {
            @Override
            public void draw() {
                float stroke = Scl.scl(2f), arm = gapX / 2f;
                for (int idx = 0; idx < slots.size; idx++) {
                    Slot slot = slots.get(idx);
                    float left = x + slot.left;
                    float center = y + getHeight() - slot.top - nodeH / 2f;
                    if (slot.hasParent) {
                        Color tint = slot.researched.get() ? researchedColor : color;
                        Draw.color(tint, parentAlpha * tint.a);
                        Fill.rect(left - arm / 2f, center, arm, stroke);
                    }
                    if (slot.last != null) {
                        Slot lastDone = slot.last;
                        while (lastDone != null && !lastDone.researched.get()) {
                            lastDone = lastDone.prev;
                        }
                        Color tint = lastDone == null ? color : researchedColor;
                        Draw.color(tint, parentAlpha * tint.a);
                        float right = left + nodeW;
                        Fill.rect(right + arm / 2f, center, arm, stroke);
                        float span = slot.last.top - slot.top;
                        if (span > 0f) {
                            float top = center + stroke / 2f, bottom = center - span - stroke / 2f;
                            if (lastDone != null) {
                                float split = center - (lastDone.top - slot.top) - stroke / 2f;
                                Fill.rect(right + arm, (top + split) / 2f, stroke, top - split);
                                top = split;
                            }
                            if (top > bottom) {
                                Draw.color(color, parentAlpha * color.a);
                                Fill.rect(right + arm, (top + bottom) / 2f, stroke, top - bottom);
                            }
                        }
                    }
                }
                Draw.color();
            }
        };
        links.touchable = Touchable.disabled;
        links.setColor(linkColor);
        addChild(links);
        for (int index = 0; index < roots.size; index++) {
            place(roots.get(index), children, view, researched, 0);
        }
    }

    private <T> Slot place(T node, Func<T, Ar<T>> children, Func<T, Element> view, Boolf<T> researched, int depth) {
        Slot slot = new Slot(view.get(node), () -> researched.get(node), inset + depth * (nodeW + gapX),
                             inset + leafRows * (nodeH + gapY), depth > 0);
        slots.add(slot);
        addChild(slot.view);
        prefW = Math.max(prefW, slot.left + nodeW + inset);
        Ar<T> branches = children.get(node);
        for (int index = 0; index < branches.size; index++) {
            Slot child = place(branches.get(index), children, view, researched, depth + 1);
            child.prev = slot.last;
            slot.last = child;
        }
        if (slot.last == null) {
            leafRows++;
        }
        return slot;
    }

    @Override
    public float getPrefWidth() {
        return prefW;
    }

    @Override
    public float getPrefHeight() {
        return 2f * inset + leafRows * nodeH + Math.max(0, leafRows - 1) * gapY;
    }

    @Override
    public void layout() {
        links.setSize(getWidth(), getHeight());
        for (Slot slot : slots) {
            slot.view.setBounds(slot.left, getHeight() - slot.top - nodeH, nodeW, nodeH);
        }
    }

    private static class Slot {

        final Element view;
        final Boolp researched;
        final float left, top;
        final boolean hasParent;
        Slot last, prev;

        Slot(Element view, Boolp researched, float left, float top, boolean hasParent) {
            this.view = view;
            this.researched = researched;
            this.left = left;
            this.top = top;
            this.hasParent = hasParent;
        }
    }
}
