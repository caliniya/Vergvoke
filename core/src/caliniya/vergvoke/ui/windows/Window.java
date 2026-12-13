package caliniya.vergvoke.ui.windows;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.input.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import caliniya.vergvoke.core.meta.ui.*;
import caliniya.vergvoke.ui.Button;

public class Window {

    public Table window;
    ///缩放的标记
    private Element grip;

    // 当前打开的窗口：绘制时按 scene 顺序判断谁盖住谁
    private static final Ar<Window> open = new Ar<>();
    private static Window focused;
    private static final int maxParts = 64;
    // 遮挡裁剪：窗口矩形减去上层窗口后剩下的块，每块各自用 scissor 绘制
    private Rect[] parts = new Rect[maxParts], partsNext = new Rect[maxParts];
    private final Rect occ = new Rect(), scissor = new Rect();
    private int partCount;
    public Table main, top, low;
    // 最小尺寸：pack 自适应后的下限，内容少时不会缩得更小。
    // 全局兜底下限是屏幕宽/高的 3/7（见 build()），这里设置的更大值会覆盖默认下限。
    public float w = 400f, h = 300f;
    public float maxOut = 0.6f; // 允许80%移出屏幕
    public String title = "Window";

    /**
     * s
     * 是否全屏：true 时窗口铺满整个屏幕（忽略 {@link #maxExpand} 与最小尺寸）。
     */
    public boolean fullscreen = false;

    /**
     * 非全屏时窗口最大扩张到屏幕宽/高的比例（0~1，默认 60%）。
     */
    public float maxExpand = 0.6f;

    /**
     * 是否显示全屏切换按钮（默认打开；某些小弹窗如暂停菜单/进度条可关闭）。
     */
    public boolean showFullButton = true;

    /**
     * 是否为模态窗口。模态窗口会显示暗色遮罩并阻断背景所有输入。
     */
    public boolean modal = false;

    /**
     * 模态遮罩层，仅 modal=true 时使用
     */
    public Table modalOverlay;

    /**
     * 遮罩透明度，0=完全透明，1=完全不透明。默认 0.5
     */
    public float modalAlpha = 0.5f;

    public Window() {
        this("");
    }

    public Window(String titleText) {
        this.title = titleText;
        // 容器
        main = new Table();
        top = new Table();
        low = new Table();
        for (int i = 0; i < maxParts; i++) {
            parts[i] = new Rect();
            partsNext[i] = new Rect();
        }
    }

    /// 当前存在的模态窗口（build 时登记，remove 时移除）
	private static final Ar<Window> modals = new Ar<>();

    /**
     * 界面上是否存在可见的模态窗口（输入层用它屏蔽背景输入）。
     */
    public static boolean hasModal() {
        for (Window w : modals) {
            // visible 标记可能被外部关掉（如暂停窗进宇宙视图时），removed 的窗口 parent 为 null
            if (w.window != null && w.window.visible && w.window.parent != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * 链式设置模态
     */
    public Window modal(boolean modal) {
        this.modal = modal;
        return this;
    }

    /**
     * 链式设置遮罩透明度
     */
    public Window modalAlpha(float alpha) {
        this.modalAlpha = alpha;
        return this;
    }

    public void build() {
        if (window != null) {
            window.remove();
        }
        if (modalOverlay != null) {
            modalOverlay.remove();
        }

        main.clearChildren();
        top.clearChildren();
        low.clearChildren();

        window = new Table() {
            @Override
            public void layout() {
                super.layout();
                if (grip != null) {
                    grip.setPosition(getWidth() - grip.getWidth(), 0f);
                }
            }

            @Override
            public void draw() {
                // 无遮挡走正常路径；有遮挡则只画未被上层窗口覆盖的块
                int count = cut(this);
                boolean active = focused == Window.this;
                if (count < 0) {
                    super.draw();
                    border(this, active);
                    return;
                }
                for (int i = 0; i < count; i++) {
                    if (pushClip(parts[i])) {
                        super.draw();
                        border(this, active); // 与内容同裁剪，切口处自然断开
                        popClip();
                    }
                }
            }
        };
        grip = grip();
        window.addChild(grip);

        // 点击窗口任意位置即置顶（拖动标题栏之外的交互也能拿焦点）
        window.addCaptureListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button) {
                focus();
                return false;
            }

            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                Scene scene = window.getScene();
                Element over = scene.hit(event.stageX, event.stageY, true);
                if (over == null || !over.isDescendantOf(event.targetActor)) {
                    event.stop();
                    scene.setScrollFocus(null);
                }
                return false;
            }
        });
        if (!fullscreen) {
            window.setSize(w, h);
        }

