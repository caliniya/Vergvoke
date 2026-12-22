package caliniya.vergevoke.system.render;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import caliniya.vergevoke.base.shaders.*;
import caliniya.vergevoke.base.type.*;
import caliniya.vergevoke.core.*;
import caliniya.vergevoke.game.*;
import caliniya.vergevoke.system.System;

/** 宇宙渲染 */
public class UniverseRender extends System<UniverseRender> {

	/** 太空背景着色器 */
	private SpaceShader background;

	@Override
	public UniverseRender init() {
		this.index = 16;
		background = new SpaceShader(Render.uniCamera, () -> Render.universeZoom);
		background.parallaxScale = 0.5f;
		background.baseScale = 0.6f;
		Events.run(EventType.events.EnterUV, () -> paused = false);
		Events.run(EventType.events.ExitUV, () -> paused = true);
		paused = true;
		return super.init(false, false);
	}

	@Override
	public void update(float delta) {
		Camera cam = Render.uniCamera;
		float zoom = Render.universeZoom;
		cam.update();
		background.render();
		Draw.proj(cam);
		// 世界层颜色自己复位：UI（尤其模态遮罩）留在 batch 上的黑/半透明不能带到星图上
		Draw.reset();
		Game.starMap.draw(cam);
		// Game.starMap.roadSet.each(r -> r.draw());
		Draw.reset();
		Draw.proj(Core.camera);
	}

	@Override
	public void dispose() {
		background.dispose();
		super.dispose();
	}
}
