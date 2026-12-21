package caliniya.vergvoke.ui.windows;

import arc.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.core.*;
import caliniya.vergvoke.core.meta.stat.*;
import caliniya.vergvoke.core.meta.ui.*;
import caliniya.vergvoke.type.*;
import caliniya.vergvoke.type.ability.*;
import caliniya.vergvoke.type.module.*;
import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.world.blocks.function.*;
import caliniya.vergvoke.ui.*;
import caliniya.vergvoke.ui.Button;

/** 基于实体的运行时窗口 */
public class EntityWindow extends Window {

    @SuppressWarnings("unused")
    private EntityWindow current;

    public Entity<?, ?> entity;

    public StatStack stat;

    public EntityWindow(Entity<?, ?> entity) {
        super(entity.type.localizedName);
        this.entity = entity;
        this.stat = new StatStack();
        main.update(this::checkStructure);
    }

    private int enhancementCount = -1;
    private int inventorySignature = Integer.MIN_VALUE;

    private void checkStructure() {
        if (entity == null || entity.type == null) {
            return;
        }
        int signature = inventorySignature();
        if (entity.enhancements.size != enhancementCount || signature != inventorySignature) {
            inventorySignature = signature;
            main(main);
        }
    }

    private int inventorySignature() {
        ItemModule module = entity instanceof Unit u ? u.item
                : entity instanceof Building b ? b.item : null;
        if (module == null) return 0;
        int result = module.total();
        for (var item : Contents.items) {
            if (module.getAmount(item) > 0) result = result * 31 + item.id;
        }
        return result;
    }

    @Override
    public void main(Table t) {
        if (entity == null || entity.type == null) {
            return;
        }
        stat.clear();
        t.clearChildren();
        entity.stat(stat);
        for (Enhancement enh : entity.enhancements) {
            enh.type.stats(stat);
        }

        stat.each(
                d -> {
                    if (d.data == null || d.data.trim().isEmpty()) {
                        return;
                    }
                    if (d.stat != null && d.valueMax > 0f) {
                        Table row = new Table();
                        row.left();
                        Label l = new Label(d::getData);
                        row.add(l).left();
                        row.add(new Bar(() -> d.value / d.valueMax, Pal.light)).size(250f, 6f).padLeft(8f);
                        t.add(row).left().padBottom(2f);
                    } else {
                        t.add(new Label(d::getData)).left().padBottom(2).align(Align.left);
                    }
                    t.row();
                });

        // 可开关模组 + 能力（带开关按钮）
        t.add().height(8f).row();
        for (Enhancement enh : entity.enhancements) {
            Table row = new Table();
            row.left();
            row.add("[gray]" + enh.type.localizedName + "[]").left().pad(2f);
            row.add(
                    new Button(
                            enh.enabled
                            ? Core.bundle.get("disable")
                            : Core.bundle.get("enable"),
                            () -> enh.setEnabled(!enh.enabled))
                            .set(
                                    b -> b.text.setText(
                                            () -> Core.bundle.get(
                                                    enh.enabled
                                                    ? "disable"
                                                    : "enable"))))
                    .size(64f, 36f)
                    .padLeft(6f);
            t.add(row).growX().left().row();
        }
        for (Ability a : entity.abilities) {
            if (!a.toggleable) {
                continue;
            }
            Table row = new Table();
            row.left();
            row.add(a.localizedName).left().pad(2f);
            row.add(
                    new Button(
                            a.enabled
                            ? Core.bundle.get("disable")
                            : Core.bundle.get("enable"),
                            () -> a.setEnabled(!a.enabled))
                            .set(
                                    b -> b.text.setText(
                                            () -> Core.bundle.get(
                                                    a.enabled
                                                    ? "disable"
                                                    : "enable"))))
                    .size(64f, 36f)
                    .padLeft(6f);
            t.add(row).growX().left().row();
        }

        addInventory(t);

        enhancementCount = entity.enhancements.size;
    }

    private void addInventory(Table t) {
        ItemModule inventory = entity instanceof Unit u ? u.item
                : entity instanceof Building b ? b.item : null;
        if (inventory == null) return;
        t.add().height(10f).row();
        t.image(Styles.divider, Pal.light).height(2f).growX().colspan(4).row();
        t.label(() -> Core.bundle.format("container.load", inventory.total(), inventory.capacity))
                .left().colspan(4).padTop(4f).padBottom(4f).row();
        boolean any = false;
        for (var item : Contents.items) {
            int amount = inventory.getAmount(item);
            if (amount <= 0) continue;
            any = true;
            Table row = new Table();
            row.left();
            if (item.icon != null) row.image(item.icon).size(28f).get().setScaling(Scaling.fit);
            else row.add().size(28f);
            row.label(() -> item.localizedName + ": " + inventory.getAmount(item)).growX().left().padLeft(6f);
            row.add(new Button("@container.deposit", () -> transfer(item, true))).height(32f).padLeft(6f);
            row.add(new Button("@container.withdraw", () -> transfer(item, false))).height(32f).padLeft(4f);
            t.add(row).growX().left().colspan(4).padBottom(2f).row();
        }
        if (!any) t.add("@container.empty").left().colspan(4).row();
    }

    private void transfer(caliniya.vergvoke.type.type.ItemType item, boolean deposit) {
        Unit actor = entity instanceof Unit u ? u : firstCheckedUnit();
        if (actor == null) return;
        Building building;
        if (entity instanceof Building selected && selected.type instanceof Container) {
            building = selected;
        } else {
            building = Container.find(actor, item, deposit, actor.buildRange);
        }
        if (building == null || !(building.type instanceof Container container)) return;
        if (deposit) container.deposit(building, actor, item, Integer.MAX_VALUE);
        else container.withdraw(building, actor, item, Integer.MAX_VALUE);
        main(main);
    }

    private Unit firstCheckedUnit() {
        for (Unit u : CommandData.checkedUnits) {
            if (u != null && u.team == Game.team) return u;
        }
        return null;
    }

    @Override
    public void low(Table t) {
        t.add(new Button("详细信息", () -> {
                     if (entity != null && entity.type != null) {
                         UI.openDataWindow(entity.type.stat);
                     }
                 })).size(128f, 36f).padBottom(6f);
    }

}
