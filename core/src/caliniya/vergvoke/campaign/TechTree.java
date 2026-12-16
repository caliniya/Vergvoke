package caliniya.vergvoke.campaign;

import arc.struct.*;
import arc.util.io.*;
import caliniya.vergvoke.base.api.*;
import caliniya.vergvoke.world.stars.*;

/**
 * 按科技分类组织根节点，解锁规则见 {@link TechNode#available()}。
 */
public class TechTree {

    public final Ar<TechNode> nodes = new Ar<>();
    private final ObjectMap<String, TechNode> byId = new ObjectMap<>();

    /**
     * 科技分类数组，顺序即界面标签顺序。
     */
    public final Ar<Type> roots = new Ar<>();

    public Type type(String name) {
        Type type = new Type(name);
        roots.add(type);
        return type;
    }

    public TechNode root(Type type, String name) {
        return root(type, name, name);
    }

    public TechNode root(Type type, String id, String name) {
        return add(type, null, id, name, null, null, null);
    }

    public TechNode root(Type type, TechNodeContent content) {
        return root(type, content.techName(), content);
    }

    public TechNode root(Type type, String id, TechNodeContent content) {
        return add(type, null, id, content.techName(), content, null, null);
    }

    public TechNode addChild(TechNode parent, String name) {
        return addChild(parent, name, name);
    }

    public TechNode addChild(TechNode parent, String id, String name) {
        return add(parent.type, parent, id, name, null, null, null);
    }

    public TechNode addChild(TechNode parent, TechNodeContent content) {
        return addChild(parent, content.techName(), content);
    }

    public TechNode addChild(TechNode parent, String id, TechNodeContent content) {
        return add(parent.type, parent, id, content.techName(), content, null, null);
    }

    public TechNode mission(Type type, String id, StarNode star, String map) {
        return add(type, null, id, star.localizedName, null, star, map);
    }

    public TechNode mission(TechNode parent, String id, StarNode star, String map) {
        return add(parent.type, parent, id, star.localizedName, null, star, map);
    }

    private TechNode add(Type type, TechNode parent, String id, String name, TechNodeContent content,
                         StarNode star, String map) {
        if (get(id) != null) throw new IllegalArgumentException("Duplicate tech node: " + id);
        TechNode node = new TechNode(type, parent, id, name, content, star, map);
        (parent == null ? type.roots : parent.children).add(node);
        nodes.add(node);
        byId.put(id, node);
        return node;
    }

    /**
     * 按 ID 查找节点，不存在返回 null。
     */
    public TechNode get(String id) {
        return byId.get(id);
    }

    /**
     * 刷新所有分类下的节点，额外前置可以跨分类。
     */
    public void updateUnlocks() {
        for (TechNode n : nodes) {
            n.unlocked = n.available();
        }
    }

    /**
     * 研究一个节点；节点不存在或未解锁时返回 false。
     */
    public boolean research(String name) {
        TechNode n = get(name);
        if (n == null) {
            return false;
        }
        boolean ok = n.research();
        updateUnlocks();
        return ok;
    }

    /**
     * 序列化进度：节点数 + [名称, 研究状态] × n。结构由代码定义，这里只存进度。
     */
    public void write(Writes w) {
        w.i(nodes.size);
        for (TechNode n : nodes) {
            w.str(n.id);
            w.bool(n.researched);
        }
    }

    /**
     * 读入存档进度：按名称恢复研究状态（节点需已由代码构建）。
     */
    public void read(Reads r) {
        int count = r.i();
        for (int i = 0; i < count; i++) {
            String name = r.str();
            boolean researched = r.bool();
            TechNode n = get(name);
            if (n != null) {
                n.researched = researched;
            }
        }
        updateUnlocks();
    }

    public static final class Type {

        public final String name;
        public final Ar<TechNode> roots = new Ar<>();

        private Type(String name) {
            this.name = name;
        }
    }
}
