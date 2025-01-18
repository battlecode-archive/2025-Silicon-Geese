package gen_15_broken;

import battlecode.common.Direction;

import java.util.Random;

public class Global {
    public static final Random rng = new Random();

    public static final Direction[] directions = {
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            Direction.WEST,
            Direction.NORTHWEST,
    };
    public enum GenericTowerType {
        NONE,
        PAINT,
        MONEY,
        DEFENSE
    }

    public static int roundsBeforeSRP = 30;

}
