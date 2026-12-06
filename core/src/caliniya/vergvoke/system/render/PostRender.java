package caliniya.vergvoke.system.render;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.geom.*;
import arc.struct.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.game.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.type.type.*;
import caliniya.vergvoke.ui.windows.Window;
import caliniya.vergvoke.world.building.*;

/**
 * 后处理渲染器：画在所有世界内容之后的顶层叠加内容（指令线、预览轮廓等）。
 * <p>要画的实现类往 {@link PostRender#renders} 注册即可，状态由各自模块维护。
 */
public class PostRender extends caliniya.vergvoke.system.System<PostRender> {

	/** 后处理绘制任务（每帧在所有世界渲染后依次执行）。 */
	public static final Ar<Runnable> renders = new Ar<>();

	private final Vec2 previewPosition = new Vec2();

	@Override
	public PostRender init() {
		this.index = 20;
		// 游戏视图叠加层：进宇宙暂停，退出恢复
		Events.run(EventType.events.EnterUV, () -> paused = true);
		Events.run(EventType.events.ExitUV, () -> paused = false);

		return super.init(false, false);
	}

	@Override
	public void update(float delta) {
		for (Runnable r : renders) {
			r.run();
		}
		drawBuildPlans();
		Draw.reset();
	}

	private void drawBuildPlans() {
		if (CommandData.viewType != CommandData.ViewType.game || WorldData.world == null)
			return;
		TeamData team = Teams.get(Game.team);
		if (team == null)
			return;

		float previousColor = Draw.getColorPacked();
		float previousMix = Draw.getMixColorPacked();
		try {
			Draw.color(Color.white, 0.45f);
			Draw.mixcol();
			for (BuildPlan.Plan plan : team.plan.plans) {
				if (plan.build && plan.type != null) {
					drawPlan(plan.type, plan.x, plan.y);
				}
			}

			// 即使还没有任何已登记的计划，也要画出当前选择的预览。
			drawBuildPreview(team.plan);
		} finally {
			Draw.color(previousColor);
			Draw.mixcol(previousMix);
		}
	}

	private void drawBuildPreview(BuildPlan plans) {
		BuildingType type = CommandData.buildBlock;
		if (type == null || CommandData.mode != CommandData.Mode.Build
				|| CommandData.buildMode != CommandData.BuildMode.Build || Game.focusPaused || Window.hasModal())
			return;
		if (Core.app.isMobile() && (!Core.input.isTouched(0) || Core.input.getTouches() != 1))
			return;

		int mouseX = Core.input.mouseX(), mouseY = Core.input.mouseY();
		if (Core.scene != null) {
			Vec2 stage = Core.scene.screenToStageCoordinates(previewPosition.set(mouseX, mouseY));
			if (Core.scene.hasMouse(stage.x, stage.y))
				return;
		}

		Vec2 world = Core.camera.unproject(previewPosition.set(mouseX, mouseY));
		int tx = (int) Math.floor(world.x / WorldData.TILE_SIZE);
		int ty = (int) Math.floor(world.y / WorldData.TILE_SIZE);
		Draw.color(Color.white, 0.65f);
		if (!plans.canAdd(tx, ty, type)) {
			Draw.mixcol(Color.scarlet, 0.5f);
		}
		drawPlan(type, tx, ty);
	}

	private void drawPlan(BuildingType type, int tx, int ty) {
		float size = type.psize();
		float x = tx * WorldData.TILE_SIZE + size / 2f;
		float y = ty * WorldData.TILE_SIZE + size / 2f;
		if (shouldDraw(x, y, size)) {
			type.drawPlan(x, y);
		}
	}

	// 视野剔除判断
	private boolean shouldDraw(float x, float y, float size) {
		float viewX = Core.camera.position.x;
		float viewY = Core.camera.position.y;
		float w = Core.camera.width / 2f + size;
		float h = Core.camera.height / 2f + size;
		return x > viewX - w && x < viewX + w && y > viewY - h && y < viewY + h;
	}
}
