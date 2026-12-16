package caliniya.vergvoke.ui.fragment;

import arc.Core;
import arc.Events;
import arc.files.Fi;
import arc.scene.event.Touchable;
import arc.scene.ui.layout.Table;
import arc.struct.StringMap;
import arc.util.Align;
import arc.util.Log;
import caliniya.vergvoke.base.type.EventType;
import caliniya.vergvoke.campaign.*;
import caliniya.vergvoke.core.UI;
import caliniya.vergvoke.game.Game;
import caliniya.vergvoke.io.WorldIO;
import caliniya.vergvoke.ui.Button;
import caliniya.vergvoke.ui.windows.*;
import caliniya.vergvoke.world.stars.*;

/** */
public class UniverseFragment {

  public Table root;
  private StarNodeWindow nodeWindow;

  public void build() {
    root = new Table();
    root.setFillParent(true);
    root.touchable = Touchable.childrenOnly;
    root.align(Align.topLeft);

    Table btnGroup = new Table();
    btnGroup.defaults().width(140f).height(54f).pad(4f);
    btnGroup.left().top().align(Align.topLeft);

    btnGroup.add(new Button("保存星域", () -> saveCurrent()));
    btnGroup.row();
    btnGroup.add(new Button("读档", () -> showLoadList()));
    btnGroup.row();
    CampaignStage stage = Campaign.activeStage();
    if (stage != null) {
      btnGroup.add(new Button("@techTree.title", () -> new TechTreeWindow(stage).build()));
      btnGroup.row();
    }
    btnGroup.add(new Button("关闭", () -> close()));

    root.add(btnGroup).left().top().align(Align.topLeft).get().align(Align.topLeft);
    Core.scene.root.addChild(root);
    Events.fire(EventType.events.EnterUV);
  }

  private void close() {
    if (nodeWindow != null) {
      nodeWindow.remove();
      nodeWindow = null;
    }
    root.remove();
    UI.hud.showHUD();
    UI.pauseWindow.show();
    Events.fire(EventType.events.ExitUV);
  }

  public void showNode(StarNode node) {
    if (nodeWindow != null) nodeWindow.remove();
    nodeWindow = new StarNodeWindow(node);
    nodeWindow.build();
  }

  /** 保存当前星域到 star/ 目录 */
  private void saveCurrent() {
    if (Game.starMap == null) return;

    Fi dir = Core.settings.getDataDirectory().child("star");
    if (!dir.exists()) dir.mkdirs();

    String name = "StarTest";
    StringMap tags = new StringMap();
    tags.put("name", name);
    tags.put("author", "caliniya");
    tags.put("space", "true");
    tags.put("time", String.valueOf(System.currentTimeMillis()));

    WorldIO.save(dir.child(name + ".aess"), Game.starMap, tags);
  }

  /** 打开星域读档列表 */
  private void showLoadList() {
    Fi dir = Core.settings.getDataDirectory().child("star");
    if (!dir.exists()) dir.mkdirs();

    // 不手动设 w/h，用 Window 的默认最小尺寸（屏幕 3/7）
    Window win = new Window("读档");
    win.build();

    boolean any = false;
    for (Fi file : dir.list()) {
      if (file.extension().equals("aess")) {
        any = true;
        win.main
            .add(
                new Button(
                    file.nameWithoutExtension(),
                    () -> {
                      WorldIO.load(
                          file,
                          map -> {
                            if (map != null) {
                              Game.starMap = map;
                              Log.info(file);
                              Log.info("Okay");
                            }
                          });
                      win.remove();
                    }))
            .growX()
            .height(56f)
            .pad(4f);
        win.main.row();
      }
    }

    if (!any) {
      win.main.add("[lightgray]没有星域存档[]").pad(20f).center();
    }
  }

}
