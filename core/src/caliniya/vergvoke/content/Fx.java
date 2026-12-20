package caliniya.vergvoke.content;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import caliniya.vergvoke.base.effect.*;

/** 短时视觉效果；随机序列由每次播放的 ID 固定。 */
public final class Fx {
	private static final Rand rand = new Rand();

	public static final Effect none = new Effect(0f, e -> {
	});

	public static final Effect mine = new Effect(24f, 96f, e -> {
		Draw.color(e.color, Color.lightGray, e.fin());
		rand.setSeed(e.id);
		for (int i = 0; i < 6; i++) {
			float angle = rand.random(360f), distance = rand.random(4f, 20f) * e.fin();
			Fill.square(e.x + Mathf.cosDeg(angle) * distance, e.y + Mathf.sinDeg(angle) * distance,
					2f * e.fout(), 45f);
		}
	}).layer(Layer.selection);

	public static final Effect shoot = new Effect(8f, 64f, e -> {
		Draw.color(e.color);
		Draw.alpha(e.fout());
		Lines.stroke(3f * e.fout());
		Lines.lineAngle(e.x, e.y, e.rotation, 5f + 16f * e.fout());
	});

	public static final Effect hit = new Effect(16f, 96f, e -> {
		Draw.color(e.color);
		rand.setSeed(e.id);
		Lines.stroke(2f * e.fout());
		for (int i = 0; i < 6; i++) {
			float angle = e.rotation + rand.range(100f), distance = rand.random(4f, 24f) * e.fin();
			Lines.lineAngle(e.x + Mathf.cosDeg(angle) * distance, e.y + Mathf.sinDeg(angle) * distance,
					angle, 6f * e.fout());
		}
	});

	public static final Effect explosion = new Effect(36f, 192f, e -> {
		Draw.color(e.color, Color.gray, e.fin());
		Lines.stroke(4f * e.fout());
		Lines.circle(e.x, e.y, 4f + 48f * e.fin());
		rand.setSeed(e.id);
		for (int i = 0; i < 12; i++) {
			float angle = rand.random(360f), distance = rand.random(12f, 60f) * e.fin();
			Fill.circle(e.x + Mathf.cosDeg(angle) * distance, e.y + Mathf.sinDeg(angle) * distance,
					4f * e.fout());
		}
	});

	private Fx() {
	}
}
