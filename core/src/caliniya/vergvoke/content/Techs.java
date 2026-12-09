package caliniya.vergvoke.content;

import caliniya.vergvoke.campaign.*;

/**
 * 科技标签及其节点定义。
 */
public class Techs {

    public static TechTree tree;

    public static void load() {

        tree = new TechTree();

        TechTree.Type production = tree.type("生产科技");
        TechTree.Type combat = tree.type("战斗科技");

        TechNode base = tree.root(production, "base");
        TechNode turret = tree.root(combat, Blocks.testTurret).requires(base);
        tree.root(production, Blocks.TestBlock).requires(turret);
        tree.addChild(turret, UnitTypes.test);

        tree.updateUnlocks();
    }
}
