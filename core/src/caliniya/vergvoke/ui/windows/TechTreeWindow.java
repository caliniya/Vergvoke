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
import arc.struct.*;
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
 * 从左到右展开科技节点，右侧常驻详情面板（图标/名称/研究条件/研究按钮）。
 */
public class TechTreeWindow extends Window {

    private final Canvas canvas = new Canvas();
    private final Table info = new Table(Styles.background);
    private final CampaignStage stage;
    private TechTree.Type selected;
    private TechNode pick;

    public TechTreeWindow() {
        this(null);
    }

    public TechTreeWindow(CampaignStage stage) {
        super(stage == null ? "@techTree.title" : stage.name);
        this.stage = stage;
        // 科技树强制全屏，隐藏全屏按钮并锁定位置
        fullscreen = true;
        showFullButton = false;
        maxOut = 0f;
    }

    public static void showCampaign() {
        new Window("@campaign.title") {
            @Override
            public void main(Table table) {
                for (CampaignStage stage : Campaign.stages) {
                    caliniya.vergvoke.ui.Button button = new caliniya.vergvoke.ui.Button(stage.name, () -> {
                        if (Campaign.available(stage)) {
                            remove();
                            new TechTreeWindow(stage).build();
                        }
                    });
                    button.setDisabled(!Campaign.available(stage));
                    table.add(button).growX().height(Scl.scl(45f)).pad(4f);
                    if (!Campaign.available(stage)) table.add("@techTree.locked").pad(4f);
                    else if (Campaign.cleared(stage)) {
                        table.add("@campaign.regionCleared").pad(4f);
                    }
                    table.row();
                }
            }
        }.build();
    }

    @Override
    protected Element createContent() {
        info.margin(Scl.scl(10f)).top().left();
        Table content = new Table();
        content.add(canvas).grow();
        content.add(info).width(Scl.scl(340f)).growY().padLeft(Scl.scl(8f));
        panel();
        return content;
    }

    @Override
    public void top(Table table) {
        TechTree tree = stage == null ? Techs.tree : stage.tree;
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
                    pick = null;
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
        Ar<TechNode> roots = selected == null ? null : shown(selected.roots);
        if (roots == null || roots.size == 0) {
            canvas.show(null);
        } else {
            canvas.show(new TreeLayout(roots, node -> shown(node.children), this::nodeView,
                                       this::completed, 200f, 72f, Pal.lightDark, Pal.light));
        }
        panel();
    }

    /** 纯逻辑节点不进图：它只出现在别的节点的前置列表里。 */
    private Ar<TechNode> shown(Ar<TechNode> src) {
        Ar<TechNode> out = new Ar<>();
        for (int i = 0; i < src.size; i++) {
            if (!src.get(i).logic) {
                out.add(src.get(i));
            }
        }
        return out;
    }

    /**
     * 重建右侧面板：未选中显示占位，选中后显示图标/名称/条件/研究按钮。
     */
    private void panel() {
        info.clearChildren();
        if (pick == null) {
            info.add("@techTree.select").color(Color.lightGray).wrap(true).growX().top();
            return;
        }

        TechNode node = pick;
        Table head = new Table().left().top();
        head.image(icon(node)).size(Variable.iconLarge).padRight(Scl.scl(10f)).top();
        Table names = new Table().left().top();
        names.add(name(node)).wrap(true).growX().left().row();
        names.add("@" + stateKey(node))
                .color(completed(node) ? Pal.light : available(node) ? Color.white : Color.lightGray)
                .left().wrap(true).growX().padTop(Scl.scl(4f));
        head.add(names).growX().top();
        info.add(head).growX().row();

        info.image(Styles.divider).color(Pal.lightDeepDark).growX().height(1f)
                .padTop(Scl.scl(8f)).padBottom(Scl.scl(8f)).row();
        info.add("@techTree.conditions").color(Pal.light).left().wrap(true).growX().padBottom(Scl.scl(4f)).row();

        Table conds = new Table().left();
        boolean any = false;
        if (node.parent != null) {
            cond(conds, "techTree.parent", node.parent);
            any = true;
        }
        for (TechNode req : node.requirements) {
            cond(conds, "techTree.require", req);
            any = true;
        }
        if (!any) {
            conds.add("@techTree.none").color(Color.lightGray).left().wrap(true).growX();
        }
        info.add(conds).growX().left().row();

        if (node.dependents.size > 0) {
            info.image(Styles.divider).color(Pal.lightDeepDark).growX().height(1f)
                    .padTop(Scl.scl(8f)).padBottom(Scl.scl(8f)).row();
            info.add("@techTree.unlocks").color(Pal.light).left().padBottom(Scl.scl(4f)).row();
            Table deps = new Table().left();
            for (TechNode dep : node.dependents) {
                deps.image(Styles.divider).size(Scl.scl(6f)).color(Pal.lightDark).padRight(Scl.scl(6f));
                deps.add(name(dep)).color(Color.white).left().wrap(true).growX().row();
            }
            info.add(deps).growX().left().row();
        }

        info.add().growY().row();

        caliniya.vergvoke.ui.Button action = new caliniya.vergvoke.ui.Button("@" + actionKey(node), () -> {
            if (stage != null && node.star != null) {
                Campaign.enter(stage, node);
            } else if (stage == null ? Techs.tree.research(node.id) : Campaign.research(stage, node)) {
                panel();
            }
        });
        action.setDisabled(!available(node) || node.star == null && completed(node));
        info.add(action).growX().height(Scl.scl(34f)).bottom();
    }

