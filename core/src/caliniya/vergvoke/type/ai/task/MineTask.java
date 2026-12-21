package caliniya.vergvoke.type.ai.task;

import caliniya.vergvoke.base.ecs.Unit;
import caliniya.vergvoke.game.data.WorldData;
import arc.math.Mathf;
import caliniya.vergvoke.world.enverment.Vein;

/** 在指定矿格持续采矿，直到矿格失效或单位载荷已满。 */
public class MineTask extends AITask {
    public int tileX, tileY;

    public MineTask setTarget(int tileX, int tileY) {
        this.tileX = tileX;
        this.tileY = tileY;
        complete = false;
        finished = false;
        return this;
    }

    @Override
    public void run(Unit unit, float delta) {
        frameTime = delta;
        if (unit.item == null || unit.item.remaining() <= 0) {
            finish();
            return;
        }
        if (!valid(unit)) {
            unit.mineProgress = 0f;
            finish();
            return;
        }
        unit.tryMine(tileX, tileY, delta);
        if (!unit.mining || unit.item.remaining() <= 0) finish();
    }

    private boolean valid(Unit unit) {
        if (WorldData.world == null || !WorldData.world.isValidCoord(tileX, tileY)) return false;
        if (!(WorldData.world.getENVBlock(tileX, tileY) instanceof Vein vein) || vein.item == null) return false;
        return !WorldData.world.hasBuilding(tileX, tileY) && unit.item.accepts(vein.item)
                && unit.mineSpeed > 0f
                && unit.mineRange >= 0f
                && Mathf.dst2(unit.x, unit.y, (tileX + 0.5f) * WorldData.TILE_SIZE,
                (tileY + 0.5f) * WorldData.TILE_SIZE) <= unit.mineRange * unit.mineRange;
    }

    @Override
    public void reset() {
        super.reset();
        tileX = tileY = -1;
    }
}
