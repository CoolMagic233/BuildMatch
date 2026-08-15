package me.coolmagic233.buildmatch.room;

import cn.nukkit.level.Position;
import lombok.Data;
import me.coolmagic233.buildmatch.utils.PairPosition;

import java.util.List;
@Data
public class Template {
    private String name;

    private String levelName;

    private List<PairPosition> floorPositions;

    private List<Position> startPositions;

    private List<String> themes;

    private int maxPlayerSize;

    private Position waitPos;

    private int startLimitY;

    private int endLimitY;

    public Template(String name, String levelName, List<PairPosition> floorPositions, List<Position> startPositions, List<String> themes, int maxPlayerSize, Position waitPos, int startLimitY, int endLimitY) {
        this.name = name;
        this.levelName = levelName;
        this.floorPositions = floorPositions;
        this.startPositions = startPositions;
        this.themes = themes;
        this.maxPlayerSize = maxPlayerSize;
        this.waitPos = waitPos;
        this.startLimitY = startLimitY;
        this.endLimitY = endLimitY;
    }
}

