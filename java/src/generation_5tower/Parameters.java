package generation_5tower;

import battlecode.common.Direction;

import java.util.Random;

public class Parameters {

    public static final Random rng = new Random(0);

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

}
