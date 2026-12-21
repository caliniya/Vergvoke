package caliniya.vergvoke.type.ai.task;

import arc.func.Cons2;
import arc.util.pooling.Pool.Poolable;
import caliniya.vergvoke.base.ecs.Unit;

/** 一个由后台 AI 构造、由主线程执行的单位任务。 */
public class AITask implements Poolable {
    /** 任务体已构造完成，可以交给主线程。 */
    public volatile boolean complete;
    /** 任务体执行完成，主线程会回收它。 */
    public volatile boolean finished;
    public float frameTime;
    public Cons2<Unit, Float> action;

    public AITask set(Cons2<Unit, Float> action) {
        this.action = action;
        complete = false;
        finished = false;
        frameTime = 0f;
        return this;
    }

    /** 构造任务的最后一步调用。 */
    public AITask ready() {
        complete = true;
        return this;
    }

    /** 在任务动作中调用，表示不再继续执行。 */
    public void finish() {
        finished = true;
    }

    public void run(Unit unit, float delta) {
        frameTime = delta;
        if (action != null) action.get(unit, delta);
    }

    @Override
    public void reset() {
        complete = false;
        finished = false;
        frameTime = 0f;
        action = null;
    }
}
