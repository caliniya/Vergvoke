package caliniya.vergvoke.content;

import caliniya.vergvoke.campaign.*;

/**
 * 科技标签及其节点定义。
 *
 * <p>目前塞的是测试节点：覆盖多根、宽扇出、深链、单子节点、跨分类前置这几种结构。
 */
public class Techs {

    public static TechTree tree;

    public static void load() {
        tree = new TechTree();
        populate(tree);
    }

    /** 添加原有科技标签，节点归传入的科技树所有。 */
    public static TechTree.Type populate(TechTree tree) {
        TechTree.Type combat = tree.type("战斗科技");
        TechTree.Type production = tree.type("生产科技");
        TechTree.Type support = tree.type("辅助科技");

        // --- 战斗：战舰科技（根 1，深链 + 扇出）---
        TechNode n1 = tree.root(combat, "测试节点1");
        TechNode n2 = tree.addChild(n1, "测试节点2");
        TechNode n3 = tree.addChild(n2, "测试节点3");
        tree.addChild(n3, "测试节点4");
        tree.addChild(n3, "测试节点5");
        tree.addChild(n3, "测试节点6");
        TechNode n7 = tree.addChild(n2, "测试节点7");
        tree.addChild(n7, "测试节点8");
        tree.addChild(n7, "测试节点9");
        tree.addChild(n1, "测试节点10");

        // --- 战斗：炮塔科技（根 11）---
        TechNode n11 = tree.root(combat, "测试节点11");
        TechNode n12 = tree.addChild(n11, "测试节点12");
        tree.addChild(n12, "测试节点13");
        tree.addChild(n12, "测试节点14");
        TechNode n15 = tree.addChild(n11, "测试节点15");
        TechNode n16 = tree.addChild(n15, "测试节点16");
        tree.addChild(n16, "测试节点17");

        // --- 战斗：单节点根（无子）---
        tree.root(combat, "测试节点18");

        // --- 生产：深链 6 层 + 宽扇出 ---
        TechNode n19 = tree.root(production, "测试节点19");
        TechNode n20 = tree.addChild(n19, "测试节点20");
        TechNode n21 = tree.addChild(n20, "测试节点21");
        TechNode n22 = tree.addChild(n21, "测试节点22");
        TechNode n23 = tree.addChild(n22, "测试节点23");
        tree.addChild(n23, "测试节点24");
        tree.addChild(n20, "测试节点25");
        tree.addChild(n20, "测试节点26");
        TechNode n27 = tree.addChild(n19, "测试节点27");
        tree.addChild(n27, "测试节点28");
        tree.addChild(n27, "测试节点29");
        tree.addChild(n27, "测试节点30");
        tree.addChild(n27, "测试节点31");
        tree.addChild(n27, "测试节点32");
        tree.addChild(n27, "测试节点33");

        // --- 多前置 / 复合引用 ---
        // 41 同时需要两个分支的节点（跨分支复合引用），n3 因此被多处引用
        tree.addChild(n3, "测试节点40").requires(n7);
        tree.addChild(n3, "测试节点41").requires(n2, n11);
        // 纯逻辑节点：没有内容，条件全靠 requirementText，只作为别人前置列表里的一条
        TechNode logic = tree.root(production, "产能达标").requirementText("产能达到 100").logic();
        tree.addChild(n23, "测试节点42").requires(logic);
        tree.addChild(n23, "测试节点43").requires(logic, n3);

        // --- 辅助：跨分类前置 ---
        TechNode n34 = tree.root(support, "测试节点34").requires(n3);
        tree.addChild(n34, "测试节点35");
        TechNode n36 = tree.root(support, "测试节点36").requires(n11);
        tree.addChild(n36, "测试节点37");
        TechNode n38 = tree.root(support, "测试节点38").requires(n22);
        tree.addChild(n38, "测试节点39");

        tree.updateUnlocks();
        return combat;
    }
}
