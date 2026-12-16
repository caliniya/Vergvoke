package caliniya.vergvoke.content;

import caliniya.vergvoke.campaign.*;

public class Campaigns {

    public static void load() {
        Campaign.stages.clear();
        CampaignStage demo = new CampaignStage("demo", "前线", Stars.demo, "test");
        TechTree tree = demo.tree;
        TechTree.Type combat = Techs.populate(tree);
        demo.start = tree.mission(demo.missions, "start", Stars.demo.getNode("start"), "a1");
        TechNode hull = tree.root(combat, "hull", "舰体强化").requires(demo.start);
        TechNode mid = tree.mission(demo.start, "mid", Stars.demo.getNode("mid"), "a2");
        tree.mission(mid, "boss", Stars.demo.getNode("boss"), "a3").requires(hull);
        Campaign.stages.add(demo);

        CampaignStage border = new CampaignStage("border", "边境", Stars.border, "test");
        border.previous = demo;
        TechTree.Type borderCombat = Techs.populate(border.tree);
        border.start = border.tree.mission(border.missions, "start", Stars.border.getNode("station"), "a3");
        border.tree.root(borderCombat, "hull", "护航强化").requires(border.start);
        Campaign.stages.add(border);
        Campaign.loadProgress();
    }
}
