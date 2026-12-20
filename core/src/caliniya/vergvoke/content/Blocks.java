package caliniya.vergvoke.content;

import caliniya.vergvoke.type.*;
import caliniya.vergvoke.type.def.craft.output.*;
import caliniya.vergvoke.type.def.craft.recipe.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.type.type.BuildingType.BlockCategory;
import caliniya.vergvoke.world.blocks.defence.*;
import caliniya.vergvoke.world.blocks.production.*;
import caliniya.vergvoke.world.blocks.function.*;

public class Blocks {

	public static BuildingType TestBlock;
	public static Turret testTurret;
	public static Factory factory;
	public static Container container;

	public static void load() {
		container = new Container("container");
		TestBlock =
				new BuildingType("test-building") {
					{
						this.size = 3;
						this.category = BlockCategory.production;
					}
				};
		testTurret =
				new Turret("testturret") {
					{
						this.size = 3;
						this.category = BlockCategory.turret;
						this.bulletType =
								new BulletType() {
									{
									}
								};
					}
				};
		// 第一座生产建筑:配方是共享模板,create 深拷贝。两条配方速率不同,供调试窗切换测试
		factory =
				new Factory("factory") {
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
	}
}
