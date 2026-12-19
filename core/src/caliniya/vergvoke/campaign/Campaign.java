package caliniya.vergvoke.campaign;

import arc.*;
import arc.files.*;
import arc.struct.*;
import arc.util.*;
import caliniya.vergvoke.core.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.io.*;

public class Campaign {

    public static final Ar<CampaignStage> stages = new Ar<>();

    private static ProgressData progress = new ProgressData();
    private static CampaignStage activeStage;
    private static TechNode activeMission;
    private static boolean loading;

    public static void loadProgress() {
        progress = ProgressIO.load();
    }

    public static CampaignStage activeStage() {
        return activeStage;
    }

    /** 主菜单打开注册顺序中第一个已解锁、尚未通关的星域。 */
    public static CampaignStage resumeStage() {
        CampaignStage last = null;
        for (CampaignStage stage : stages) {
            if (!available(stage)) continue;
            if (!cleared(stage)) return stage;
            last = stage;
        }
        return last;
    }

    public static boolean available(CampaignStage stage) {
        return stage.previous == null || cleared(stage.previous);
    }

    public static boolean cleared(CampaignStage stage) {
        return progress.cleared(stage.id);
    }

    public static boolean completed(CampaignStage stage, TechNode node) {
        return progress.completed(stage.id, node.id);
    }

    public static boolean available(CampaignStage stage, TechNode node) {
        return stage.tree.get(node.id) == node && available(stage)
                && (completed(stage, node) || node.available(req -> completed(stage, req)));
    }

    public static boolean research(CampaignStage stage, TechNode node) {
        if (node.star != null || node.logic || !available(stage, node) || !complete(stage, node)) return false;
        if (node.content != null) node.content.onResearch();
        return true;
    }

    public static boolean completeMission() {
        return !loading && activeMission != null && complete(activeStage, activeMission);
    }

    private static boolean complete(CampaignStage stage, TechNode node) {
        if (!progress.complete(stage.id, node.id)) return false;
        if (ProgressIO.save(progress)) return true;
        progress.undo(stage.id, node.id);
        return false;
    }

    private static Fi saveFile(CampaignStage stage, TechNode node) {
        return Core.settings.getDataDirectory().child("campaign/" + stage.id + "/map/" + node.id + ".veac");
    }

    public static boolean hasSave(CampaignStage stage, TechNode node) {
        return saveFile(stage, node).exists();
    }

    public static boolean saveMission() {
        if (loading || activeMission == null) return false;
        DataIO.setSave(saveFile(activeStage, activeMission), null);
        return true;
    }

    public static boolean enter(CampaignStage stage, TechNode node) {
        if (loading || node.star == null || !available(stage, node)) return false;
        Fi file = mapFile(stage, node);
        if (!file.exists()) {
            Log.warn("Campaign map not found: @", file.path());
            return false;
        }
        load(stage, node, file);
        return true;
    }

    /** 记录当前星域通关，并进入相邻星域的起始关卡。 */
    public static boolean advance(CampaignStage next) {
        CampaignStage from = activeStage;
        if (loading || from == null || next.previous != from || !stages.contains(next)) return false;

        TechNode start = next.start;
        if (start == null || start.star == null || next.tree.get(start.id) != start
                || !start.available(req -> completed(next, req))) return false;
        Fi file = mapFile(next, start);
        if (!file.exists()) {
            Log.warn("Campaign map not found: @", file.path());
            return false;
        }

        if (progress.clearStage(from.id) && !ProgressIO.save(progress)) {
            progress.undoClearStage(from.id);
            return false;
        }
        load(next, start, file);
        return true;
    }

    private static Fi mapFile(CampaignStage stage, TechNode node) {
        Fi local = saveFile(stage, node);
        return local.exists() ? local
                : Core.files.internal("campaign/" + stage.mapFolder + "/map/" + node.map + ".veac");
    }

    private static void load(CampaignStage stage, TechNode node, Fi file) {
        loading = true;
        Data.load(file, stage.stars, () -> {
            activeStage = stage;
            activeMission = node;
            loading = false;
        }, () -> loading = false);
    }

    /** 新地图进入前清除上一关的战役上下文。 */
    public static void leaveMission() {
        activeStage = null;
        activeMission = null;
    }
}
