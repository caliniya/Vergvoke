package caliniya.vergvoke.game.data;

import arc.struct.*;
import arc.util.io.*;

/** 战役进度按阶段和节点 ID 保存。 */
public class ProgressData {

    private final ObjectMap<String, ObjectSet<String>> stages = new ObjectMap<>();
    private final ObjectSet<String> clearedStages = new ObjectSet<>();

    public boolean cleared(String stage) {
        return clearedStages.contains(stage);
    }

    public boolean clearStage(String stage) {
        return clearedStages.add(stage);
    }

    public void undoClearStage(String stage) {
        clearedStages.remove(stage);
    }

    public boolean completed(String stage, String node) {
        ObjectSet<String> nodes = stages.get(stage);
        return nodes != null && nodes.contains(node);
    }

    public boolean complete(String stage, String node) {
        return stages.get(stage, ObjectSet::new).add(node);
    }

    public void undo(String stage, String node) {
        ObjectSet<String> nodes = stages.get(stage);
        if (nodes != null && nodes.remove(node) && nodes.size == 0) stages.remove(stage);
    }

    public void write(Writes w) {
        w.i(stages.size);
        for (var stage : stages) {
            w.str(stage.key);
            w.i(stage.value.size);
            for (String node : stage.value) w.str(node);
        }
        w.i(clearedStages.size);
        for (String stage : clearedStages) w.str(stage);
    }

    public void read(Reads r, boolean hasClearedStages) {
        stages.clear();
        clearedStages.clear();
        int count = r.i();
        for (int i = 0; i < count; i++) {
            String stage = r.str();
            int nodes = r.i();
            for (int n = 0; n < nodes; n++) complete(stage, r.str());
        }
        if (hasClearedStages) {
            int cleared = r.i();
            for (int i = 0; i < cleared; i++) clearStage(r.str());
        }
    }

    /** 旧测试界面的地图状态只属于 demo，解锁状态由前置重新计算。 */
    public void readLegacy(Reads r) {
        r.str();
        int count = r.i();
        for (int i = 0; i < count; i++) {
            String node = r.str();
            if ((r.ub() & 2) != 0) complete("demo", node);
        }
    }
}
