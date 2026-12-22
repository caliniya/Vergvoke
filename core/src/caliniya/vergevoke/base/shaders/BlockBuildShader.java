package caliniya.vergevoke.base.shaders;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.graphics.gl.*;
import arc.math.*;
import arc.util.*;

/** 建造进度：沿对角线显露贴图，带轮廓、进度边缘和扫描线。 */
public class BlockBuildShader extends Shader {

	private TextureRegion region;
	private float progress, time, alpha, lineAlpha, dirX, dirY;

	public BlockBuildShader() {
		this(true);
	}

	BlockBuildShader(boolean arrayTexture) {
		// 采样器类型必须和实际纹理目标一致；两个变体共用效果代码。
		super(Core.files.internal("shaders/default2.vert").readString(),
				(arrayTexture ? "#define BLOCKBUILD_TEXTURE_ARRAY\n" : "")
						+ Core.files.internal("shaders/blockbuild.frag").readString());
	}

	public void draw(TextureRegion region, float x, float y, float rotation, float progress, float lineAlpha, Color tint) {
		float alpha = Draw.getColorAlpha();
		Draw.draw(Draw.z(), () -> {
			float previousColor = Draw.getColorPacked();
			Draw.shader(this); // 先提交前一批，再设置本次绘制的参数。
			try {
				this.region = region;
				this.progress = Mathf.clamp(progress);
				this.time = Time.globalTime;
				this.alpha = alpha;
				this.lineAlpha = lineAlpha;
				// 把绘制方向投影回贴图，旋转后依然从视觉上的左上扫向右下。
				float cos = Mathf.cosDeg(rotation), sin = Mathf.sinDeg(rotation);
				dirX = (cos - sin) * (region.isFlipX() ? -0.70710678f : 0.70710678f);
				dirY = (cos + sin) * (region.isFlipY() ? -0.70710678f : 0.70710678f);
				Draw.color(tint);
				Draw.rect(region, x, y, rotation);
			} finally {
				Draw.shader(); // 提交本批，再恢复默认着色器。
				Draw.color(previousColor);
			}
		});
	}

	@Override
	public void apply() {
		Gl.activeTexture(Gl.texture0); // SpriteBatch 在 apply 之后绑定贴图。
		setUniformi("u_texture", 0);
		setUniformf("u_progress", progress);
		setUniformf("u_time", time);
		setUniformf("u_alpha", alpha);
		setUniformf("u_lineAlpha", lineAlpha);
		setUniformf("u_buildDir", dirX, dirY);
		setUniformf("u_uv", Math.min(region.u, region.u2), Math.min(region.v, region.v2));
		setUniformf("u_uv2", Math.max(region.u, region.u2), Math.max(region.v, region.v2));
		setUniformf("u_texsize", region.texture.width, region.texture.height);
	}
}
