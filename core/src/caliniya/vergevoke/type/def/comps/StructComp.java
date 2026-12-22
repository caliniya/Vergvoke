package caliniya.vergevoke.type.def.comps;

import arc.math.*;
import arc.util.*;
import arc.util.io.*;
import caliniya.vergevoke.annotation.Annotations.*;
import caliniya.vergevoke.content.*;
import caliniya.vergevoke.type.*;

/// 可被建造组件：以"建造"方式生成实体所需的全部数据（挂 BuildingDef，进度由 BuildAI 驱动）
@Component(name = "Struct", index = 9)
public class StructComp {

	/// 建造所需累计进度（delta 累积；300 = 5 秒）
	public float buildTime = 300f;

	/// 单次建造物品需求
	public Item cost = new Item(Items.Ge, 10);

	///
	public volatile float progress;

	public volatile boolean finished;

	/// 仅用于渲染（不存档）：负无穷未施工，正无穷施工中，有限值为完工时刻。
	public float buildFinishedAt = Float.NEGATIVE_INFINITY;

	public int structSize = 1;

	/// 占位形状偏移（成对 dx,dy；null = 方形）{@link #structSize}
	public int[] shape;

	@Updata
	public void update(float delta) {
		trackBuildFinish();
	}

	private void trackBuildFinish() {
		if (!finished) {
			buildFinishedAt = Float.POSITIVE_INFINITY;
		} else if (buildFinishedAt == Float.POSITIVE_INFINITY) {
			buildFinishedAt = Time.globalTime;
		}
	}

	/** 记录完工后约 0.35 秒淡出，保留近线性的速度，末尾略慢。 */
	public float buildLineAlpha() {
		trackBuildFinish(); // 预览等直接绘制的实体也能记录完工。
		if (!finished) return 1f;
		float left = 1f - Mathf.clamp((Time.globalTime - buildFinishedAt) / (0.35f * Time.toSeconds));
		return left * (0.75f + 0.25f * left);
	}

	@Write
	public void write(Writes w) {
		w.f(progress);
		w.bool(finished);
	}

	@Read
	public void read(Reads r) {
		progress = r.f();
		finished = r.bool();
		buildFinishedAt = Float.NEGATIVE_INFINITY;
	}
}
