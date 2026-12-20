package caliniya.vergvoke.content;

import caliniya.vergvoke.world.*;
import caliniya.vergvoke.world.enverment.*;

public class ENVBlocks {

    public static ENVBlock a;

    public static ENVBlock GeVein;

    public static void load() {
        a = new ENVBlock("a") {
            {
            }
        };
        GeVein = new Vein() {
            {

            }
        }
    }
}
