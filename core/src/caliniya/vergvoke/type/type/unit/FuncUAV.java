package caliniya.vergvoke.type.type.unit;

import caliniya.vergvoke.type.ai.*;
import caliniya.vergvoke.type.type.*;

public class FuncUAV extends UnitType {

	public FuncUAV(String name, AI ai) {
		super(name);
		flying = true;
		mineSpeed = 1f;
		this.ai = ai;
	}
}
