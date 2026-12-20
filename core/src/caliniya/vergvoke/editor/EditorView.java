package caliniya.vergvoke.editor;

import arc.*;
import arc.files.*;
import arc.graphics.g2d.*;
import arc.scene.event.*;
import arc.scene.style.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.editor.MapEditor.Tool;
import static caliniya.vergvoke.editor.MapEditor.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.map.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.ui.Button;
import caliniya.vergvoke.ui.*;
import caliniya.vergvoke.world.*;

public class EditorView {

    private final MapEditor editor;
    public EditorInput input;
    public Table root, modal;
    private Table palette;
    private Drawable shade, dialogBg;

    public EditorView(MapEditor editor) {
        this.editor = editor;
    }

    public void build() {
        Core.scene.clear();
        modal = null;
        input = new EditorInput(editor);
        if (shade == null) {
            TextureRegionDrawable white = new TextureRegionDrawable(Core.atlas.find("white"));
            shade = white.tint(0f, 0f, 0f, 0.65f);
            dialogBg = white.tint(0.15f, 0.16f, 0.18f, 1f);
        }
        root = new Table();
        root.setFillParent(true);
        Core.scene.add(root);

        Table canvas = new Table();
        canvas.setFillParent(true);
        canvas.touchable = Touchable.enabled;
        canvas.addListener(input);
        root.addChild(canvas);

        Table top = new Table();
        top.setFillParent(true);
        top.top();
        top.table(Styles.background, bar -> {
              bar.defaults().height(42).pad(2);
              bar.add(new Button("@editor.new", () -> confirm(this::newMap)));
              bar.add(new Button("@editor.open", () -> confirm(this::open)));
              bar.add(new Button("@editor.save", this::save));
              bar.add(new Button("@editor.saveAs", this::saveAs));
              Button play = new Button("@map.play", editor::play);
              play.update(() -> play.setDisabled(editor.busy || modal != null));
              bar.add(play);
              bar.label(() -> editor.tags.get("name", "Untitled") + (editor.dirty ? " *" : "")).growX().left().padLeft(8);
              bar.add(new Button("@editor.back", editor::leave));
          }).growX();
        root.addChild(top);

        Table side = new Table();
        side.setFillParent(true);
        side.left().top().marginTop(52).marginBottom(90);
        side.table(Styles.background, panel -> {
               panel.defaults().growX().pad(3);
               panel.label(() -> text("tool") + ": " + text(editor.tool.name())).left();
               panel.row();
               panel.table(t -> {
                   for (Tool tool : Tool.values()) {
                       t.add(new Button("@editor." + tool.name(), () -> editor.tool = tool)).growX().height(38);
                   }
               });
               panel.row();
               panel.table(t -> {
                   int i = 0;
                   for (CType layer : new CType[]{CType.Floor, CType.ENVBlock, CType.Block, CType.Unit}) {
                       t.add(new Button("@editor.layer." + layer.name(), () -> {
                                    editor.selectLayer(layer);
                                    rebuildPalette();
                                })).growX().height(38);
                       if (++i % 2 == 0) {
                           t.row();
                       }
                   }
               });
               panel.row();
               panel.label(() -> text("layer." + editor.layer.name()) + ": "
                       + (editor.content == null ? "-" : editor.content.localizedName)).wrap().left();
               panel.row();
               palette = new Table();
               ScrollPane scroll = new ScrollPane(palette, Styles.dataScroll);
               scroll.setScrollingDisabled(true, false);
               panel.add(scroll).grow().minHeight(60);
               panel.row();
               panel.add(new Button(() -> {
                   TeamType[] teams = TeamType.values();
                   editor.team = teams[(editor.team.ordinal() + 1) % teams.length];
               }, "")).height(38).get().text.setText(() -> text("team") + ": " + editor.team.localizedName());
               panel.row();
               panel.add(new Button(() -> editor.angle = (editor.angle + 1) % 4, "")).height(38)
                       .get().text.setText(() -> text("rotation") + ": " + editor.angle * 90 + "°");
               panel.row();
               panel.table(t -> {
                   t.add(new Button("+", () -> editor.zoom(1f / 1.25f))).size(42, 36);
                   t.add(new Button("-", () -> editor.zoom(1.25f))).size(42, 36);
                   t.add(new Button("@editor.center", editor::center)).growX().height(36);
               });
               panel.row();
               panel.add(new Button("@editor.grid", () -> editor.grid = !editor.grid)).height(36);
           }).width(230).growY();
        root.addChild(side);

        Table bottom = new Table();
        bottom.setFillParent(true);
        bottom.bottom();
        bottom.table(Styles.background, t -> {
                 t.defaults().left().growX();
                 t.label(() -> editor.status.isEmpty()
                               ? WorldData.world.W + " × " + WorldData.world.H + "  |  " + editor.hoverX + ", " + editor.hoverY
                               : editor.status).pad(4);
                 t.row();
                 t.add("@editor.help").pad(4);
             }).growX();
        root.addChild(bottom);
        rebuildPalette();
    }

