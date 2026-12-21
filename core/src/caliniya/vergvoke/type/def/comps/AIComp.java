package caliniya.vergvoke.type.def.comps;

import caliniya.vergvoke.annotation.Annotations.Component;
import caliniya.vergvoke.type.ai.AI;
import caliniya.vergvoke.type.ai.task.*;

/// AI 控制组件：持有本实体的 AI 实例和一个可被新目标覆盖的待执行任务。
@Component(name = "AI", index = 10)
public class AIComp {
    public AI ai;
    public volatile AITask pendingTask;
    public AITask currentTask;

    /** 提交目标；新目标会覆盖旧的待执行目标。 */
    public void submitTask(AITask task) {
        if (task == null) return;
        synchronized (this) {
            AITask old = pendingTask;
            pendingTask = task;
            if (old != null && old != task) AITaskPool.free(old);
        }
    }

    /** 取出已构造完成的新目标。 */
    public AITask pollTask() {
        synchronized (this) {
            if (pendingTask == null || !pendingTask.complete) return null;
            AITask result = pendingTask;
            pendingTask = null;
            return result;
        }
    }
}
