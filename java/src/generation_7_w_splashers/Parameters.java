package generation_7_w_splashers;

import battlecode.common.Direction;

import java.util.Random;

public class Parameters {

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

    public static final int mopperPenetrateDistance = 15;

}
