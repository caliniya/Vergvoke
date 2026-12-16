package caliniya.vergvoke.campaign;

import caliniya.vergvoke.world.stars.*;

public class CampaignStage {

    public final String id, name, mapFolder;
    public final StarMap stars;
    public final TechTree tree = new TechTree();
    public final TechTree.Type missions = tree.type("@campaign.missions");
    public CampaignStage previous;
    public TechNode start;

    public CampaignStage(String id, String name, StarMap stars) {
        this(id, name, stars, stars.name);
    }

    public CampaignStage(String id, String name, StarMap stars, String mapFolder) {
        this.id = id;
        this.name = name;
        this.stars = stars;
        this.mapFolder = mapFolder;
    }

    public TechNode mission(StarNode star) {
        for (TechNode node : tree.nodes) {
            if (node.star == star) return node;
        }
        return null;
    }
}