    private void rebuildPalette() {
        palette.clear();
        palette.defaults().growX().height(40).padBottom(2);
        for (ContentType type : Contents.getByType(editor.layer)) {
            Button button = new Button(type.localizedName, () -> editor.select(type));
            TextureRegion icon = switch (type.type) {
                case Floor ->
                    ((Floor) type).region;
                case ENVBlock ->
                    ((ENVBlock) type).region;
                case Block ->
                    ((BuildingType) type).region;
                case Unit ->
                    ((UnitType) type).region;
                default ->
                    null;
            };
            ImageButton.ImageButtonStyle style = new ImageButton.ImageButtonStyle(button.getStyle());
            style.imageUp = new TextureRegionDrawable(icon == null ? Core.atlas.find(type.name, "white") : icon);
            button.setStyle(style);
            button.getImageCell().size(32).padLeft(4).padRight(8);
            button.text.setAlignment(Align.left);
            button.text.setEllipsis(true);
            button.getCell(button.text).minWidth(0).padRight(4);
            button.update(() -> button.setChecked(editor.content == type));
            palette.add(button);
            palette.row();
        }
        palette.top();
    }

    /** 丢弃确认只保护会替换当前地图的操作。 */
    public void confirm(Runnable action) {
        if (editor.busy || modal != null) {
            return;
        }
        if (!editor.dirty) {
            action.run();
            return;
        }
        Table card = dialog("discard");
        card.add("@editor.unsaved").wrap().width(400).pad(12);
        card.row();
        card.add(new Button("@editor.discard", () -> {
                        close();
                        action.run();
                    })).height(42).growX();
        cancel(card);
    }

    private Table dialog(String title) {
        modal = new Table(shade);
        modal.setFillParent(true);
        modal.touchable = Touchable.enabled;
        root.addChild(modal);
        Table card = new Table(dialogBg);
        card.margin(12);
        card.defaults().pad(4);
        card.add("@editor." + title).growX().left().padBottom(10);
        card.row();
        modal.add(card).width(Math.min(460, Core.scene.getWidth() - 16));
        Core.scene.setScrollFocus(null);
        Core.scene.setKeyboardFocus(null);
        return card;
    }

    private void close() {
        if (modal != null) {
            modal.remove();
        }
        modal = null;
        Core.scene.setKeyboardFocus(null);
        Core.scene.setScrollFocus(null);
    }

    private void cancel(Table card) {
        card.row();
        card.add(new Button("@editor.cancel", this::close)).growX().height(40);
    }

