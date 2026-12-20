package caliniya.vergvoke.editor;

import arc.*;
import arc.files.*;
import arc.graphics.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.campaign.*;
import caliniya.vergvoke.core.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.io.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.world.*;

/** 编辑器独占当前世界，编辑期间不驱动游戏模拟。 */
public class MapEditor {
    public enum Tool { paint, erase, pan }

    public static final MapEditor it = new MapEditor();
    public final Camera camera = new Camera();
    public final EditorView view = new EditorView(this);
    public final EditorRenderer renderer = new EditorRenderer(this);
    public boolean active, busy, dirty, grid = true;
    public Tool tool = Tool.paint;
    public CType layer = CType.Floor;
    public ContentType content;
    public TeamType team = TeamType.Evoke;
    public int angle, hoverX = -1, hoverY = -1;
    public float zoom = 1f;
    public Fi file;
    public StringMap tags = new StringMap();
    public String status = "";
    private final ObjectMap<CType, ContentType> choices = new ObjectMap<>();

    public void enter() {
        if (active) return;
        Game.inGame = false;
        Events.fire(EventType.events.ThreadedStop);
        Campaign.leaveMission();
        active = true;
        create(100, 100, false);
    }

    public void create(int w, int h, boolean space) {
        if (busy) return;
        if (w < 1 || h < 1 || w > 1024 || h > 1024) {
            status = "Invalid map size (1-1024).";
            return;
        }
        if (WorldData.world != null) WorldData.clear();
        Entities.clearIDs();
        WorldData.initWorld(w, h, space);
        file = null;
        tags = new StringMap();
        tags.put("name", "Untitled");
        dirty = true;
        status = "";
        center();
        selectLayer(layer);
        view.build();
    }

    public void selectLayer(CType type) {
        layer = type;
        content = choices.get(type);
        if (content == null && !Contents.getByType(type).isEmpty()) {
            content = Contents.getByType(type).first();
        }
    }

    public void select(ContentType type) {
        content = type;
        choices.put(layer, type);
        tool = Tool.paint;
    }

    public void center() {
        World w = WorldData.world;
        float side = 230f * Core.graphics.getWidth() / Core.scene.getWidth();
        zoom = Mathf.clamp(Math.max(w.W * WorldData.TILE_SIZE / Math.max(100f, Core.graphics.getWidth() - side - 40f),
                w.H * WorldData.TILE_SIZE / Math.max(100f, Core.graphics.getHeight() - 160f)), 0.25f, 8f);
        camera.position.set(w.W * WorldData.TILE_SIZE / 2f - side * zoom / 2f,
                w.H * WorldData.TILE_SIZE / 2f - 20f * zoom);
        resize();
    }

    public void resize() {
        camera.resize(Core.graphics.getWidth() * zoom, Core.graphics.getHeight() * zoom);
        camera.update();
    }

    public void zoom(float factor) {
        zoom = Mathf.clamp(zoom * factor, 0.25f, 8f);
        resize();
    }

    public void update() {
        if (!busy && !Game.focusPaused) view.input.update();
    }

