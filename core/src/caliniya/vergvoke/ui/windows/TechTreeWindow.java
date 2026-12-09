package caliniya.vergvoke.ui.windows;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.input.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.ui.Button;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import caliniya.vergvoke.*;
import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.campaign.*;
import caliniya.vergvoke.content.*;
import caliniya.vergvoke.core.meta.ui.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.ui.*;
import caliniya.vergvoke.ui.layout.*;

/**
 * 从左到右展开科技节点，可点击已解锁的节点进行研究。
 */
public class TechTreeWindow extends Window {

    private final Canvas canvas = new Canvas();
    private TechTree.Type selected;

    public TechTreeWindow() {
        super("科技树");
        main = canvas;
        maxExpand = 0.85f;
    }

    @Override
    protected Element createContent() {
        return canvas;
    }

    @Override
    public void top(Table table) {
        TechTree tree = Techs.tree;
        if (tree == null || tree.roots.size == 0) {
            selected = null;
            return;
        }
        if (!tree.roots.contains(selected)) {
            selected = tree.roots.first();
        }

        Table tabs = new Table().left();
        for (TechTree.Type type : tree.roots) {
            Button tab = new Button(Styles.buttondef);
            Label label = new Label(type.name);
            tab.add(label).pad(4f, 12f, 4f, 12f);
            tab.update(() -> label.setColor(type == selected ? Pal.light : Color.white));
            tab.clicked(() -> {
                if (type != selected) {
                    selected = type;
                    main(main);
                }
            });
            tabs.add(tab).padRight(4f);
        }
        ScrollPane header = new ScrollPane(tabs, Styles.dataScroll);
        header.setScrollingDisabled(false, true);
        table.add(header).growX().pad(4f, 10f, 0f, 10f).row();
        table.image().color(Pal.lightDark).fillX().height(1f).pad(4f, 10f, 0f, 10f);
    }

    @Override
    public void main(Table table) {
        TechTree tree = Techs.tree;
        if (tree == null || selected == null || selected.roots.size == 0) {
            canvas.show(null);
            return;
        }

        canvas.show(new TreeLayout(selected.roots, node -> node.children, node -> nodeView(tree, node),
                                   node -> node.researched, 196f, 68f, Pal.lightDark, Pal.light));
    }

    private Button nodeView(TechTree tree, TechNode node) {
        ContentType content = node.content instanceof ContentType type ? type : null;
        String name = content == null ? node.name : content.localizedName;
        TextureRegion region = node.content instanceof UnitType unit ? unit.region
                               : node.content instanceof BuildingType block ? block.region : null;
        if (region == null) {
            region = content == null ? Core.atlas.find("select") : Core.atlas.find(content.name, "select");
        }

        Image icon = new Image(region);
        icon.setScaling(Scaling.fit);
        Label nodeTitle = new Label(name);
        nodeTitle.setEllipsis(true);
        Bar progress = new Bar(() -> node.researched ? 1f : 0f, Pal.light);

        Button button = new Button(Styles.buttondef);
        button.margin(8f, 10f, 8f, 10f);
        button.add(icon).size(Variable.iconMed).padRight(8f);
        button.add(nodeTitle).minWidth(0f).growX().left().row();
        button.add(progress).colspan(2).growX().height(6f).padTop(6f);
        button.setDisabled(!node.unlocked || node.researched);
        button.setDisabled(() -> !node.unlocked || node.researched);
        button.update(() -> {
            icon.setColor(node.unlocked ? Color.white : Color.lightGray);
            nodeTitle.setColor(node.researched ? Color.white : node.unlocked ? Pal.light : Color.lightGray);
        });
        button.clicked(() -> {
            if (node.unlocked && !node.researched) {
                tree.research(node.name);
            }
        });
        return button;
    }

    private static class Canvas extends Table {

        private TreeLayout graph;
        private float zoom = 1f, offsetX, offsetY;

