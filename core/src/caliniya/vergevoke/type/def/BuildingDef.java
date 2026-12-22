package caliniya.vergevoke.type.def;

import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.type.def.comps.*;
import caliniya.vergevoke.type.type.*;

@Entity(comps = {BlockComp.class, TargetComp.class, TurretComp.class, CraftComp.class, StructComp.class, ProductionComp.class}, name = "Building", type = BuildingType.class)
public class BuildingDef {
}
