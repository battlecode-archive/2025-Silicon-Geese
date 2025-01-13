package gen_12angus;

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
        MapLocation nextLoc;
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


        // First 2 turns, spawn 2 soldiers at both towers
        if (rc.getRoundNum() <= 2) {
            if (rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
            }
        }

        //Turn 3, spawn mopper towards center at money tower
        if (rc.getRoundNum() == 3 && rc.canBuildRobot(UnitType.MOPPER, nextLoc)){
            rc.buildRobot(UnitType.MOPPER, nextLoc);
        }




        //In early game (round < 100), spawn a 2:1 ratio of soilders to moppers
        if (spawnCounter % 3 != 0){
            if (rc.getMoney() >= 1250 && rc.getRoundNum() <= 200 && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                spawnCounter++;
            }
        }
        else if (rc.getMoney() >= 1300 && rc.getRoundNum() <= 200 && rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
            rc.buildRobot(UnitType.MOPPER, nextLoc);
            spawnCounter++;
        }



        //After early-game spawning TODO: change early game rounds based on map size

        //Spawn all troops evenly
        if (rc.getRoundNum() > 200){
            switch(spawnCounter % 3){
                case 0:
                    rc.buildRobot(UnitType.MOPPER, nextLoc);
                    spawnCounter++;
                    break;
                case 1:
                    rc.buildRobot(UnitType.SPLASHER, nextLoc);
                    spawnCounter++;
                    break;
                case 2:
                    rc.buildRobot(UnitType.SOLDIER, nextLoc);
                    spawnCounter++;
                    break;
            }
        }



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
