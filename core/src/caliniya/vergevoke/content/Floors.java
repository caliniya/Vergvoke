package caliniya.vergevoke.content;

import caliniya.vergevoke.world.*;

public class Floors {

	public static Floor floorNormal;

	public static void load() {
		floorNormal = new Floor("floorNormal") {
			{
			}
		};
	}
}
