package caliniya.vergevoke.type.type.unit;

import caliniya.vergevoke.type.ai.*;
import caliniya.vergevoke.type.type.*;

public class FuncUAV extends UnitType {

	public FuncUAV(String name, AI ai) {
		super(name);
		flying = true;
		mineSpeed = 1f;
		this.ai = ai;
	}
}
