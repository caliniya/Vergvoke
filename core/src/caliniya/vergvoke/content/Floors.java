package caliniya.vergvoke.content;

import caliniya.vergvoke.world.*;

public class Floors {

    public static Floor floorNormal;

    public static void load() {
        floorNormal = new Floor("floorNormal") {
            {
            }
        };
    }
}
