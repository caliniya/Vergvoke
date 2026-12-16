package caliniya.vergvoke.content;

import caliniya.vergvoke.world.stars.StarMap;
import caliniya.vergvoke.world.stars.StarNode;

/**
 * 星域与星系节点的定义（代码声明，和 Blocks/UnitTypes 一样）。
 *
 * 战役关卡与地图文件的对应关系由 Campaigns 声明。
 */
public class Stars {

  public static StarMap demo, border;

  public static void load() {
    demo = new StarMap("frontier", 2000, 2000);

    StarNode start = new StarNode(200, 200, "start");
    StarNode mid = new StarNode(1000, 1000, "mid");
    StarNode boss = new StarNode(1800, 1800, "boss");
    start.localizedName = "登陆区";
    mid.localizedName = "矿区";
    boss.localizedName = "要塞";
    boss.size = 96;

    demo.addNode(start, mid, boss);
    demo.link(start, mid);
    demo.link(mid, boss);

    border = new StarMap("border", 2000, 2000);
    StarNode station = new StarNode(1000, 1000, "station");
    station.localizedName = "边境哨站";
    border.addNode(station);
  }
}
