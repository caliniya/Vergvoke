package caliniya.vergvoke.editor;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.system.render.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.world.*;

/** 仅绘制可见瓦片，不创建整张地图的帧缓冲。 */
public class EditorRenderer {

    private final MapEditor editor;

    public EditorRenderer(MapEditor editor) {
        this.editor = editor;
    }

    public void draw() {
        if (editor.busy || WorldData.world == null) {
            return;
        }
        Camera cam = editor.camera;
        World w = WorldData.world;
        float ts = WorldData.TILE_SIZE;
        int x0 = Mathf.clamp(Mathf.floor((cam.position.x - cam.width / 2f) / ts), 0, w.W);
        int y0 = Mathf.clamp(Mathf.floor((cam.position.y - cam.height / 2f) / ts), 0, w.H);
        int x1 = Mathf.clamp(Mathf.ceil((cam.position.x + cam.width / 2f) / ts), 0, w.W);
        int y1 = Mathf.clamp(Mathf.ceil((cam.position.y + cam.height / 2f) / ts), 0, w.H);
        Draw.proj(cam);
        Draw.color(Color.darkGray);
        Fill.rect(w.W * ts / 2f, w.H * ts / 2f, w.W * ts, w.H * ts);
        Draw.color();
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                Floor f = w.getFloor(x, y);
                ENVBlock b = w.getENVBlock(x, y);
                if (f != null) {
                    Draw.rect(f.region, (x + 0.5f) * ts, (y + 0.5f) * ts, ts, ts);
                }
                if (b != null) {
                    Draw.rect(b.region, (x + 0.5f) * ts, (y + 0.5f) * ts, ts, ts);
                }
            }
        }
        if (editor.grid && editor.zoom <= 3f) {
            Draw.color(Color.gray, 0.4f);
            Lines.stroke(editor.zoom);
            for (int x = x0; x <= x1; x++) {
                Lines.line(x * ts, y0 * ts, x * ts, y1 * ts);
            }
            for (int y = y0; y <= y1; y++) {
                Lines.line(x0 * ts, y * ts, x1 * ts, y * ts);
            }
            Draw.color();
        }
        for (Building b : EntityArs.Building) {
            if (b.type != null && visible(b.x, b.y, b.size)) {
                b.draw();
            }
        }
        for (Unit u : EntityArs.Unit) {
            if (u.type != null && visible(u.x, u.y, u.size)) {
                u.type.draw(u);
                UnitRender.drawTeamTag(u, u.y + u.size);
            }
        }
        Draw.color(Color.lightGray);
        Lines.stroke(2f * editor.zoom);
        Lines.rect(0, 0, w.W * ts, w.H * ts);
        int hx = editor.hoverX, hy = editor.hoverY;
        if (editor.view.modal == null && w.isValidCoord(hx, hy) && editor.tool != MapEditor.Tool.pan) {
            Draw.color(editor.tool == MapEditor.Tool.erase ? Color.scarlet : Color.cyan);
            if (editor.layer == CType.Block && editor.tool == MapEditor.Tool.paint && editor.content instanceof BuildingType b) {
                Draw.color(b.canPlace(hx, hy, editor.angle) ? Color.cyan : Color.scarlet);
                int[] offsets = b.shapeOffsets == null ? null : BuildingType.getRotatedOffsets(editor.angle, b.shapeOffsets);
                if (offsets == null) {
                    Lines.rect(hx * ts, hy * ts, b.size * ts, b.size * ts);
                } else {
                    for (int i = 0; i < offsets.length; i += 2) {
                        Lines.rect((hx + offsets[i]) * ts, (hy + offsets[i + 1]) * ts, ts, ts);
                    }
                }
            } else {
                if (editor.layer == CType.Unit && editor.tool == MapEditor.Tool.paint && editor.content instanceof UnitType u) {
                    Draw.color(u.canPlace(hx, hy) ? Color.cyan : Color.scarlet);
                }
                Lines.rect(hx * ts, hy * ts, ts, ts);
            }
        }
        Draw.reset();
        Draw.flush();
    }

    private boolean visible(float x, float y, float size) {
        Camera c = editor.camera;
        return Math.abs(x - c.position.x) < c.width / 2f + size && Math.abs(y - c.position.y) < c.height / 2f + size;
    }
}