        // 观感测试：所有窗口统一使用 Window-2 贴图
        window.setBackground(Core.atlas.drawable("Window-2"));

        window.touchable = Touchable.enabled;
        window.cullable = true;

        // --- 模态遮罩 ---
        if (modal) {
            // 画完把颜色复位：否则黑色会残留到下一帧的世界渲染里（星图会被整体压暗）
            modalOverlay = new Table() {
                @Override
                public void draw() {
                    super.draw();
                    Draw.color();
                }
            };
            modalOverlay.setFillParent(true);
            modalOverlay.touchable = Touchable.enabled;

            // 暗色半透明背景
            modalOverlay.setBackground(Core.atlas.getDrawable("white"));
            modalOverlay.setColor(0, 0, 0, modalAlpha);

            // 拦截所有点击，阻止穿透到背景
            modalOverlay.addListener(
                    new InputListener() {
                @Override
                public boolean touchDown(
                        InputEvent event, float x, float y, int pointer, arc.input.KeyCode button) {
                    return true;
                }
            });

            Core.scene.add(modalOverlay);
        }

        top(top);
        main(main);
        low(low);
        Element content = createContent();

        Table titleTable = new Table();
        Label titleLabel = new Label(title);
        titleLabel.setColor(Color.white);

        // 拖动监听
        titleLabel.addListener(
                new InputListener() {
            float grabX, grabY;

            @Override
            public boolean touchDown(
                    InputEvent event, float x, float y, int pointer, arc.input.KeyCode button) {
                grabX = event.stageX - window.x;
                grabY = event.stageY - window.y;
                window.toFront();
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                float newX = event.stageX - grabX;
                float newY = event.stageY - grabY;

                float parentWidth = Core.scene.getWidth();
                float parentHeight = Core.scene.getHeight();
                float winW = window.getWidth();
                float winH = window.getHeight();
                float minX = -winW * maxOut;
                float minY = -winH * maxOut;
                float maxX = parentWidth - winW * (1 - maxOut);
                float maxY = parentHeight - winH * (1 - maxOut);

                window.setPosition(Mathf.clamp(newX, minX, maxX), Mathf.clamp(newY, minY, maxY));
            }
        });

        titleTable.add(titleLabel).growX().fillX().left().padLeft(10f);

        // 全屏切换按钮（可选，默认显示）：全屏 ↔ 还原为最大 60%
        if (showFullButton) {
            Button fullBtn
                   = new Button(
                            fullscreen ? "@window.restore" : "@window.fullscreen",
                            () -> {
                                fullscreen = !fullscreen;
                                build();
                            });
            // 与关闭按钮保持间隔
            titleTable.add(fullBtn).padRight(5f).align(Align.topRight);
        }

        Button closeBtn = new Button("@close", () -> remove());
        titleTable.add(closeBtn).align(Align.topRight);

        // --- 组装窗口 ---
        window.add(titleTable).growX();
        window.row();

        window.image().color(Color.valueOf("03ECEDFF")).fillX().height(1f);
        window.row();

        window.add(top).growX().top();
        window.row();
        window.add(content).grow().pad(10f);
        window.row();
        window.add(low).growX().bottom();

        Core.scene.add(window);
        if (modal) {
            placeOverlay();
        }
        if (!open.contains(this)) {
            open.add(this);
        }

        // 模态登记：供输入层 hasModal() 查询（visible 标记由各处自行控制）
        if (modal && !modals.contains(this)) {
            modals.add(this);
        }

