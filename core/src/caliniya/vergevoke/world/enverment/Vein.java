package caliniya.vergevoke.world.enverment;

import arc.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import caliniya.vergevoke.type.type.*;
import caliniya.vergevoke.world.*;

public class Vein extends ENVBlock {

	public ItemType item;

	public TextureRegion[] variants = {};

	public Vein(String name) {
		super(name);
		this.solid = false;
	}

	@Override
	public void load() {
		Ar<TextureAtlas.AtlasRegion> found = new Ar<>();
		String prefix = name + "-";
		for (TextureAtlas.AtlasRegion reg : Core.atlas.getRegions()) {
			if (reg.name.startsWith(prefix) && reg.name.substring(prefix.length()).matches("[0-9]+")) {
				found.add(reg);
			}
		}
		found.sort((a, b) -> a.name.compareTo(b.name));
		variants = found.toArray(TextureRegion.class);
		if (variants.length == 0) super.load();
		else region = variants[0];
	}

	/** 坐标决定变体，缓存重绘与读档后保持一致。 */
	@Override
	public TextureRegion region(int tx, int ty) {
		return variants.length == 0 ? region
				: variants[Mathf.randomSeed(((long) name.hashCode() << 32) ^ Point2.pack(tx, ty), 0, variants.length - 1)];
	}
}
