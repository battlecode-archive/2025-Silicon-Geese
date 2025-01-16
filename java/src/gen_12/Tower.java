package gen_12;

import battlecode.common.*;

import static gen_12.Global.GenericTowerType.MONEY;


public class Tower {
    static int spawnCounter = 0; // number of times this tower has spawned something

    static Direction nextSpawnDir;
    static MapLocation nextSpawnLoc;
    static boolean rightSide = false;
    static boolean topSide = false;

    public static void initTower(RobotController rc){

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

    public static void runTower(RobotController rc) throws GameActionException{
        // pick open place

        // COW POWER SPAWN PLACEMENT?


        if (rc.getRoundNum() % 2 == 0){
            nextSpawnDir = nextSpawnDir.rotateRight().rotateRight();
            nextSpawnLoc = rc.getLocation().add(nextSpawnDir).add(nextSpawnDir);
        }

        
//        MapLocation nextSpawnLoc = null;
//        spawnCounter = rc.getRoundNum();
//        if (spawnCounter % 2 == 1){
//            if (rightSide){
//                nextSpawnLoc = rc.getLocation().translate(-2, 0);
//            } else {
//                nextSpawnLoc = rc.getLocation().translate(2, 0);
//            }
//        } else {
//            if (topSide){
//                nextSpawnLoc = rc.getLocation().translate(0, -2);
//            } else {
//                nextSpawnLoc = rc.getLocation().translate(0, 2);
//            }
//        }


        if (!rc.senseMapInfo(nextSpawnLoc).isPassable() || rc.canSenseRobotAtLocation(nextSpawnLoc) || !rc.senseMapInfo(nextSpawnLoc).getPaint().isAlly()){
            MapInfo[] mis = rc.senseNearbyMapInfos(2);
            for (MapInfo mi : mis){
                if (mi.isPassable() && !rc.canSenseRobotAtLocation(mi.getMapLocation()) && mi.getPaint().isAlly()){

                    nextSpawnLoc = mi.getMapLocation();
                    break;
                }
            }
        }


        if (nextSpawnLoc == null)
            System.out.println("No build robot location");


        // Pick a random robot type to build.
        if (rc.getRoundNum() < 8 && nextSpawnLoc != null) {

            int nextRobotType = 0;
            if (rc.getMapHeight()*rc.getMapWidth()<3000){
                nextRobotType = spawnCounter % 3;
            } else {
                nextRobotType = spawnCounter % 2;
            }



            if ((nextRobotType == 1 || nextRobotType == 0) && rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            }
            else if ((nextRobotType == 2) && rc.canBuildRobot(UnitType.MOPPER, nextSpawnLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextSpawnLoc);
                System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        } else if (nextSpawnLoc != null){
            boolean checkForMoney = (rc.getChips() > UnitType.LEVEL_ONE_PAINT_TOWER.moneyCost + 100);
//            boolean checkForMoney = true;


            if (rc.getMapWidth()*rc.getMapHeight()>=3000 && rc.getRoundNum() < 125){
                if (checkForMoney && rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)) {
                    // assign random initial direction
                    rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
                    System.out.println("BUILT A SOLDIER");
                    spawnCounter += 1;
                }
            }


            int nextRobotType = spawnCounter % 5;
            if ((nextRobotType == 0 || nextRobotType == 2) && checkForMoney && rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)) {
                // assign random initial direction
                rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
                System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            } else if ((nextRobotType == 1) && checkForMoney && rc.canBuildRobot(UnitType.MOPPER, nextSpawnLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextSpawnLoc);
                System.out.println("BUILT A MOPPER");
                spawnCounter += 1;
            } else if ((nextRobotType == 3 || nextRobotType == 4) && rc.canBuildRobot(UnitType.SPLASHER, nextSpawnLoc)) {
                rc.buildRobot(UnitType.SPLASHER, nextSpawnLoc);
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
        RobotInfo[] ris = rc.senseNearbyRobots(rc.getType().actionRadiusSquared);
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

    static void disintegrateIfUseless(RobotController rc) throws GameActionException{
        if (rc.getChips() > 5000 && rc.senseNearbyRobots(-1, rc.getTeam()).length > 0 && Util.getGenericTowerType(rc) == MONEY && rc.getPaint() < 50 && rc.getRoundNum() > 150 && rc.getNumberTowers() >= 8){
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
