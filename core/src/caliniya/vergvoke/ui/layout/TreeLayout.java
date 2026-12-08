package caliniya.vergvoke.ui.layout;

import arc.func.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.ui.layout.*;
import arc.struct.*;

/**
 * A left-to-right tree with one row per leaf.
 */
public class TreeLayout extends Table {

    private final Ar<Slot> slots = new Ar<>();
    private final float nodeW, nodeH;
    private final float gapX = Scl.scl(44f), gapY = Scl.scl(16f), inset = Scl.scl(12f);
    private final Element links;
    private float prefW;
    private int leafRows;

    public <T> TreeLayout(T root, Func<T, Ar<T>> children, Func<T, Element> view,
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
                    if (idx > 0) {
                        Fill.rect(left - arm / 2f, center, arm, stroke);
                    }
                    if (slot.first != null) {
                        float right = left + nodeW;
                        Fill.rect(right + arm / 2f, center, arm, stroke);
                        float span = slot.last.top - slot.first.top;
                        if (span > 0f) {
                            Fill.rect(right + arm, center, stroke, span + stroke);
                        }
                    }
                }
                Draw.color();
            }
        };
        links.touchable = Touchable.disabled;
        links.setColor(linkColor);
        addChild(links);
        place(root, children, view, 0);
    }

    private <T> Slot place(T node, Func<T, Ar<T>> children, Func<T, Element> view, int depth) {
        Slot slot = new Slot(view.get(node), inset + depth * (nodeW + gapX));
        slots.add(slot);
        addChild(slot.view);
        prefW = Math.max(prefW, slot.left + nodeW + inset);
        for (T child : children.get(node)) {
            Slot placed = place(child, children, view, depth + 1);
            if (slot.first == null) {
                slot.first = placed;
            }
            slot.last = placed;
        }
        slot.top = slot.first == null
                   ? inset + leafRows++ * (nodeH + gapY)
                   : (slot.first.top + slot.last.top) / 2f;
        return slot;
    }

    @Override
    public float getPrefWidth() {
        return prefW;
    }

    @Override
    public float getPrefHeight() {
        return 2f * inset + leafRows * nodeH + (leafRows - 1) * gapY;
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
        final float left;
        float top;
        Slot first, last;

        Slot(Element view, float left) {
            this.view = view;
            this.left = left;
        }
    }
}
