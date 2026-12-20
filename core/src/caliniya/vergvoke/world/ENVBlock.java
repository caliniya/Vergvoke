package caliniya.vergvoke.world;

import arc.*;
import arc.graphics.g2d.*;
import caliniya.vergvoke.base.game.*;
import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.game.data.*;

public class ENVBlock extends ContentType {

    public TextureRegion region;

    public boolean solid = true;

    public ENVBlock(String name) {
        super(name, CType.ENVBlock);
    }

    @Override
    public void load() {
        region = Core.atlas.find(name);
    }

    /** 按世界格坐标选择贴图。 */
    public TextureRegion region(int tx, int ty) {
        return region;
    }

    /** 格坐标用于选图，绘制坐标兼容世界画布与区块缓存。 */
    public void draw(int tx, int ty, float x, float y) {
        TextureRegion reg = region(tx, ty);
        if (reg != null) Draw.rect(reg, x, y, WorldData.TILE_SIZE, WorldData.TILE_SIZE);
    }
}
