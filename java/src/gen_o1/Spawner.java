package gen_o1;

import battlecode.common.*;

public class Spawner {

    static int spawnCounter = 0; // number of times this tower has spawned something

    static Direction nextSpawnDir;
    static MapLocation nextSpawnLoc;
    static boolean rightSide = false;
    static boolean topSide = false;

    static int nextRobotType = 0;

    public static void initSpawner(RobotController rc) {
        if (rc.getLocation().x > rc.getMapWidth()/2){
            rightSide = true;
        }

        if (rc.getLocation().y > rc.getMapHeight()/2){
            topSide = true;
        }

        if (Math.abs(rc.getMapWidth()/2-rc.getLocation().x)>Math.abs(rc.getMapHeight()/2-rc.getLocation().y)){
            if (rightSide){
                nextSpawnDir = Direction.WEST;
            } else {
                nextSpawnDir = Direction.EAST;
            }
        }
        else {
            if (topSide){
                nextSpawnDir = Direction.SOUTH;
            } else {
                nextSpawnDir = Direction.NORTH;
            }
        }

        nextSpawnLoc = rc.getLocation().add(nextSpawnDir).add(nextSpawnDir);
    }
    public static void runSpawner(RobotController rc) throws GameActionException {
        // pick open place
        if (rc.getRoundNum() % 2 == 0){
            nextSpawnDir = nextSpawnDir.rotateRight().rotateRight();
            nextSpawnLoc = rc.getLocation().add(nextSpawnDir).add(nextSpawnDir);
        }


        if (!rc.senseMapInfo(nextSpawnLoc).isPassable() || rc.canSenseRobotAtLocation(nextSpawnLoc)){
            MapInfo[] mis = rc.senseNearbyMapInfos(2);
            for (MapInfo mi : mis){
                if (mi.isPassable() && !rc.canSenseRobotAtLocation(mi.getMapLocation())){
                    nextSpawnLoc = mi.getMapLocation();
                    break;
                }
            }
        }

        if (nextSpawnLoc == null)
            System.out.println("No build robot location");


        if (rc.getPaint() > 100) attemptBuild(rc);
    }
    static void attemptBuild(RobotController rc) throws GameActionException {
        // Always build soliders in the first 8 rounds
        if (rc.getRoundNum() < 8 && nextSpawnLoc != null) {
            if (rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
                // System.out.println("BUILT A SOLDIER");
            }
        }

        if (rc.getRoundNum() == 60) {
            // transition spawning cycle
            spawnCounter = 0;
        }

        if (rc.getChips() > 1100 && nextSpawnLoc != null) {
            UnitType robotToBuild = getNextSpawn(rc);

            if (robotToBuild == null) {
                System.out.println("WTF HAPPENED??? ROBOTTYPETOBUILD == null HOW????");
            }

            if (rc.canBuildRobot(robotToBuild, nextSpawnLoc)) {

                rc.buildRobot(robotToBuild, nextSpawnLoc);
                spawnCounter++;
            }
        }
    }
    public static UnitType getNextSpawn(RobotController rc) {

        // if we can see lots of enemy tiles,
        // or there is a nearby frontier: its splashin time
        int numEnemyTilesNearby = 0;
        for (MapInfo mi : rc.senseNearbyMapInfos()) {
            if (mi.getPaint().isEnemy()) {
                numEnemyTilesNearby++;
            }
        }

        if (8 < rc.getRoundNum() && rc.getRoundNum() < 60) {
            SpawnParams spawnParams = Global.startGameSpawning;
            nextRobotType = spawnCounter % spawnParams.size;
            return spawnParams.units[nextRobotType];
        } else {

            SpawnParams spawnParams = Global.defaultSpawning;

            nextRobotType = spawnCounter % spawnParams.size;

            if (numEnemyTilesNearby > 12) {
                return UnitType.SPLASHER;
            }

            return spawnParams.units[nextRobotType];

        }
        //return null;
    }
}