        Canvas() {
            top().left();
            setClip(true);
            touchable = Touchable.enabled;
            addCaptureListener(new InputListener() {
                private final Vec2 first = new Vec2(), second = new Vec2();
                private int primary = -1, secondary = -1;
                private Element pressed;
                private boolean dragging;

                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Element from) {
                    if (pointer == -1) {
                        requestScroll();
                    }
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Element to) {
                    Scene scene = getScene();
                    if (pointer == -1 && (to == null || !to.isDescendantOf(Canvas.this))
                            && scene != null && scene.getScrollFocus() == Canvas.this) {
                        scene.setScrollFocus(null);
                    }
                }

                @Override
                public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                    if (graph == null || amountY == 0f || x < 0f || x >= getWidth() || y < 0f || y >= getHeight()) {
                        return false;
                    }
                    cancelPress();
                    zoom(Mathf.pow(1.12f, -amountY), x, y, x, y);
                    return true;
                }

                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button) {
                    if (graph == null || button != KeyCode.mouseLeft) {
                        return false;
                    }
                    requestScroll();
                    if (primary == -1) {
                        primary = pointer;
                        first.set(x, y);
                        pressed = event.targetActor;
                        dragging = false;
                        return true;
                    }
                    event.stop();
                    if (secondary != -1 || pointer == primary) {
                        return false;
                    }
                    secondary = pointer;
                    second.set(x, y);
                    dragging = true;
                    cancelPress();
                    return true;
                }

                @Override
                public void touchDragged(InputEvent event, float x, float y, int pointer) {
                    if (pointer != primary && pointer != secondary) {
                        return;
                    }
                    if (secondary != -1) {
                        float distance = first.dst(second);
                        float fromX = (first.x + second.x) * 0.5f, fromY = (first.y + second.y) * 0.5f;
                        (pointer == primary ? first : second).set(x, y);
                        float next = first.dst(second);
                        zoom(distance > 0f && next > 0f ? next / distance : 1f, fromX, fromY,
                             (first.x + second.x) * 0.5f, (first.y + second.y) * 0.5f);
                    } else if (dragging || first.dst(x, y) >= Scl.scl(6f)) {
                        if (!dragging) {
                            cancelPress();
                        }
                        dragging = true;
                        offsetX += x - first.x;
                        offsetY += y - first.y;
                        first.set(x, y);
                        place();
                    }
                }

                @Override
                public void touchUp(InputEvent event, float x, float y, int pointer, KeyCode button) {
                    if (event.isTouchFocusCancel()) {
                        cancelPress();
                    }
                    if (pointer == primary) {
                        primary = secondary;
                        secondary = -1;
                        first.set(second);
                        pressed = null;
                    } else if (pointer == secondary) {
                        secondary = -1;
                    }
                }

                private void cancelPress() {
                    Scene scene = getScene();
                    for (Element target = pressed; scene != null && target != null && target != Canvas.this;
                            target = target.parent) {
                        scene.cancelTouchFocus(target);
                    }
                    pressed = null;
                }
            });
        }

        void show(TreeLayout tree) {
            Scene scene = getScene();
            if (scene != null) {
                scene.cancelTouchFocus(this);
            }
            clearChildren();
            graph = tree;
            zoom = 1f;
            offsetX = offsetY = 0f;
            if (graph == null) {
                add("暂无科技").pad(12f);
            } else {
                graph.pack();
                graph.setTransform(true);
                graph.setOrigin(Align.topLeft);
                addChild(graph);
                place();
            }
        }

        @Override
        public float getPrefWidth() {
            return graph == null ? super.getPrefWidth() : graph.getPrefWidth();
        }

        @Override
        public float getPrefHeight() {
            return graph == null ? super.getPrefHeight() : graph.getPrefHeight();
        }

        @Override
        public void layout() {
            super.layout();
            place();
        }

        private void zoom(float factor, float fromX, float fromY, float toX, float toY) {
            float next = Mathf.clamp(zoom * factor, 0.4f, 2.5f);
            float ratio = next / zoom;
            offsetX = toX - (fromX - offsetX) * ratio;
            offsetY = toY - getHeight() - (fromY - getHeight() - offsetY) * ratio;
            zoom = next;
            place();
        }

        private void place() {
            if (graph == null) {
                return;
            }
            float scaledWidth = graph.getWidth() * zoom, scaledHeight = graph.getHeight() * zoom;
            float keepX = Math.min(Scl.scl(48f), Math.min(getWidth(), scaledWidth) * 0.5f);
            float keepY = Math.min(Scl.scl(48f), Math.min(getHeight(), scaledHeight) * 0.5f);
            offsetX = Mathf.clamp(offsetX, keepX - scaledWidth, getWidth() - keepX);
            offsetY = Mathf.clamp(offsetY, keepY - getHeight(), scaledHeight - keepY);
            graph.setScale(zoom);
            graph.setPosition(offsetX, getHeight() + offsetY - graph.getHeight());
        }
    }
}
