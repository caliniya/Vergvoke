package caliniya.vergvoke.editor;

import arc.*;
import arc.input.*;
import arc.math.*;
import arc.scene.*;
import arc.scene.event.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.game.data.*;

/** 由编辑画布接收输入，UI 操作不会穿透到地图。 */
public class EditorInput extends InputListener {
    private final MapEditor editor;
    private int pointer = -1, lastX = -1, lastY = -1;
    private float prevX, prevY;
    private boolean pan, erase;

    public EditorInput(MapEditor editor) {
        this.editor = editor;
    }

    public void update() {
        if (editor.view.modal != null || Core.scene.hasField()) return;
        if (Core.input.ctrl() && Core.input.keyTap(KeyCode.s)) editor.view.save();
        if (Core.input.keyTap(KeyCode.r)) editor.angle = (editor.angle + 1) % 4;
        if (Core.input.keyTap(KeyCode.escape)) editor.leave();
        float speed = 12f * editor.zoom * Math.min(arc.util.Time.delta, 3f);
        float dx = 0f, dy = 0f;
        if (Core.input.keyDown(KeyCode.a) || Core.input.keyDown(KeyCode.left)) dx -= speed;
        if (Core.input.keyDown(KeyCode.d) || Core.input.keyDown(KeyCode.right)) dx += speed;
        if (Core.input.keyDown(KeyCode.w) || Core.input.keyDown(KeyCode.up)) dy += speed;
        if (Core.input.keyDown(KeyCode.s) && !Core.input.ctrl() || Core.input.keyDown(KeyCode.down)) dy -= speed;
        editor.camera.position.add(dx, dy);
        editor.camera.update();
    }

    @Override
    public boolean touchDown(InputEvent event, float x, float y, int id, KeyCode button) {
        if (editor.busy || editor.view.modal != null || pointer != -1 || id > 0) return false;
        if (button != KeyCode.mouseLeft && button != KeyCode.mouseRight && button != KeyCode.mouseMiddle) return false;
        pointer = id;
        prevX = x;
        prevY = y;
        lastX = lastY = -1;
        pan = editor.tool == MapEditor.Tool.pan || button == KeyCode.mouseMiddle || Core.input.keyDown(KeyCode.space);
        erase = editor.tool == MapEditor.Tool.erase || button == KeyCode.mouseRight;
        Core.scene.setKeyboardFocus(event.listenerActor);
        Core.scene.setScrollFocus(event.listenerActor);
        if (!pan) paint(x, y, true);
        return true;
    }

    @Override
    public void touchDragged(InputEvent event, float x, float y, int id) {
        if (id != pointer || editor.busy || editor.view.modal != null) return;
        if (pan) {
            editor.camera.position.add(-(x - prevX) * editor.camera.width / Core.scene.getWidth(),
                    -(y - prevY) * editor.camera.height / Core.scene.getHeight());
            editor.camera.update();
        } else if (Core.scene.hit(event.stageX, event.stageY, true) == event.listenerActor) {
            paint(x, y, false);
        } else {
            lastX = lastY = -1;
        }
        prevX = x;
        prevY = y;
    }

    @Override
    public void touchUp(InputEvent event, float x, float y, int id, KeyCode button) {
        if (id == pointer) pointer = -1;
    }

    @Override
    public boolean mouseMoved(InputEvent event, float x, float y) {
        locate(x, y);
        return true;
    }

    @Override
    public void enter(InputEvent event, float x, float y, int id, Element from) {
        if (id == -1) Core.scene.setScrollFocus(event.listenerActor);
    }

    @Override
    public void exit(InputEvent event, float x, float y, int id, Element to) {
        if (id == -1) {
            editor.hoverX = editor.hoverY = -1;
            if (Core.scene.getScrollFocus() == event.listenerActor) Core.scene.setScrollFocus(null);
        }
    }

    @Override
    public boolean scrolled(InputEvent event, float x, float y, float ax, float ay) {
        if (!editor.busy && editor.view.modal == null) editor.zoom((float) Math.pow(1.15f, ay));
        return true;
    }

    private void locate(float x, float y) {
        float wx = editor.camera.position.x + (x / Core.scene.getWidth() - 0.5f) * editor.camera.width;
        float wy = editor.camera.position.y + (y / Core.scene.getHeight() - 0.5f) * editor.camera.height;
        editor.hoverX = Mathf.floor(wx / WorldData.TILE_SIZE);
        editor.hoverY = Mathf.floor(wy / WorldData.TILE_SIZE);
    }

    private void paint(float x, float y, boolean start) {
        locate(x, y);
        int tx = editor.hoverX, ty = editor.hoverY;
        if (!WorldData.world.isValidCoord(tx, ty)) {
            lastX = lastY = -1;
            return;
        }
        // 单位与建筑逐次点击放置，避免拖动时意外生成大量实体。
        if (editor.layer == CType.Unit || editor.layer == CType.Block) {
            if (start || erase && (lastX != tx || lastY != ty)) editor.apply(tx, ty, erase);
        } else if (lastX < 0) {
            editor.apply(tx, ty, erase);
        } else {
            int cx = lastX, cy = lastY, dx = Math.abs(tx - cx), dy = -Math.abs(ty - cy);
            int sx = cx < tx ? 1 : -1, sy = cy < ty ? 1 : -1, err = dx + dy;
            while (true) {
                editor.apply(cx, cy, erase);
                if (cx == tx && cy == ty) break;
                int twice = 2 * err;
                if (twice >= dy) { err += dy; cx += sx; }
                if (twice <= dx) { err += dx; cy += sy; }
            }
        }
        lastX = tx;
        lastY = ty;
    }
}
