package caliniya.vergvoke.type.ai.task;

import arc.math.Angles;
import arc.math.Mathf;
import caliniya.vergvoke.base.ecs.Unit;
import caliniya.vergvoke.game.data.WorldData;

/** 通过导航移动到目标点，并在到达后转向指定角度。 */
public class MoveTask extends AITask {
    public float targetX, targetY;
    public float targetRotation;
    public float arriveRange = 2f;
    private boolean routeSubmitted;

    public MoveTask setTarget(float x, float y, float rotation) {
        targetX = x;
        targetY = y;
        targetRotation = rotation;
        routeSubmitted = false;
        complete = false;
        finished = false;
        return this;
    }

    @Override
    public void run(Unit unit, float delta) {
        frameTime = delta;
        if (!routeSubmitted) {
            submitRoute(unit);
            routeSubmitted = true;
        }

        float range = arriveRange > 0f ? arriveRange : 2f;
        if (Mathf.dst2(unit.x, unit.y, targetX, targetY) <= range * range) {
            unit.x = targetX;
            unit.y = targetY;
            unit.speedX = 0f;
            unit.speedY = 0f;

            float rotationSpeed = unit.type == null ? 1f : unit.type.rotationSpeed;
            unit.rotation = Angles.moveToward(unit.rotation, targetRotation, rotationSpeed * delta);
            if (Angles.angleDist(unit.rotation, targetRotation) <= 0.5f) {
                unit.rotation = targetRotation;
                removeFromRoute(unit);
                finish();
            }
        }
    }

    private void submitRoute(Unit unit) {
        synchronized (WorldData.moveunits) {
            unit.targetX = targetX;
            unit.targetY = targetY;
            unit.path = null;
            unit.pathIndex = 0;
            unit.pathed = false;
            if (!WorldData.moveunits.array.contains(unit)) WorldData.moveunits.add(unit);
        }
    }

    private void removeFromRoute(Unit unit) {
        synchronized (WorldData.moveunits) {
            WorldData.moveunits.remove(unit);
            unit.targetX = unit.x;
            unit.targetY = unit.y;
            unit.path = null;
            unit.pathed = false;
        }
    }

    @Override
    public void reset() {
        super.reset();
        targetX = targetY = targetRotation = 0f;
        arriveRange = 2f;
        routeSubmitted = false;
    }
}
