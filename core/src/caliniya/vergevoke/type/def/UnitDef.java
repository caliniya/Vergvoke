package caliniya.vergevoke.type.def;

import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.type.def.comps.*;
import caliniya.vergevoke.type.type.*;

@Entity(comps = {StateComp.class, MoveComp.class, RouteComp.class, WeaponComp.class,
		TargetComp.class, AIComp.class, MineComp.class, BuildComp.class}, name = "Unit", type = UnitType.class)
public class UnitDef {
}