    /** 所有写操作都在主线程执行；保存期间冻结编辑。 */
    public void apply(int x, int y, boolean erase) {
        World w = WorldData.world;
        if (busy || !w.isValidCoord(x, y) || (!erase && content == null)) return;
        switch (layer) {
            case Floor -> {
                Floor f = erase ? null : (Floor) content;
                if (w.getFloor(x, y) == f) return;
                w.setFloor(x, y, f);
            }
            case ENVBlock -> {
                ENVBlock b = erase ? null : (ENVBlock) content;
                if (w.getENVBlock(x, y) == b) return;
                if (!erase && b.solid && w.hasBuilding(x, y)) {
                    status = text("conflict.environmentBuilding");
                    return;
                }
                ENVBlock old = w.getENVBlock(x, y);
                WorldData.setEnvBlock(x, y, b);
                if (!erase && !unitsFit(x, y, x, y)) {
                    WorldData.setEnvBlock(x, y, old);
                    status = text("conflict.groundUnit");
                    return;
                }
            }
            case Block -> {
                if (erase) {
                    Building b = w.getBuilding(x, y);
                    if (b == null) return;
                    b.remove();
                } else {
                    BuildingType b = (BuildingType) content;
                    Building placed = WorldData.placeBuilding(b, x, y, angle, team);
                    if (placed == null) {
                        status = text("conflict.buildingFootprint");
                        return;
                    }
                    int minX = x, minY = y, maxX = x + b.size - 1, maxY = y + b.size - 1;
                    if (placed.shapeOffsets != null) {
                        for (int i = 0; i < placed.shapeOffsets.length; i += 2) {
                            minX = Math.min(minX, x + placed.shapeOffsets[i]);
                            minY = Math.min(minY, y + placed.shapeOffsets[i + 1]);
                            maxX = Math.max(maxX, x + placed.shapeOffsets[i]);
                            maxY = Math.max(maxY, y + placed.shapeOffsets[i + 1]);
                        }
                    }
                    if (!unitsFit(minX, minY, maxX, maxY)) {
                        placed.remove();
                        status = text("conflict.groundUnit");
                        return;
                    }
                }
            }
            case Unit -> {
                float px = (x + 0.5f) * WorldData.TILE_SIZE, py = (y + 0.5f) * WorldData.TILE_SIZE;
                if (erase) {
                    Unit found = null;
                    float dist = Float.MAX_VALUE;
                    for (Unit u : EntityArs.Unit) {
                        float d = Mathf.dst2(px, py, u.x, u.y);
                        if (u.contains(px, py) && d < dist) {
                            found = u;
                            dist = d;
                        }
                    }
                    if (found == null) return;
                    found.remove();
                } else {
                    UnitType type = (UnitType) content;
                    if (!type.canPlace(x, y)) {
                        status = text("conflict.unitPlacement");
                        return;
                    }
                    for (Unit u : EntityArs.Unit) {
                        if (u.flying == type.flying && (int) (u.x / WorldData.TILE_SIZE) == x
                                && (int) (u.y / WorldData.TILE_SIZE) == y) return;
                    }
                    Unit u = type.create(team, px, py);
                    u.rotation = angle * 90f;
                    u.targetX = px;
                    u.targetY = py;
                }
            }
            default -> { return; }
        }
        dirty = true;
        status = "";
    }

    /** 障碍放下后复核附近单位，拒绝会使地面单位失去落脚位置的编辑。 */
    private boolean unitsFit(int minX, int minY, int maxX, int maxY) {
        for (Unit u : EntityArs.Unit) {
            if (u.flying) continue;
            int x = Mathf.floor(u.x / WorldData.TILE_SIZE), y = Mathf.floor(u.y / WorldData.TILE_SIZE);
            int size = Mathf.ceil(u.sizet), reach = size + RouteData.MAX_CAPABILITY;
            if (x + reach < minX || y + reach < minY || x - reach > maxX || y - reach > maxY) continue;
            if (!RouteData.canPass(x, y, size, u.capability)) return false;
        }
        return true;
    }

    public void open(Fi target) {
        if (busy) return;
        busy = true;
        status = text("loading");
        GameIO.submitIo(() -> {
            try {
                byte[] bytes = target.readBytes();
                caliniya.vergvoke.map.Map meta = GameIO.readMeta(target);
                if (meta == null) throw new ArcRuntimeException("Invalid map file");
                Core.app.post(() -> DataIO.load(bytes, null, () -> {
                    busy = false;
                    file = target;
                    tags = new StringMap(meta.tags);
                    dirty = false;
                    status = "";
                    center();
                    view.build();
                }, () -> {
                    busy = false;
                    create(100, 100, false);
                    status = "Could not restore map. A new map was created.";
                }, false));
            } catch (Throwable err) {
                Log.err("Editor open failed", err);
                Core.app.post(() -> {
                    busy = false;
                    status = "Could not open map: " + err.getMessage();
                });
            }
        });
    }

    public void save(Fi target, StringMap meta) {
        if (busy) return;
        busy = true;
        status = text("saving");
        // 世界与实体在后台序列化，回调前禁止编辑、换图和退出。
        DataIO.copy(target, meta, err -> {
            busy = false;
            if (err == null) {
                file = target;
                tags = new StringMap(meta);
                dirty = false;
                status = text("saved") + " " + target.name();
            } else {
                status = "Could not save map: " + err.getMessage();
            }
        });
    }

    /** 直接将当前编辑结果交给游戏，不写入地图文件。 */
    public void play() {
        if (!active || busy || view.modal != null) return;
        busy = true;
        try {
            Data.loadSystems();
            Core.camera.position.set(camera.position);
            active = false;
            Data.enter();
        } catch (Throwable err) {
            Log.err("Editor play failed", err);
            Game.inGame = false;
            Events.fire(EventType.events.ThreadedStop);
            active = true;
            view.build();
            status = text("playFailed");
        } finally {
            busy = false;
        }
    }

    public void leave() {
        if (busy) return;
        view.confirm(() -> {
            active = false;
            WorldData.clear();
            Entities.clearIDs();
            UI.Menu();
        });
    }

    public static String text(String key) {
        return Core.bundle.get("editor." + key);
    }
}