    private void newMap() {
        Table card = dialog("new");
        card.add("@editor.size").left();
        card.row();
        Table fields = new Table();
        TextField width = new TextField("100"), height = new TextField("100");
        fields.add(width).width(130);
        fields.add(" × ");
        fields.add(height).width(130);
        card.add(fields).growX();
        card.row();
        boolean[] space = {false};
        Button spaceButton = new Button(() -> space[0] = !space[0], "");
        spaceButton.text.setText(() -> text("space") + ": " + space[0]);
        card.add(spaceButton).growX().height(40);
        card.row();
        Label error = new Label("");
        card.add(error).growX();
        card.row();
        card.add(new Button("@editor.create", () -> {
                        try {
                            int w = Integer.parseInt(width.getText().trim()), h = Integer.parseInt(height.getText().trim());
                            if (w < 1 || h < 1 || w > 1024 || h > 1024) {
                                throw new NumberFormatException();
                            }
                            close();
                            editor.create(w, h, space[0]);
                        }
                        catch (NumberFormatException e) {
                            error.setText("Invalid map size (1-1024).");
                        }
                    })).growX().height(42);
        cancel(card);
    }

    public void open() {
        Table card = dialog("open");
        Maps.load();
        Table list = new Table();
        list.defaults().growX().height(44).pad(2);
        for (Map map : Maps.maps) {
            list.add(new Button(map.name() + " (" + map.width + " × " + map.height + ")", () -> {
                            close();
                            editor.open(map.file);
                        }));
            list.row();
        }
        if (Maps.maps.isEmpty()) {
            list.add("@editor.noMaps");
        }
        card.add(new ScrollPane(list, Styles.dataScroll)).growX().height(Math.min(240, Core.scene.getHeight() * 0.35f));
        card.row();
        TextField path = new TextField("");
        path.setMessageText(text("path"));
        card.add(path).growX().height(40);
        card.row();
        card.add(new Button("@editor.openPath", () -> {
                        String value = path.getText().trim();
                        if (value.isEmpty()) {
                            return;
                        }
                        close();
                        editor.open(Core.files.absolute(value));
                    })).growX().height(40);
        cancel(card);
    }

    public void save() {
        if (editor.busy || modal != null) {
            return;
        }
        if (editor.file == null) {
            saveAs(); 
        }else {
            editor.save(editor.file, editor.tags);
        }
    }

    public void saveAs() {
        if (editor.busy || modal != null) {
            return;
        }
        Table card = dialog("saveAs");
        card.add("@editor.filename").left();
        card.row();
        TextField filename = new TextField(editor.file == null ? "untitled" : editor.file.nameWithoutExtension());
        card.add(filename).growX().height(40);
        card.row();
        card.add("@editor.name").left();
        card.row();
        TextField name = new TextField(editor.tags.get("name", "Untitled"));
        card.add(name).growX().height(40);
        card.row();
        card.add("@editor.author").left();
        card.row();
        TextField author = new TextField(editor.tags.get("author", ""));
        card.add(author).growX().height(40);
        card.row();
        Label error = new Label("");
        card.add(error).growX();
        card.row();
        card.add(new Button("@editor.save", () -> {
                        String base = filename.getText().trim();
                        if (base.endsWith(".veac")) {
                            base = base.substring(0, base.length() - 5);
                        }
                        if (base.isEmpty() || base.equals(".") || base.equals("..") || base.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*")
                                || base.endsWith(".") || base.endsWith(" ")) {
                            error.setText("Invalid file name.");
                            return;
                        }
                        Fi target = Core.settings.getDataDirectory().child("map").child(base + ".veac");
                        StringMap tags = new StringMap(editor.tags);
                        tags.put("name", name.getText().trim().isEmpty() ? base : name.getText().trim());
                        tags.put("author", author.getText().trim());
                        close();
                        if (target.exists() && (editor.file == null || !target.equals(editor.file))) {
                            Table overwrite = dialog("overwrite");
                            overwrite.add(target.name()).growX();
                            overwrite.row();
                            overwrite.add(new Button("@editor.save", () -> {
                                                 close();
                                                 editor.save(target, tags);
                                             })).growX().height(42);
                            cancel(overwrite);
                        } else {
                            editor.save(target, tags);
                        }
                    })).growX().height(42);
        cancel(card);
    }
}
