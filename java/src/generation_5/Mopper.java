package generation_5;

import battlecode.common.*;

public class Mopper {
    static MapInfo assignedRuin;
    static MapInfo assignedTile;
    static int assignedSoldierToFollow;

    static MapInfo enemyTile;
    static MapInfo safeTile;

    public static void runMopper(RobotController rc) throws GameActionException {

        if (rc.isMovementReady()) {

            RobotPlayer.attemptRefill(rc);

            MapInfo[] mapInfos = rc.senseNearbyMapInfos(-1);
//            for (MapInfo mapInfo : mapInfos) {
//                if (mapInfo.hasRuin() && !rc.canSenseRobotAtLocation(mapInfo.getMapLocation())) {
//                    assignedRuin = mapInfo;
//                }
//            }
//            if (assignedRuin == null) {
//                for (MapInfo mapInfo : mapInfos) {
//                    if (mapInfo.hasRuin() && !rc.canSenseRobotAtLocation(mapInfo.getMapLocation())) {
//                        assignedRuin = mapInfo;
//                    }
//                }
//            } else {
//                if (rc.canSenseRobotAtLocation(assignedRuin.getMapLocation())) {
//                    assignedRuin = null;
//                    rc.setIndicatorString("no ruin");
//                }
//            }

//            if (assignedRuin != null && rc.canSenseLocation(assignedRuin.getMapLocation())) {
//                mapInfos = rc.senseNearbyMapInfos(assignedRuin.getMapLocation(),8);
//                rc.setIndicatorString("assigned ruin " + assignedRuin.getMapLocation().x + " " + assignedRuin.getMapLocation().y + " " + mapInfos.length);
//            }


            int actionCounter = 0;
            boolean hasAttacked = false;
            for(MapInfo mapInfo : mapInfos) {

                if (mapInfo.getPaint().isAlly()) {
                    if (safeTile!= null && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(safeTile.getMapLocation())) {
                        safeTile = mapInfo;
                    } else if (safeTile == null) {
                        safeTile = mapInfo;
                    }
                }

                if (!hasAttacked && mapInfo == enemyTile) {
                    if(rc.canAttack(mapInfo.getMapLocation())) {
                        rc.attack(mapInfo.getMapLocation());
                        enemyTile = null;
                        hasAttacked = true;
                    }
                }

                if (!mapInfo.getPaint().isAlly() && mapInfo.getPaint() != PaintType.EMPTY) {
                    // keep trying to look for enemy tiles
                    enemyTile = mapInfo;
                    if (hasAttacked) return;
                    if(rc.canAttack(mapInfo.getMapLocation())) {
                        rc.attack(mapInfo.getMapLocation());
                        enemyTile = null;
                        hasAttacked = true;
                    }
                }
            }


//            followSoldier(rc);

            // instead of following solder maybe have center bias navigation?
            // and check if its navigating on ally tiles?

            if (enemyTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) < 30) {
                Direction dir = rc.getLocation().directionTo(enemyTile.getMapLocation());
                if(rc.canMove(dir)){
                    rc.move(dir);
                } else {
                    enemyTile = null;
                }
            }
            else if (rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) >= 30) {

            }

            else {
                Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()<30 ? 3 : 7, rc.getMapHeight()<30 ? 3 : 7);
                Direction dir = rc.getLocation().directionTo(Navigation.wanderTarget);
                if (rc.canMove(dir)){
                    rc.move(dir);
                }else {
                    Navigation.wanderTarget = null;
                }
            }


            RobotPlayer.scanRefillTower(rc, mapInfos);
        }
    }



    static boolean attemptAttackOrMove(RobotController rc, MapInfo mapInfo) throws GameActionException {
        if(rc.canAttack(mapInfo.getMapLocation())) {
            rc.attack(mapInfo.getMapLocation());
            return true;
        } else {
            Direction dir = rc.getLocation().directionTo(mapInfo.getMapLocation());
            if (rc.canMove(dir)) {
                rc.move(dir);
                return true;
            }
        }
        return false;
    }

    static void findSoldier(RobotController rc) throws GameActionException {
        RobotInfo[] robotInfos = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robotInfo : robotInfos) {
            if (robotInfo.type == UnitType.SOLDIER) {
                Direction dir = rc.getLocation().directionTo(robotInfo.getLocation());
                if (rc.canMove(dir)) {
                    rc.move(dir);
                    assignedSoldierToFollow = robotInfo.getID();
                    break;
                }
            }
        }
    }

    static void followSoldier(RobotController rc) throws GameActionException{
        if (assignedSoldierToFollow < 10000) {
            findSoldier(rc);
        } else if (rc.canSenseRobot(assignedSoldierToFollow)) {
            if (rc.isMovementReady()) {
                Direction dir = rc.getLocation().directionTo(rc.senseRobot(assignedSoldierToFollow).getLocation());
                if (rc.canMove(dir))  {
                    rc.move(dir);
                }
            }
        } else {
            assignedSoldierToFollow = 0;
            findSoldier(rc);
        }
    }
}
