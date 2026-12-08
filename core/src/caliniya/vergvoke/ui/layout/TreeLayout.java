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

    public <T> TreeLayout(Ar<T> roots, Func<T, Ar<T>> children, Func<T, Element> view,
                          float nodeWidth, float nodeHeight, Color linkColor) {
        nodeW = Scl.scl(nodeWidth);
        nodeH = Scl.scl(nodeHeight);
        links = new Element() {
            @Override
            public void draw() {
                float stroke = Scl.scl(2f), arm = gapX / 2f;
                Draw.color(color);
                Draw.alpha(parentAlpha * color.a);
                for (int idx = 0; idx < slots.size; idx++) {
                    Slot slot = slots.get(idx);
                    float left = x + slot.left;
                    float center = y + getHeight() - slot.top - nodeH / 2f;
                    if (slot.hasParent) {
                        Fill.rect(left - arm / 2f, center, arm, stroke);
                    }
                    if (slot.last != null) {
                        float right = left + nodeW;
                        Fill.rect(right + arm / 2f, center, arm, stroke);
                        float span = slot.last.top - slot.top;
                        if (span > 0f) {
                            Fill.rect(right + arm, center - span / 2f, stroke, span + stroke);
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
            place(roots.get(index), children, view, 0);
        }
    }

    private <T> Slot place(T node, Func<T, Ar<T>> children, Func<T, Element> view, int depth) {
        Slot slot = new Slot(view.get(node), inset + depth * (nodeW + gapX),
                             inset + leafRows * (nodeH + gapY), depth > 0);
        slots.add(slot);
        addChild(slot.view);
        prefW = Math.max(prefW, slot.left + nodeW + inset);
        Ar<T> branches = children.get(node);
        for (int index = 0; index < branches.size; index++) {
            slot.last = place(branches.get(index), children, view, depth + 1);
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
        final float left, top;
        final boolean hasParent;
        Slot last;

        Slot(Element view, float left, float top, boolean hasParent) {
            this.view = view;
            this.left = left;
            this.top = top;
            this.hasParent = hasParent;
        }
    }
}
