package gen_17;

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

    // pathfinding weight presets
    public static double[] normal = {1.2, 1., .8};;
    public static double[] avoidEnemyTiles = {1.2, 1., .8};
    public static double[] avoidEnemyAndEmpty = {1.2, 1., .8};

    // mopppers
    public static int robotSwingThreshold = 1; // + 1 of this needed to swing

    // splashers

    // soldiers
    public static int paintRefillTrigger = 50; // when to trigger refill
    public static int paintRefillStopper = 150; // when to stop refilling
    public static int roundsBeforeSRP = 0;
    public static int attackPaintThreshold = 25;

}
