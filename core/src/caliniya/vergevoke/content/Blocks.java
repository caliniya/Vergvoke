package caliniya.vergevoke.content;

import caliniya.vergevoke.type.*;
import caliniya.vergevoke.type.def.craft.output.*;
import caliniya.vergevoke.type.def.craft.recipe.*;
import caliniya.vergevoke.type.type.*;
import caliniya.vergevoke.type.type.block.defence.*;
import caliniya.vergevoke.type.type.block.function.*;
import caliniya.vergevoke.type.type.block.mine.*;
import caliniya.vergevoke.type.type.block.production.*;

public class Blocks {

	public static BuildingType TestBlock;
	public static BuildingType testTurret;
	public static BuildingType factory;
	public static BuildingType container;
	public static BuildingType GCS1;

	public static void load() {
		container = new Container("container");
		TestBlock
				= new BuildingType("test-building") {
			{
				this.size = 3;
				this.category = BlockCategory.production;
			}
		};
		testTurret
				= new Turret("testturret") {
			{
				this.size = 3;
				this.category = BlockCategory.turret;
				this.bulletType
						= new BulletType() {
					{
					}
				};
			}
		};

		factory
				= new Factory("factory") {
			{
				this.size = 2;
				this.category = BlockCategory.production;
				this.recipes.add(
						new Recipe()
								.time(60f)
								.output(new ItemOutputer().output(new Item(Items.Ge, 1))));
				this.recipes.add(
						new Recipe()
								.time(180f)
								.output(new ItemOutputer().output(new Item(Items.Ge, 4))));
			}
		};
		GCS1 = new MineGCS("MineGCS-1") {
			{
				this.UAV = UnitTypes.miner;
				this.size = 3;
			}
		};
	}
}
