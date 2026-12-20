package caliniya.vergvoke.content;

import caliniya.vergvoke.type.type.*;

public class Items {

    public static ItemType Ge, GeOre;

    public static void load() {
        Ge
        = new ItemType("germanium") {
            {
            }
        };
        GeOre = new ItemType("germaniumOre") {
            {
            }
        };
    }
}
