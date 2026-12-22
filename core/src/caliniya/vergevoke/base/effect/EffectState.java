package caliniya.vergevoke.base.effect;

import arc.graphics.*;
import arc.math.*;
import arc.util.pooling.Pool.*;
import caliniya.vergevoke.world.*;

/** 一次播放的状态，绘制回调不可保留此对象。 */
public class EffectState implements Scaled, Poolable {
	public Effect effect;
	public int id;
	public float x, y, rotation, time, lifetime;
	public final Color color = new Color();
	public Object data;
	World world;

	@Override
	public float fin() {
		return lifetime <= 0f ? 1f : Mathf.clamp(time / lifetime);
	}

	@Override
	public void reset() {
		effect = null;
		data = null;
		world = null;
		id = 0;
		x = y = rotation = time = lifetime = 0f;
		color.set(Color.white);
	}
}
