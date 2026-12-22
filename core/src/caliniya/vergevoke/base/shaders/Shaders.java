package caliniya.vergevoke.base.shaders;

import arc.graphics.*;
import arc.graphics.g2d.*;

public class Shaders {

	public static SpaceShader spaceShader;
	public static BlockBuildShader blockbuild;
	private static BlockBuildShader blockbuild2d;

	public static void load() {
		spaceShader = new SpaceShader();
		blockbuild = new BlockBuildShader();
		blockbuild2d = new BlockBuildShader(false);
	}

	public static void drawBlockBuild(TextureRegion region, float x, float y, float rotation, float progress, float lineAlpha, Color tint) {
		BlockBuildShader shader = region.texture instanceof ArraySliceTexture ? blockbuild : blockbuild2d;
		shader.draw(region, x, y, rotation, progress, lineAlpha, tint);
	}

	public static void dispose() {
		if (spaceShader != null) spaceShader.dispose();
		if (blockbuild != null) blockbuild.dispose();
		if (blockbuild2d != null) blockbuild2d.dispose();
	}
}
