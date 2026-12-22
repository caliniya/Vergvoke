package caliniya.vergevoke.core.meta.stat;

import arc.*;
import arc.util.*;
import caliniya.vergevoke.game.data.*;

/** 数值单位定义。控制统计信息中数字的显示格式。 */
public enum StatUnit {
	none("none"),
	percent("percent", false),
	multiplier("multiplier", false),
	perSecond("perSecond", false),
	perMinute("perMinute", false),
	perShot("perShot", false),
	timesSpeed("timesSpeed", false),
	bool("boolean", false),
	blocks("blocks", false),
	blocksSquared("blocksSquared"),
	tilesSecond("tilesSecond"),
	degrees("degrees"),
	degreesSecond("degreesSecond"),
	seconds("seconds"),
	minutes("minutes"),
	shots("shots"),
	shotsSecond("shotsSecond"),
	items("items"),
	itemsSecond("itemsSecond");

	public final String name;
	public final boolean space;
	public @Nullable String icon;
	public final String localizedName;

	StatUnit(String name, boolean space) {
		this.name = name;
		this.space = space;
		this.localizedName = Core.bundle.get("statUnit." + name);
	}

	StatUnit(String name) {
		this(name, true);
	}

	public StatUnit icon(String icon) {
		this.icon = icon;
		return this;
	}

	/** 格式化统计数值 */
	public String format(float value) {
		if (this == none)
			return String.valueOf(Math.round(value));
		if (this == percent)
			return Math.round(value * 100) + localizedName;
		if (this == multiplier)
			return "×" + Math.round(value) + localizedName;
		if (this == blocks)
			value /= WorldData.TILE_SIZE;
		if (this == bool)
			return value == 1f ? Core.bundle.get("statUnit.true") : Core.bundle.get("statUnit.false");
		String num = switch (this) {
			case blocks, tilesSecond, seconds, shotsSecond, perShot ->
					Strings.autoFixed(Math.round(value * 100f) / 100f, 2);
			default -> String.valueOf(Math.round(value));
		};
		return num + (space ? " " : "") + localizedName;
	}
}
