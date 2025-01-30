package gen_o2c;

import battlecode.common.*;

import java.util.Random;

public class Global {
    public static final Random rng = new Random();
    public static MapLocation mapCenter;
    public static int mapSize;
    public static int mapWidth;
    public static int mapHeight;
    public static int smallMapUpperLimit = 600;
    public static int mediumMapUpperLimit = 1500;

    //for easy tuning
    public static MapSize mapSizeCategory;
    public static int roundNumber = 0;
    public static int chipCount = 0;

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

    // map based parameters
    public static int maxMapSizeForPaintTowerFirst = 700;
    public static double defenseTowerSpawnDistanceFromCenter = .07; // percent of diameter from the center
    public static double defenseTowerSpawnDistanceFromCenterSmall = .125; //


    // pathfinding costs presets
    // rn setting distance buff to 0 is good
    // value other than 0 causes them to get in loops of last 8 positions
    // THIS AFFECTS THE GAME ALOT SO TUNE WELL PLEASE!
    public static PathfindParams attackPathfindParams = new PathfindParams(0.0f, 0.0f, 0.0f, 2.0f, 0.1f, 0.0f, 0.05f);
    public static PathfindParams normalPathfindParams = new PathfindParams(-0.1f, 0.0f, 0.1f, 2.0f, 0.4f, 0.1f, 0.05f);
    public static PathfindParams mopperPathfindParams = new PathfindParams(-0.1f, 0.0f, 0.3f, 2.0f, 0.1f, 0.1f, 0.05f);
    public static PathfindParams mopperWanderPathfindParams = new PathfindParams(-0.1f, 0.2f, 0.3f, 2.0f, 0.1f, 0.1f, 0.05f);
    public static PathfindParams splasherPathfindParams = new PathfindParams(0.0f, 0.0f, 0.0f, 2.0f, 2.0f, 0.2f, 0.05f);

    //spawning
    public static SpawnParams startGameSpawning = new SpawnParams(new UnitType[]{
       UnitType.SOLDIER, UnitType.SOLDIER, UnitType.MOPPER
    });
    public static SpawnParams defaultSpawning = new SpawnParams(new UnitType[]{
            UnitType.SPLASHER,
            UnitType.MOPPER,
            UnitType.SOLDIER,
            UnitType.MOPPER,
            UnitType.SOLDIER,
            UnitType.SOLDIER,
            UnitType.MOPPER,
            UnitType.SOLDIER,
            UnitType.SPLASHER,
            UnitType.SPLASHER
    });

    public static SpawnParams endGameSpawning = new SpawnParams(new UnitType[]{
            UnitType.SPLASHER, UnitType.SPLASHER, UnitType.SPLASHER, UnitType.SPLASHER, UnitType.MOPPER
    });



    //choosing tower typpes - this is based on number of towers spawned - if overflows uses last element
    public static TowerParams towerSpawning = new TowerParams(new GenericTowerType[]{
            GenericTowerType.MONEY,
            GenericTowerType.MONEY,
            GenericTowerType.MONEY,
            GenericTowerType.MONEY,
            GenericTowerType.PAINT,
            GenericTowerType.MONEY,
            GenericTowerType.MONEY,
            GenericTowerType.PAINT,
            GenericTowerType.MONEY,
            GenericTowerType.MONEY,
            GenericTowerType.PAINT,
            GenericTowerType.PAINT,
            GenericTowerType.PAINT,
            GenericTowerType.PAINT,
            GenericTowerType.MONEY
    });

    //robos
    public static RobotBehavior behavior = RobotBehavior.NORMAL;
    public static int behaviorExpires = 0;

    // mopppers
    public static int robotSwingThreshold = 1; // + 1 of this needed to swing

    // splashers
    public static int roundsForInitialSplashingRuins = 50; // set to zero if you don't want to do this

    // soldiers
    public static int roundsBeforeSRP = 0;
    public static int attackPaintThreshold = 25;
    public static int roundsBeforeAttackingRandomEmpties = 50;
    public static int srpXOffset = 2;
    public static int srpYOffset = 2;
    public static int spawnMoppersRound;
    public static int spawnSplashersRound;

    /** IMPORTANT NOTE!!!!!!!!!!!!!!! MUST UPDATE FAKE_GAUSSIAN_TOTAL_WEIGHT
     * TO BE THE TOTAL SUM OF FAKE_GAUSSIAN_WEIGHTS[] IF YOU ARE TUNING THIS!!!!!!! */
    public static final int[] FAKE_GAUSSIAN_WEIGHTS = { 8, 3, 1 };
    public static final int FAKE_GAUSSIAN_TOTAL_WEIGHT = 12;

    public static void initializeGlobalsAndNav (RobotController rc) throws GameActionException {
        Global.mapCenter = new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2);
        Global.mapSize = rc.getMapHeight()*rc.getMapWidth();
        Global.mapWidth = rc.getMapWidth();
        Global.mapHeight = rc.getMapHeight();

        if(Global.mapSize < Global.smallMapUpperLimit){
            Global.mapSizeCategory = MapSize.SMALL;
        } else if(Global.mapSize < Global.mediumMapUpperLimit){
            Global.mapSizeCategory = MapSize.MEDIUM;
        } else {
            Global.mapSizeCategory = MapSize.LARGE;
        }

        Navigation.spawnLocation = rc.getLocation();

        Navigation.xWallOppositeSpawnLocation =
                (Navigation.spawnLocation.x > (rc.getMapWidth() - Navigation.spawnLocation.x))?
                        0 : rc.getMapWidth();
        Navigation.yWallOppositeSpawnLocation =
                (Navigation.spawnLocation.y > (rc.getMapHeight() - Navigation.spawnLocation.y))?
                        0 : rc.getMapHeight();

        Navigation.xWallNearSpawnLocation = Navigation.xWallOppositeSpawnLocation == 0? rc.getMapWidth() : 0;
        Navigation.yWallNearSpawnLocation = Navigation.yWallOppositeSpawnLocation == 0? rc.getMapHeight() : 0;

        Navigation.wanderTarget = Navigation.mirrorBiasedWander(rc);

        //defining some ranges to change some parameters based on map size


        // offset srp creation based on spawn quadrant?
//            if (Navigation.spawnLocation.x > Global.mapCenter.x){
//                if ((rc.getMapWidth()-1)%4!=2){
//                    Global.srpXOffset = 0;
//                }
//            }
//            else {
//                Global.srpXOffset = 2;
//            }
//
//            if (Navigation.spawnLocation.y > Global.mapCenter.y){
//                if ((rc.getMapHeight()-1)%4!=2){
//                    Global.srpYOffset = 0;
//                }
//            }
//            else {
//                Global.srpYOffset = 2;
//            }
    }

}
