package caliniya.vergevoke.system.input;

import arc.input.*;
import caliniya.vergevoke.base.ecs.*;
import caliniya.vergevoke.core.*;
import caliniya.vergevoke.game.*;
import caliniya.vergevoke.game.data.*;

/** 移动端输入：拖拽平移相机，双指捏合缩放； 指挥模式下长按进入框选（pan 期间框选），tap 点选单位。 */
public class MobileInput extends Input {

	/** 指挥模式下游戏视图才响应选中类输入。 */
	private boolean canSelect() {
		return !blocked() && CommandData.mode == CommandData.Mode.Command && CommandData.viewType == CommandData.ViewType.game && Game.inGame;
	}

	@Override
	public boolean touchDown(float x, float y, int pointer, KeyCode button) {
		// 按下即记框选起点：单指 pan 是相机平移，长按（longPress）后才升级为框选
		if (canSelect() && pointer == 0) {
			tranPos(x, y);
			boxX1 = worldX;
			boxY1 = worldY;
			selStartX = x;
			selStartY = y;
			selEndX = x;
			selEndY = y;
		}
		return super.touchDown(x, y, pointer, button);
	}

	/** 长按进入框选模式：pan 从相机平移切换为框选。 */
	@Override
	public boolean longPress(float x, float y) {
		if (canSelect()) {
			tranPos(x, y);
			boxX1 = worldX;
			boxY1 = worldY;
			selEndX = x;
			selEndY = y;
			boxDragging = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean pan(float x, float y, float deltaX, float deltaY) {
		if (blocked())
			return false;

		// 框选拖拽：只记屏幕终点，不动相机（终点世界坐标绘制/结算时反投影）
		if (boxDragging) {
			selEndX = x;
			selEndY = y;
			return true;
		}

		float s = CommandData.viewType == CommandData.ViewType.uni ? Render.universeZoom : Render.currentZoom;
		moveCamera(-deltaX * s, -deltaY * s);
		return false;
	}

	@Override
	public boolean panStop(float x, float y, int pointer, KeyCode button) {
		if (boxDragging) {
			selEndX = x;
			selEndY = y;
			boxSelectEnd();
			return true;
		}
		return false;
	}

	@Override
	public boolean tap(float x, float y, int count, KeyCode button) {
		if (tapStar(x, y, button)) return true;
		if (tapContainer(x, y, count, button)) return true;
		if (editBuildPlan(x, y, CommandData.buildMode == CommandData.BuildMode.Remove))
			return true;

		if (!canSelect())
			return false;
		tranPos(x, y);
		// 指挥状态下 tap 点地图 = 下发当前指令；点选走长按外的普通 tap 也兼顾选单位：
		// 先尝试点选，命中单位则只切换选中不 redundant 下发
		boolean[] hit = {false};
		Game.team.data().intersect(worldX, worldY, 1f, e -> e instanceof Unit, e -> {
			if (((Unit) e).contains(worldX, worldY)) {
				hit[0] = true;
				tapSelect(e);
			}
		});
		// 没点中单位 → 按当前指挥状态对选中单位下发指令
		if (!hit[0]) {
			issueCommand(worldX, worldY);
		}
		return true;
	}

	@Override
	public boolean zoom(float initialDistance, float distance) {
		if (blocked())
			return false;
		pinchZoom(initialDistance, distance);
		return true;
	}
}
