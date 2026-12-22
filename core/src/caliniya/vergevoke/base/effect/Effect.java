package caliniya.vergevoke.base.effect;

import arc.func.*;
import arc.graphics.*;

/** 共享的特效定义，时间使用 60TPS 帧倍率。 */
public class Effect {
	public float lifetime, clip, layer = Layer.effectHigh;
	public final Cons<EffectState> renderer;

	public Effect(float lifetime, float clip, Cons<EffectState> renderer) {
		this.lifetime = lifetime;
		this.clip = clip;
		this.renderer = renderer;
	}

	public Effect(float lifetime, Cons<EffectState> renderer) {
		this(lifetime, 64f, renderer);
	}

	public Effect layer(float value) {
		layer = value;
		return this;
	}

	public void at(float x, float y) {
		at(x, y, 0f, Color.white, null);
	}

	public void at(float x, float y, float rotation) {
		at(x, y, rotation, Color.white, null);
	}

	public void at(float x, float y, Color color) {
		at(x, y, 0f, color, null);
	}

	public void at(float x, float y, float rotation, Color color) {
		at(x, y, rotation, color, null);
	}

	/** 可跨线程调用；data 只传不可变数据，不持有池化实体。 */
	public void at(float x, float y, float rotation, Color color, Object data) {
		Effects.add(this, x, y, rotation, color, data);
	}
}
