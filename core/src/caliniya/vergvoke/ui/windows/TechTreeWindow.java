package caliniya.vergvoke.ui.windows;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.scene.style.*;
import arc.scene.ui.Button;
import arc.scene.ui.*;
import arc.scene.ui.ScrollPane.ScrollPaneStyle;
import arc.scene.ui.layout.*;
import arc.util.*;
import caliniya.vergvoke.*;
import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.campaign.*;
import caliniya.vergvoke.content.*;
import caliniya.vergvoke.core.meta.ui.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.ui.*;
import caliniya.vergvoke.ui.layout.*;

/**
 * 从左到右展开科技节点，可点击已解锁的节点进行研究。
 */
public class TechTreeWindow extends Window {

    public TechTreeWindow() {
        super("科技树");
        maxExpand = 0.85f;
    }

    @Override
    protected ScrollPane createScrollPane() {
        ScrollPaneStyle style = new ScrollPaneStyle(Styles.dataScroll);
        TextureRegion white = Core.atlas.find("white");
        style.hScroll = new NinePatchDrawable(new NinePatch(white, Pal.lightDeepDark));
        style.hScrollKnob = new NinePatchDrawable(new NinePatch(white, Pal.light));
        style.hScroll.setMinHeight(Scl.scl(8f));
        style.hScrollKnob.setMinHeight(Scl.scl(8f));
        style.hScrollKnob.setMinWidth(Scl.scl(24f));
        ScrollPane pane = new ScrollPane(main, style);
        pane.setFadeScrollBars(false);
        return pane;
    }

    @Override
    public void main(Table table) {
        table.clearChildren();
        table.top().left();
        TechTree tree = Techs.tree;
        if (tree == null || tree.root == null) {
            table.add("暂无科技").pad(12f);
            return;
        }

        table.add(new TreeLayout(tree.root, node -> node.children, node -> nodeView(tree, node),
                                 196f, 68f, Pal.lightDark));
    }

    private Button nodeView(TechTree tree, TechNode node) {
        ContentType content = node.content instanceof ContentType type ? type : null;
        String name = content == null ? node.name : content.localizedName;
        TextureRegion region = node.content instanceof UnitType unit ? unit.region
                               : node.content instanceof BuildingType block ? block.region : null;
        if (region == null) {
            region = content == null ? Core.atlas.find("select") : Core.atlas.find(content.name, "select");
        }

        Image icon = new Image(region);
        icon.setScaling(Scaling.fit);
        Label nodeTitle = new Label(name);
        nodeTitle.setEllipsis(true);
        Bar progress = new Bar(() -> node.researched ? 1f : 0f, Pal.light);

        Button button = new Button(Styles.buttondef);
        button.margin(8f, 10f, 8f, 10f);
        button.add(icon).size(Variable.iconMed).padRight(8f);
        button.add(nodeTitle).minWidth(0f).growX().left().row();
        button.add(progress).colspan(2).growX().height(6f).padTop(6f);
        button.setDisabled(!node.unlocked || node.researched);
        button.setDisabled(() -> !node.unlocked || node.researched);
        button.update(() -> {
            icon.setColor(node.unlocked ? Color.white : Color.lightGray);
            nodeTitle.setColor(node.researched ? Color.white : node.unlocked ? Pal.light : Color.lightGray);
        });
        button.clicked(() -> {
            if (node.unlocked && !node.researched) {
                tree.research(node.name);
            }
        });
        return button;
    }
}
