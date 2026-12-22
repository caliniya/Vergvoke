package caliniya.vergevoke.base.type;

import caliniya.vergevoke.base.game.*;
import caliniya.vergevoke.type.enhance.*;
import caliniya.vergevoke.type.type.*;
import caliniya.vergevoke.world.*;
import caliniya.vergevoke.world.stars.*;

public enum CType {
	Block(BuildingType.class),
	Floor(Floor.class),
	ENVBlock(ENVBlock.class),
	Unit(UnitType.class),
	Item(ItemType.class),
	Liquid(LiquidType.class),
	StarNode(StarNode.class),
	Enhance(EnhancementType.class);


	public final Class<? extends ContentType> type;

	CType(Class<? extends ContentType> contentClass) {
		this.type = contentClass;
	}
}
