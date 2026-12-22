package caliniya.vergevoke.content;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import caliniya.vergevoke.base.effect.*;

public final class Fx {
	private static final Rand rand = new Rand();

	public static final Effect none = new Effect(0f, e -> {
	});

	public static final Effect mine = new Effect(24f, 192f, e -> {
		Draw.color(e.color, Color.lightGray, e.fin());
		rand.setSeed(e.id);
		for (int i = 0; i < 6; i++) {
			float angle = rand.random(360f), distance = rand.random(8f, 40f) * e.fin();
			Fill.square(e.x + Mathf.cosDeg(angle) * distance, e.y + Mathf.sinDeg(angle) * distance,
					4f * e.fout(), 45f);
		}
	}).layer(Layer.effectLow);

	public static final Effect shoot = new Effect(8f, 128f, e -> {
		Draw.color(e.color);
		Draw.alpha(e.fout());
		Lines.stroke(6f * e.fout());
		Lines.lineAngle(e.x, e.y, e.rotation, 10f + 32f * e.fout());
	}).layer(Layer.effectMedium);

	public static final Effect hit = new Effect(16f, 192f, e -> {
		Draw.color(e.color);
		rand.setSeed(e.id);
		Lines.stroke(4f * e.fout());
		for (int i = 0; i < 6; i++) {
			float angle = e.rotation + rand.range(100f), distance = rand.random(8f, 48f) * e.fin();
			Lines.lineAngle(e.x + Mathf.cosDeg(angle) * distance, e.y + Mathf.sinDeg(angle) * distance,
					angle, 12f * e.fout());
		}
	}).layer(Layer.effectMedium);

	public static final Effect explosion = new Effect(36f, 320f, e -> {
		Draw.color(e.color, Color.gray, e.fin());
		Lines.stroke(8f * e.fout());
		Lines.circle(e.x, e.y, 8f + 96f * e.fin());
		rand.setSeed(e.id);
		for (int i = 0; i < 12; i++) {
			float angle = rand.random(360f), distance = rand.random(24f, 120f) * e.fin();
			Fill.circle(e.x + Mathf.cosDeg(angle) * distance, e.y + Mathf.sinDeg(angle) * distance,
					8f * e.fout());
		}
	}).layer(Layer.effectHigh);

	public static void mineBeam(float x, float y, float tx, float ty, float time, float width, Color color) {
		float ex = tx + Mathf.sin(time + 48f, 12f, 3f);
		float ey = ty + Mathf.sin(time + 48f, 14f, 3f);
		float pulse = 0.8f + Mathf.absin(time, 2f, 0.2f);
		Draw.color(color, 0.2f);
		Lines.stroke(width * 2.5f);
		Lines.line(x, y, ex, ey);
		Fill.circle(ex, ey, width * 2f * pulse);
		Draw.color(color);
		Lines.stroke(width * pulse);
		Lines.line(x, y, ex, ey);
		Fill.circle(x, y, width * 0.5f);
		Fill.circle(ex, ey, width * pulse);
		Draw.color(Color.white);
		Lines.stroke(width * 0.4f * pulse);
		Lines.line(x, y, ex, ey);
		Fill.circle(ex, ey, width * 0.5f * pulse);
		Draw.reset();
	}
}
