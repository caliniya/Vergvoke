package caliniya.vergvoke.campaign;

import arc.func.*;
import arc.struct.*;
import caliniya.vergvoke.base.api.*;
import caliniya.vergvoke.world.stars.*;

/**
 * 科技树节点。
 *
 * <p>
 * 解锁条件：父节点和额外前置均已完成。结构（父子关系）由代码定义，节点可关联一个 {@link
 * TechNodeContent}（可空，纯策略节点无需内容）。
 */
public class TechNode {

    /**
     * 节点名（有内容时取 content.techName()）。
     */
    public final String id, name;
    public final StarNode star;
    public final String map;

    /**
     * 关联的内容（null = 纯策略节点，没有对应解锁内容）。
     */
    public final TechNodeContent content;

    /**
     * 由所在科技树定义的分类，与内容类型无关。
     */
    public final TechTree.Type type;

    /**
     * 树结构：父节点（null = 根节点）。
     */
    public final TechNode parent;

    /**
     * 树结构：子节点。
     */
    public final Ar<TechNode> children = new Ar<>();

    /**
     * 自身定义的前置节点（全部研究后，配合父节点解锁 → 本节点解锁）。
     */
    public final Ar<TechNode> requirements = new Ar<>();

    /**
     * 反向引用：依赖本节点的前置节点（便于遍历/展示）。
     */
    public final Ar<TechNode> dependents = new Ar<>();

    /**
     * 纯逻辑节点：不出现在科技树图上，只作为别人研究条件里的一条（例如“达到某条件”）。
     */
    public boolean logic;

    /**
     * 作为其他节点的前置时显示的文本；null = 用名称。纯逻辑节点（无 content）可用它给出可读条件。
     */
    public Prov<String> reqText;

    /**
     * 是否已解锁。
     */
    public boolean unlocked;

    /**
     * 是否已研究（进度）。
     */
    public boolean researched;

    TechNode(TechTree.Type type, TechNode parent, String id, String name, TechNodeContent content,
             StarNode star, String map) {
        this.type = type;
        this.parent = parent;
        this.id = id;
        this.name = name;
        this.content = content;
        this.star = star;
        this.map = map;
    }

    /**
     * 作为前置节点被别的节点引用时，详情面板里显示的内容。默认是节点名，纯逻辑节点可以覆盖成条件描述。
     */
    public TechNode logic() {
        logic = true;
        return this;
    }

    public String requirementText() {
        return reqText == null ? name : reqText.get();
    }

    /**
     * 设置前置展示文本（一次性字符串）。
     */
    public TechNode requirementText(String text) {
        reqText = () -> text;
        return this;
    }

    /**
     * 设置前置展示文本（动态，例如“当前 3/10”）。
     */
    public TechNode requirementText(Prov<String> text) {
        reqText = text;
        return this;
    }

    /**
     * 设置自身额外前置节点，并建立反向引用。
     */
    public TechNode requires(TechNode... nodes) {
        for (TechNode n : nodes) {
            requirements.add(n);
            n.dependents.add(this);
        }
        return this;
    }

    /**
     * 解锁条件：父节点已研究（或为根节点），且自身前置全部已研究。
     *
     * <p>
     * 语义：unlocked = 现在可以研究（可点研究按钮）；researched = 已研究完成。
     * 根节点无父节点，一开始就解锁；研究父节点后其子节点才解锁。
     */
    public boolean available() {
        return available(n -> n.researched);
    }

    /** 使用所属阶段的进度检查父节点和额外前置。 */
    public boolean available(Boolf<TechNode> completed) {
        if (parent != null && !completed.get(parent)) {
            return false;
        }
        for (TechNode r : requirements) {
            if (!completed.get(r)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 尝试研究：需要已解锁，成功则标记已研究并回调 content.onResearch()。
     */
    public boolean research() {
        if (!unlocked || researched || star != null) {
            return false;
        }
        researched = true;
        if (content != null) {
            content.onResearch();
        }
        return true;
    }

    @Override
    public String toString() {
        return name;
    }
}
