package caliniya.vergevoke.content;

import caliniya.vergevoke.world.*;
import caliniya.vergevoke.world.enverment.*;

public class ENVBlocks {

	public static ENVBlock a;

	public static ENVBlock GeVein;

	public static void load() {
		a = new ENVBlock("a") {
			{
			}
		};
		GeVein = new Vein("GeVein") {
			{
				this.item = Items.GeOre;
			}
		};
	}
}
