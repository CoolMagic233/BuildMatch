package me.coolmagic233.buildmatch.utils;

import cn.nukkit.level.Position;

public class PairPosition {
    private Position first;
    private Position second;

    public PairPosition(Position first, Position second) {
        this.first = first;
        this.second = second;
    }

    public Position getFirst() {
        return first;
    }

    public void setFirst(Position first) {
        this.first = first;
    }

    public Position getSecond() {
        return second;
    }

    public void setSecond(Position second) {
        this.second = second;
    }
}