    private boolean completed(TechNode node) {
        return stage == null ? node.researched : Campaign.completed(stage, node);
    }

    private boolean available(TechNode node) {
        return stage == null ? node.unlocked : Campaign.available(stage, node);
    }

    private String stateKey(TechNode node) {
        if (completed(node)) return node.star == null ? "techTree.researched" : "campaign.completed";
        if (!available(node)) return "techTree.locked";
        return node.star == null ? "techTree.available" : "campaign.available";
    }

    private String actionKey(TechNode node) {
        if (!available(node)) return "techTree.locked";
        if (node.star != null) return Campaign.hasSave(stage, node) ? "campaign.resume" : "campaign.enter";
        return completed(node) ? "techTree.researched" : "techTree.research";
    }

    /**
     * 一条条件：色点 + 说明，已研究为高亮色。
     */
    private void cond(Table t, String key, TechNode n) {
        boolean done = completed(n);
        Color color = done ? Pal.light : Color.lightGray;
        t.image(Styles.divider).size(Scl.scl(6f)).color(color).padRight(Scl.scl(6f));
        // 纯逻辑节点描述的是条件，用“达成”而不是“研究”
        String state = n.star != null ? (done ? "campaign.condCompleted" : "campaign.condIncomplete")
                       : n.logic ? (done ? "techTree.condMet" : "techTree.condUnmet")
                                 : (done ? "techTree.condResearched" : "techTree.condUnresearched");
        t.add(Core.bundle.format(state, Core.bundle.format(key, n.requirementText())))
                .color(color).left().wrap(true).growX().row();
    }

    private String name(TechNode node) {
        return node.content instanceof ContentType type ? type.localizedName : node.name;
    }

    private TextureRegion icon(TechNode node) {
        if (node.star != null) return Core.atlas.find("starNode", "select");
        ContentType content = node.content instanceof ContentType type ? type : null;
        TextureRegion region = node.content instanceof UnitType unit ? unit.region
                               : node.content instanceof BuildingType block ? block.region : null;
        if (region == null) {
            region = content == null ? Core.atlas.find("select") : Core.atlas.find(content.name, "select");
        }
        return region;
    }

    private Button nodeView(TechNode node) {
        String name = name(node);
        TextureRegion region = icon(node);

        Image icon = new Image(region);
        icon.setScaling(Scaling.fit);
        Label nodeTitle = new Label(name);
        nodeTitle.setEllipsis(true);
        Bar progress = new Bar(() -> completed(node) ? 1f : 0f, Pal.light);

        Button button = new Button(Styles.buttondef);
        button.margin(8f, 10f, 8f, 10f);
        button.add(icon).size(Variable.iconMed).padRight(8f);
        button.add(nodeTitle).minWidth(0f).growX().left().row();
        button.add(progress).colspan(2).growX().height(6f).padTop(6f);
        button.update(() -> {
            // 选中态用整体染色表示，未解锁压暗
            button.setColor(node == pick ? Pal.light : Color.white);
            boolean ready = available(node);
            icon.setColor(ready ? Color.white : Color.lightGray);
            nodeTitle.setColor(completed(node) ? Color.white : ready ? Pal.light : Color.lightGray);
        });
        button.clicked(() -> {
            pick = node;
            panel();
        });
        return button;
    }

    /** 横向夹取：视图中心必须压在图上，图与窗口重叠不少于较小者的一半。 */
    static float clampPanX(float offset, float size, float view) {
        return Mathf.clamp(offset, view * 0.5f - size, view * 0.5f);
    }

    /** 纵向夹取：y 轴翻转，图的上边贴着 offset，范围与 {@link #clampPanX(float, float, float)} 对称。 */
    static float clampPanY(float offset, float size, float view) {
        return Mathf.clamp(offset, -view * 0.5f, size - view * 0.5f);
    }

    private static class Canvas extends Table {

        private TreeLayout graph;
        private float zoom = 1f, offsetX, offsetY;
        private boolean fitted;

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
            fitted = false;
            if (graph == null) {
                add("@techTree.empty").pad(12f);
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
            if (!fitted) {
                fit();
            }
            place();
        }

        /** 首次布局按窗口宽度自适应：科技树横向容易超屏，纵向靠平移/缩放补。 */
        private void fit() {
            if (graph == null || getWidth() <= 0f) {
                return;
            }
            fitted = true;
            zoom = Mathf.clamp(getWidth() / graph.getWidth(), 0.2f, 1f);
            offsetX = (getWidth() - graph.getWidth() * zoom) * 0.5f;
            offsetY = 0f;
        }

        private void zoom(float factor, float fromX, float fromY, float toX, float toY) {
            float next = Mathf.clamp(zoom * factor, 0.2f, 2.5f);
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
            offsetX = clampPanX(offsetX, scaledWidth, getWidth());
            offsetY = clampPanY(offsetY, scaledHeight, getHeight());
            graph.setScale(zoom);
            graph.setPosition(offsetX, getHeight() + offsetY - graph.getHeight());
        }
    }
}
