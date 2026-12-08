package caliniya.vergvoke.core.meta.ui;

import arc.graphics.*;
import caliniya.vergvoke.annotation.Annotations.Colors;
import caliniya.vergvoke.base.auto.*;

/**
 * 配色表：static Color 字段会被 @Colors 处理器自动注册进 arc.graphics.Colors。
 */
@Colors
public class Pal {

    public static Color light = Color.valueOf("03ECED");
    public static Color lightDark = Color.valueOf("10ADAE");
    public static Color lightDeepDark = Color.valueOf("2D4549FF");

    /**
     * 加载全部颜色到 Colors 索引。
     */
    public static void load() {
        AutoColor.load();
    }

    public static String format(Color color, String text) {
        return "[#" + color + "]" + text + "[]";
    }
}
