package caliniya.vergvoke.ui.windows;

import arc.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.ui.*;
import caliniya.vergvoke.world.blocks.function.*;

/** 已选单位在仓库附近存取物品。 */
public class ContainerWindow extends Window {

    private final Building build;
    private final Container type;
    private final int id;
    private final IntSet shown = new IntSet();

    public ContainerWindow(Building build) {
        super(build.type.localizedName);
        this.build = build;
        type = (Container) build.type;
        id = build.id;
        main.update(() -> {
            if (!valid()) {
                remove();
                return;
            }
            for (var item : Contents.items) {
                if (shown.contains(item.id) != (build.item.getAmount(item) > 0)) {
                    main(main);
                    break;
                }
            }
        });
    }

    private boolean valid() {
        return build.id == id && type.available(build) && build.team == Game.team;
    }

    @Override
    public void main(Table t) {
        t.clearChildren();
        shown.clear();
        if (!valid()) {
            return;
        }
        t.defaults().pad(4);
        t.label(() -> valid() ? Core.bundle.format("container.load", build.item.total(), build.item.capacity) : "")
                .colspan(4).left().row();
        t.add("@container.hint").wrap().growX().colspan(4).row();
        for (var item : Contents.items) {
            if (build.item.getAmount(item) <= 0) {
                continue;
            }
            shown.add(item.id);
            if (item.icon != null) {
                t.image(item.icon).size(28).get().setScaling(Scaling.fit); 
            }else {
                t.add().size(28);
            }
            t.label(() -> item.localizedName + ": " + (valid() ? build.item.getAmount(item) : 0)).growX().left();
            t.add(new Button("@container.deposit", () -> {
                         if (valid()) {
                             for (Unit u : CommandData.checkedUnits) {
                                 type.deposit(build, u, item, Integer.MAX_VALUE);
                             }
                         }
                     })).height(36);
            t.add(new Button("@container.withdraw", () -> {
                         if (valid()) {
                             for (Unit u : CommandData.checkedUnits) {
                                 type.withdraw(build, u, item, Integer.MAX_VALUE);
                             }
                         }
                     })).height(36).row();
        }
        if (shown.isEmpty()) {
            t.add("@container.empty").colspan(4).left().pad(8);
        }
    }
}
