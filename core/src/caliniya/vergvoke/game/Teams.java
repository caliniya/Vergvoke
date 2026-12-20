package caliniya.vergvoke.game;

import caliniya.vergvoke.base.type.*;
import caliniya.vergvoke.game.data.*;
import caliniya.vergvoke.base.ecs.*;
import caliniya.vergvoke.world.blocks.function.*;

public class Teams {

    private static TeamData[] datas;

    public static void init() {
        TeamType[] allTeams = TeamType.values();
        datas = new TeamData[allTeams.length];

        for (int i = 0; i < allTeams.length; i++) {
            datas[i] = new TeamData(allTeams[i]);
        }
    }

    public static TeamData get(TeamType team) {
        if (datas == null || team == null) {
            return null;
        }
        return datas[team.ordinal()];
    }

    /** 主线程统一统计，仓库被毁、完工或换队后自动刷新。 */
    public static void update() {
        if (datas == null) return;
        for (TeamData data : datas) {
            data.storage.clear();
            data.stored.clear();
            data.storageCapacity = data.storageUsed = 0;
        }
        EntityArs.Building.each(b -> {
            if (!(b.type instanceof Container c) || !c.available(b)) return;
            TeamData data = get(b.team);
            if (data == null) return;
            data.storage.add(b);
            data.storageCapacity += b.item.capacity;
            data.storageUsed += b.item.total();
            for (var item : Contents.items) {
                int count = b.item.getAmount(item);
                if (count > 0) data.stored.put(item, (int) Math.min(Integer.MAX_VALUE, (long) data.stored(item) + count));
            }
        });
    }
}
