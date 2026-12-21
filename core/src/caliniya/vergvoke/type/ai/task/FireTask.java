package caliniya.vergvoke.type.ai.task;

import arc.math.Angles;
import caliniya.vergvoke.base.ecs.Unit;
import caliniya.vergvoke.type.Weapon;
import caliniya.vergvoke.game.data.WorldData;
import arc.math.Mathf;

/** 命令单位所有武器持续瞄准并射击指定坐标，可选地同时移动到目标点。 */
public class FireTask extends AITask {
    public float fireX, fireY;
    public boolean move;
    public float moveX, moveY, moveRotation;
    public float moveArriveRange = 2f;
    private boolean routeSubmitted;
    private boolean moveComplete;

    public FireTask setTarget(float x, float y) {
        fireX = x;
        fireY = y;
        move = false;
        complete = false;
        finished = false;
        return this;
    }

    public FireTask moveTo(float x, float y, float rotation) {
        move = true;
        moveX = x;
        moveY = y;
        moveRotation = rotation;
        routeSubmitted = false;
        return this;
    }

    @Override
    public void run(Unit unit, float delta) {
        frameTime = delta;
        if (unit.weapons != null) {
            for (Weapon weapon : unit.weapons) {
                if (weapon == null) continue;
                weapon.commandTarget = true;
                weapon.commandX = fireX;
                weapon.commandY = fireY;
            }
        }
        if (!move) return;
        if (!routeSubmitted && !moveComplete) {
            synchronized (WorldData.moveunits) {
                unit.targetX = moveX;
                unit.targetY = moveY;
                unit.path = null;
                unit.pathIndex = 0;
                unit.pathed = false;
                if (!WorldData.moveunits.array.contains(unit)) WorldData.moveunits.add(unit);
            }
            routeSubmitted = true;
        }
        if (!moveComplete && Mathf.dst2(unit.x, unit.y, moveX, moveY) <= moveArriveRange * moveArriveRange) {
            unit.x = moveX;
            unit.y = moveY;
            unit.rotation = Angles.moveToward(unit.rotation, moveRotation,
                    (unit.type == null ? 1f : unit.type.rotationSpeed) * delta);
            if (Angles.angleDist(unit.rotation, moveRotation) <= 0.5f) {
                unit.rotation = moveRotation;
                synchronized (WorldData.moveunits) {
                    WorldData.moveunits.remove(unit);
                    unit.speedX = unit.speedY = 0f;
                    unit.path = null;
                    unit.pathed = false;
                }
                moveComplete = true;
            }
        }
    }

    /** 清除任务留下的武器坐标指令。 */
    public void clearCommand(Unit unit) {
        if (unit.weapons == null) return;
        for (Weapon weapon : unit.weapons) {
            if (weapon != null) weapon.commandTarget = false;
        }
    }

    @Override
    public void reset() {
        super.reset();
        fireX = fireY = moveX = moveY = moveRotation = 0f;
        move = false;
        moveArriveRange = 2f;
        routeSubmitted = false;
        moveComplete = false;
    }
}
