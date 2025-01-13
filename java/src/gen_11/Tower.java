package gen_11;

import battlecode.common.*;

import static gen_11.Global.GenericTowerType.MONEY;


public class Tower {
    static int spawnCounter = 0; // number of times this tower has spawned something

    static boolean rightSide = false;
    static boolean topSide = false;

    public static void initTower(RobotController rc){

        if (rc.getLocation().x > rc.getMapWidth()/2){
            rightSide = true;
        }

        if (rc.getLocation().y > rc.getMapHeight()/2){
            topSide = true;
        }
    }

    public static void runTower(RobotController rc) throws GameActionException{
        // pick open place


        // COW POWER SPAWN PLACEMENT?
        MapLocation nextLoc = null;
//        spawnCounter = rc.getRoundNum();
        if (spawnCounter % 2 == 1){
            if (rightSide){
                nextLoc = rc.getLocation().translate(-2, 0);
            } else {
                nextLoc = rc.getLocation().translate(2, 0);
            }
        } else {
            if (topSide){
                nextLoc = rc.getLocation().translate(0, -2);
            } else {
                nextLoc = rc.getLocation().translate(0, 2);
            }
        }

        if (!rc.senseMapInfo(nextLoc).isPassable() || rc.canSenseRobotAtLocation(nextLoc)){
            MapInfo[] mis = rc.senseNearbyMapInfos(2);
            for (MapInfo mi : mis){
                if (mi.isPassable() && !rc.canSenseRobotAtLocation(mi.getMapLocation())){
                    nextLoc = mi.getMapLocation();
                    break;
                }
            }
        }



        if (nextLoc == null)
            System.out.println("No build robot location");


        // Pick a random robot type to build.
        if (rc.getRoundNum() < 8 && nextLoc != null) {
            int nextRobotType = spawnCounter % 3;
            // change based on map size
            if ((nextRobotType == 1 || nextRobotType == 0) && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            }
            else if ((nextRobotType == 2) && rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextLoc);
                System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        } else if (nextLoc != null){
            boolean checkForMoney = (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100);
//            boolean checkForMoney = true;
            int nextRobotType = spawnCounter % 5;
            if ((nextRobotType == 0 || nextRobotType == 2) && checkForMoney && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)) {
                // assign random initial direction
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            } else if ((nextRobotType == 1) && checkForMoney && rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextLoc);
                System.out.println("BUILT A MOPPER");
                spawnCounter += 1;
            } else if ((nextRobotType == 3 || nextRobotType == 4) && rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
                rc.buildRobot(UnitType.SPLASHER, nextLoc);
                System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        }


//        disintegrateIfUseless(rc);
        upgradeTower(rc);

        // Basic Area of Effect attack each turn
        rc.attack(null);

        RobotInfo toAttack = null;

        // Also do single block attack
        RobotInfo[] ris = rc.senseNearbyRobots(9);
        for (RobotInfo ri : ris){
            if (ri.getTeam() != rc.getTeam()){
                if (ri.getType() == UnitType.SPLASHER){
                    if (toAttack != null && ri.getHealth() < toAttack.getHealth()){
                        toAttack = ri;
                    } else {
                        toAttack = ri;
                    }
                } else if (toAttack == null && ri.getType() == UnitType.SOLDIER){
                    toAttack = ri;
                }
            }
        }

        if (toAttack != null){
            rc.attack(toAttack.getLocation());
        }
    }

    static void disintegrateIfUseless(RobotController rc) {
        if (rc.getChips() > 5000 && Util.getGenericTowerType(rc) == MONEY && rc.getPaint() < 50 && rc.getRoundNum() > 200 && rc.getNumberTowers() > 8){
            rc.disintegrate();
            return;
        }
    }

    static void upgradeTower(RobotController rc) throws GameActionException{

        if (rc.getType() == UnitType.LEVEL_ONE_PAINT_TOWER){ // try to favor upgrading paint first
            if (rc.getChips() > 3000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_ONE_MONEY_TOWER){
            if (rc.getChips() > 5000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_PAINT_TOWER){
            if (rc.getChips() > 10000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_MONEY_TOWER){
            if (rc.getChips() > 10000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        }


    }

}