        if (fullscreen) {
            window.setSize(Core.scene.getWidth(), Core.scene.getHeight());
        } else {
            float maxW = Core.scene.getWidth() * maxExpand;
            float maxH = Core.scene.getHeight() * maxExpand;
            float minW = Math.min(Math.max(w, Core.scene.getWidth() * 3f / 7f), maxW);
            float minH = Math.min(Math.max(h, Core.scene.getHeight() * 3f / 7f), maxH);
            window.pack();
            float finalW = Mathf.clamp(window.getWidth(), minW, maxW);
            float finalH = Mathf.clamp(window.getHeight(), minH, maxH);
            window.setSize(finalW, finalH);
        }
        window.validate();

        // 初始居中（使用最终尺寸）
        window.setPosition(
                (Core.scene.getWidth() - window.getWidth()) / 2,
                (Core.scene.getHeight() - window.getHeight()) / 2);
        focus();
    }

    /**
     * 右下角缩放手柄：拖拽改窗口尺寸，全屏时隐藏。
     */
    private Element grip() {
        Table handle = new Table() {
            @Override
            public void draw() {
                float size = getWidth(), x = this.x + size, y = this.y;
                Draw.color(Pal.lightDark);
                Lines.stroke(Scl.scl(2f));
                for (int i = 1; i <= 3; i++) {
                    float k = size * i / 4f;
                    Lines.line(x - k, y + Scl.scl(2f), x - Scl.scl(2f), y + k);
                }
                Draw.color();
            }
        };
        handle.setSize(Scl.scl(18f));
        handle.touchable = Touchable.enabled;
        handle.visible = !fullscreen;
        handle.addListener(new InputListener() {
            float startX, startY, startW, startH, top;

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button) {
                if (fullscreen) {
                    return false;
                }
                focus();
                startX = event.stageX;
                startY = event.stageY;
                startW = window.getWidth();
                startH = window.getHeight();
                top = window.y + startH; // 标题栏那条边固定不动
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                float minW = Scl.scl(220f), minH = Scl.scl(140f);
                float width = Mathf.clamp(startW + event.stageX - startX, minW, Core.scene.getWidth());
                float height = Mathf.clamp(startH - (event.stageY - startY), minH, Core.scene.getHeight());
                window.setSize(width, height);
                // 尺寸以左下角为锚点，改完要把顶边拉回原位，等于让右下角跟着鼠标走
                window.setPosition(window.x, top - height);
                w = width;
                h = height;
            }
        });
        return handle;
    }

    /**
     * 遮罩紧贴窗口下方；不用 update 自同步——不可见元素不会被 act()，会把自己永久关掉。
     */
    private void placeOverlay() {
        if (modalOverlay == null || window == null || window.parent == null) {
            return;
        }
        Group parent = window.parent;
        if (modalOverlay.parent == parent) {
            parent.removeChild(modalOverlay, false);
        }
        parent.addChildBefore(window, modalOverlay);
        modalOverlay.visible = window.visible;
    }

    /**
     * 隐藏窗口与遮罩。
     */
    public void hide() {
        unfocus();
        if (window != null) {
            window.visible = false;
        }
        if (modalOverlay != null) {
            modalOverlay.visible = false;
        }
    }

    /**
     * 显示窗口与遮罩。
     */
    public void show() {
        if (window != null) {
            window.visible = true;
            focus();
        }
        if (modalOverlay != null) {
            modalOverlay.visible = true;
        }
        placeOverlay();
    }

    /**
     * 激活窗口并将其置顶，不改变内容。
     */
    public void focus() {
        if (window != null && window.visible && window.parent != null) {
            if (focused != null && focused != this) {
                focused.unfocus();
            }
            focused = this;
            window.toFront();
        }
    }

    public static void unfocusOutside(Element target) {
        if (focused != null && (target == null || !target.isDescendantOf(focused.window))) {
            focused.unfocus();
        }
    }

    private void unfocus() {
        if (focused == this) {
            focused = null;
        }
        Scene scene = window == null ? null : window.getScene();
        if (scene == null) {
            return;
        }
        Element scroll = scene.getScrollFocus(), keyboard = scene.getKeyboardFocus();
        if (scroll != null && scroll.isDescendantOf(window)) {
            scene.setScrollFocus(null);
        }
        if (keyboard != null && keyboard.isDescendantOf(window)) {
            scene.setKeyboardFocus(null);
        }
    }

    public void remove() {
        unfocus();
        modals.remove(this);
        open.remove(this);
        if (window != null) {
            window.remove();
        }
        if (modalOverlay != null) {
            modalOverlay.remove();
            modalOverlay = null;
        }
        top.remove();
        main.remove();
        low.remove();
    }

    /**
     * 用上层窗口的矩形切割本窗口矩形，结果写入 {@link #parts}。无实际重叠返回 -1。
     */
    private int cut(Table self) {
        Scene scene = Core.scene;
        if (scene == null || self.parent == null) {
            return -1;
        }
        Ar<Element> kids = scene.root.getChildren();
        int mine = kids.indexOf(self);
        if (mine < 0) {
            return -1;
        }

        partCount = 1;
        parts[0].set(self.x, self.y, self.getWidth(), self.getHeight());
        boolean hit = false;

        for (int w = 0; w < open.size; w++) {
            Window other = open.get(w);
            Table above = other.window;
            if (other == this || above == null || !above.visible || above.parent == null) {
                continue;
            }
            int idx = kids.indexOf(above);
            if (idx < mine) {
                continue; // 在下层，不遮挡
            }
            occ.set(above.x, above.y, above.getWidth(), above.getHeight());
            int next = 0;
            for (int i = 0; i < partCount; i++) {
                if (next + 5 > maxParts) { // 块表将溢出，丢掉剩余块（极端多层叠）
                    break;
                }
                Rect r = parts[i];
                float right = r.x + r.width, top = r.y + r.height;
                float x1 = Math.max(r.x, occ.x), y1 = Math.max(r.y, occ.y);
                float x2 = Math.min(right, occ.x + occ.width), y2 = Math.min(top, occ.y + occ.height);
                if (x2 <= x1 || y2 <= y1) { // 无交集，整块保留
                    put(partsNext, next++, r.x, r.y, r.width, r.height);
                    continue;
                }
                hit = true;
                // 交集之外最多剩 4 条：下、上、左、右
                if (y1 > r.y) {
                    put(partsNext, next++, r.x, r.y, r.width, y1 - r.y);
                }
                if (y2 < top) {
                    put(partsNext, next++, r.x, y2, r.width, top - y2);
                }
                if (x1 > r.x) {
                    put(partsNext, next++, r.x, y1, x1 - r.x, y2 - y1);
                }
                if (x2 < right) {
                    put(partsNext, next++, x2, y1, right - x2, y2 - y1);
                }
                if (next >= maxParts) {
                    break;
                }
            }
            partCount = next;
            Rect[] swap = parts;
            parts = partsNext;
            partsNext = swap;
        }
        return hit ? partCount : -1;
    }

    /**
     * 窗口描边：有焦点时用亮色，其余用暗色。
     */
    private void border(Table self, boolean focused) {
        Draw.color(focused ? Pal.light : Pal.lightDeepDark);
        Lines.stroke(Scl.scl(2f));
        Lines.rect(self.x, self.y, self.getWidth(), self.getHeight());
        Draw.color();
    }

    private static void put(Rect[] into, int index, float x, float y, float width, float height) {
        into[index].set(x, y, width, height);
    }

    private boolean pushClip(Rect area) {
        Core.scene.calculateScissors(area, scissor);
        return ScissorStack.push(scissor);
    }

    private void popClip() {
        ScissorStack.pop();
    }

    protected Element createContent() {
        return createScrollPane();
    }

    protected ScrollPane createScrollPane() {
        ScrollPane pane = new ScrollPane(main);
        pane.setFadeScrollBars(true);
        return pane;
    }

    // 应该通过覆写这三个方法来实现内容
    public void main(Table t) {
    }

    public void top(Table t) {
    }

    public void low(Table t) {
    }
}
