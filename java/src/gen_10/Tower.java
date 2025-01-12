package gen_10;

import battlecode.common.*;
import static gen_10.Global.GenericTowerType.*;


public class Tower {
    static int spawnCounter = 0; // number of times this tower has spawned something

    public static void initTower(RobotController rc){
//        if (rc.getType() == UnitType.LEVEL_ONE_MONEY_TOWER){
//            spawnCounter=1;
//        }
    }

    public static void runTower(RobotController rc) throws GameActionException{
        // pick open place
        MapLocation nextLoc = null;
        MapInfo[] mis = rc.senseNearbyMapInfos(2);
        for (MapInfo mi : mis){
            if (mi.isPassable()){
                nextLoc = mi.getMapLocation();
                break;
            }
        }


        // Pick a random robot type to build.



        if (rc.getRoundNum() < 5) {
            int nextRobotType = spawnCounter% 3;
            // change based on map size
            if ((nextRobotType == 0 || nextRobotType == 1) && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            }
            else if ((nextRobotType == 2) && rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextLoc);
                System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        } else {
            int nextRobotType = spawnCounter % 5;
            if ((nextRobotType == 0 || nextRobotType == 2) && (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100) && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)) {
                // assign random initial direction
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            } else if ((nextRobotType == 1) && (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100) && rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextLoc);
                System.out.println("BUILT A MOPPER");
                spawnCounter += 1;
            } else if ((nextRobotType == 3 || nextRobotType == 4) && rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
                rc.buildRobot(UnitType.SPLASHER, nextLoc);
                System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        }

//        if (spawnCounter < 2) {
//            if (rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
//                rc.buildRobot(UnitType.SOLDIER, nextLoc);
//                System.out.println("BUILT A SOLDIER");
//                spawnCounter += 1;
//            }
//        } else {
//            if ((nextRobotType == 0 || nextRobotType == 2) && (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100) && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)) {
//                // assign random initial direction
//                rc.buildRobot(UnitType.SOLDIER, nextLoc);
//                System.out.println("BUILT A SOLDIER");
//                spawnCounter += 1;
//            } else if ((nextRobotType == 1) && (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100) && rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
//                rc.buildRobot(UnitType.MOPPER, nextLoc);
//                System.out.println("BUILT A MOPPER");
//                spawnCounter += 1;
//            } else if ((nextRobotType == 3 || nextRobotType == 4) && rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
//                rc.buildRobot(UnitType.SPLASHER, nextLoc);
//                System.out.println("BUILT A SPLASHER");
//                spawnCounter += 1;
//            }
//        }



        // Basic Area of Effect attack each turn
        rc.attack(null);
    }

    static void disintegrateIfUseless(RobotController rc) {
        if (rc.getChips() > 5000 && Util.getGenericTowerType(rc) == MONEY && rc.getPaint() < 50){
            rc.disintegrate();
            return;
        }
    }

}
