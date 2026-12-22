package caliniya.vergevoke.base.effect;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.struct.*;
import arc.util.pooling.*;
import caliniya.vergevoke.game.*;
import caliniya.vergevoke.game.data.*;

/** 跨线程接收播放请求，主线程更新、绘制与回收。 */
public final class Effects {
	public static volatile boolean enabled = true;
	public static int max = 4096;
	private static int nextID;
	private static final Ar<EffectState> pending = new Ar<>(false, 64), active = new Ar<>(false, 256);
	private static final Pool<EffectState> pool = new Pool<>(64, 4096) {
		@Override
		protected EffectState newObject() {
			return new EffectState();
		}
	};

	private Effects() {
	}

	static synchronized void add(Effect effect, float x, float y, float rotation, Color color, Object data) {
		if (!enabled || !Game.inGame || WorldData.world == null || pending.size + active.size >= max
				|| effect.lifetime <= 0f || !Float.isFinite(effect.lifetime)
				|| !Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(rotation)) return;
		EffectState e = pool.obtain();
		e.effect = effect;
		e.id = ++nextID;
		e.x = x;
		e.y = y;
		e.rotation = rotation;
		e.lifetime = effect.lifetime;
		e.color.set(color == null ? Color.white : color);
		e.data = data;
		e.world = WorldData.world;
		pending.add(e);
	}

	public static synchronized int size() {
		return pending.size + active.size;
	}

	/** 由游戏逻辑调用；不可在绘制中推进时间。 */
	public static synchronized void update(float dt) {
		if (!enabled) {
			clear();
			return;
		}
		if (!Game.inGame || Game.focusPaused || dt <= 0f || !Float.isFinite(dt)) return;
		for (int i = active.size - 1; i >= 0; i--) {
			EffectState e = active.get(i);
			e.time += dt;
			if (e.time >= e.lifetime || e.world != WorldData.world) pool.free(active.remove(i));
		}
		for (EffectState e : pending) {
			if (e.world == WorldData.world && active.size < max) active.add(e);
			else pool.free(e);
		}
		pending.clear();
	}

	public static void draw() {
		if (!enabled || !Game.inGame) return;
		float z = Draw.z();
		for (EffectState e : active) {
			float clip = Math.max(0f, e.effect.clip) / 2f;
			if (Math.abs(e.x - Core.camera.position.x) > Core.camera.width / 2f + clip
					|| Math.abs(e.y - Core.camera.position.y) > Core.camera.height / 2f + clip) continue;
			Draw.reset();
			Draw.blend();
			Draw.z(e.effect.layer);
			try {
				e.effect.renderer.get(e);
			} finally {
				Draw.reset();
				Draw.blend();
				Draw.z(z);
			}
		}
	}

	public static synchronized void clear() {
		for (EffectState e : pending) pool.free(e);
		for (EffectState e : active) pool.free(e);
		pending.clear();
		active.clear();
	}
}
