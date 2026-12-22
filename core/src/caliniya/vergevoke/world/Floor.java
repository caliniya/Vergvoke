package caliniya.vergevoke.world;

import arc.*;
import arc.graphics.g2d.*;
import caliniya.vergevoke.base.game.*;
import caliniya.vergevoke.base.type.*;

public class Floor extends ContentType {

	public TextureRegion region;

	public Floor(String name) {
		super(name, CType.Floor);
	}

	@Override
	public void load() {
		region = Core.atlas.find(name);
	}
}
