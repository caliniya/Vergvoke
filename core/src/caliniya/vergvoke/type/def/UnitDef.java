package caliniya.vergvoke.type.def;

import caliniya.vergvoke.annotation.Annotations.*;
import caliniya.vergvoke.type.def.comps.*;
import caliniya.vergvoke.type.type.*;

@Entity(comps = {StateComp.class, MoveComp.class, RouteComp.class, WeaponComp.class,
		TargetComp.class, AIComp.class, MineComp.class, BuildComp.class}, name = "Unit", type = UnitType.class)
public class UnitDef {
}
