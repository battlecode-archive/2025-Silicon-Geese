package generation_7_w_splashers;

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

            MapInfo tempTile = null;

            // resense the safetile
            if (safeTile != null && rc.canSenseLocation(safeTile.getMapLocation())) {
                MapInfo tempSafeTile = rc.senseMapInfo(safeTile.getMapLocation());
                if (tempSafeTile.getPaint().isAlly()) {
                   safeTile = tempSafeTile;
                } else {
                    safeTile = null;
                }
            } else if (safeTile == null){
                safeTile = null;
            }


            for (MapInfo mapInfo : mapInfos) {
                if (mapInfo.getPaint().isAlly()) {
                    if (safeTile != null && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(safeTile.getMapLocation())) {
                        safeTile = mapInfo;
                    } else if (safeTile == null) {
                        safeTile = mapInfo;
                    }

                }

                if (enemyTile == null && mapInfo.getPaint() != PaintType.EMPTY && mapInfo.getPaint().isEnemy() && !mapInfo.hasRuin() && mapInfo.isPassable()) {
                    if (tempTile != null && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                        tempTile = mapInfo;
                    } else if (tempTile == null) {
                        tempTile = mapInfo;
                    }
                }
//                if (!hasAttacked && mapInfo == enemyTile) {
//                    if(rc.canAttack(mapInfo.getMapLocation())) {
//                        rc.attack(mapInfo.getMapLocation());
//                        enemyTile = null;
//                        hasAttacked = true;
//                    }
//                }

//                if (!mapInfo.getPaint().isAlly() && mapInfo.getPaint() != PaintType.EMPTY) {
//                    // keep trying to look for enemy tiles
//                    enemyTile = mapInfo;
//                    if (hasAttacked) return;
//                    if(rc.canAttack(mapInfo.getMapLocation())) {
//                        rc.attack(mapInfo.getMapLocation());
//                        enemyTile = null;
//                        hasAttacked = true;
//                    }
//                }
            }

            if (tempTile != null) {
                enemyTile = tempTile;
            }

            if (enemyTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) < 1) {
                if (rc.canAttack(enemyTile.getMapLocation())){
                    rc.attack(enemyTile.getMapLocation());
                    enemyTile = null;
                }
                else if (!Navigation.bugNav(rc, enemyTile.getMapLocation())) {
                    enemyTile = null;
                }
            } else if (enemyTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) >= 1) {
                if (!Navigation.bugNav(rc, safeTile.getMapLocation())) {
                    safeTile = null;
                }
            }

//            if (rc.getTeam() == Team.B) {
//                for (int i = mapInfos.length; --i >= 0;) {
//                   MapInfo mapInfo = mapInfos[i];
//                    if (mapInfo.getPaint().isAlly()) {
//                        if (safeTile!= null && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(safeTile.getMapLocation())) {
//                            safeTile = mapInfo;
//                        } else if (safeTile == null) {
//                            safeTile = mapInfo;
//                        }
//                    }
//
//                    if (!hasAttacked && mapInfo == enemyTile) {
//                        if(rc.canAttack(mapInfo.getMapLocation())) {
//                            rc.attack(mapInfo.getMapLocation());
//                            enemyTile = null;
//                            hasAttacked = true;
//                        }
//                    }
//
//                    if (!mapInfo.getPaint().isAlly() && mapInfo.getPaint() != PaintType.EMPTY) {
//                        // keep trying to look for enemy tiles
//                        enemyTile = mapInfo;
//                        if (hasAttacked) return;
//                        if(rc.canAttack(mapInfo.getMapLocation())) {
//                            rc.attack(mapInfo.getMapLocation());
//                            enemyTile = null;
//                            hasAttacked = true;
//                        }
//                    }
//                }
//            }
//            else {
//                for (MapInfo mapInfo : mapInfos) {
//                    if (mapInfo.getPaint().isAlly()) {
//                        if (safeTile != null && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(safeTile.getMapLocation())) {
//                            safeTile = mapInfo;
//                        } else if (safeTile == null) {
//                            safeTile = mapInfo;
//                        }
//                    }
//
//                    if (!hasAttacked && mapInfo == enemyTile) {
//                        if (rc.canAttack(mapInfo.getMapLocation())) {
//                            rc.attack(mapInfo.getMapLocation());
//                            enemyTile = null;
//                            hasAttacked = true;
//                        }
//                    }
//
//                    if (!mapInfo.getPaint().isAlly() && mapInfo.getPaint() != PaintType.EMPTY) {
//                        // keep trying to look for enemy tiles
//                        enemyTile = mapInfo;
//                        if (hasAttacked) return;
//                        if (rc.canAttack(mapInfo.getMapLocation())) {
//                            rc.attack(mapInfo.getMapLocation());
//                            enemyTile = null;
//                            hasAttacked = true;
//                        }
//                    }
//                }
//            }


            // instead of following solder maybe have center bias navigation?
            // and check if its navigating on ally tiles?

            if (enemyTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) < Parameters.mopperPenetrateDistance) {
                Direction dir = rc.getLocation().directionTo(enemyTile.getMapLocation());

                if (rc.canSenseLocation(enemyTile.getMapLocation()) && rc.canSenseLocation(rc.getLocation().add(dir))){
                    if(rc.senseMapInfo(rc.getLocation().add(dir)).getPaint().isAlly()) {
                        if(!Navigation.bugNav(rc, enemyTile.getMapLocation())){
                            enemyTile = null;
                        }
                    }
                } else {
                    enemyTile = null;
                }
            }


            else {
                Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()<30 ? 3 : 7, rc.getMapHeight()<30 ? 3 : 7);
                Direction dir = rc.getLocation().directionTo(Navigation.wanderTarget);
                if (rc.canSenseLocation(rc.getLocation().add(dir))) {
                    if (true || rc.senseMapInfo(rc.getLocation().add(dir)).getPaint().isAlly()) {
                        if (!Navigation.bugNav(rc, Navigation.wanderTarget)){
                            Navigation.wanderTarget = null;
                        }
                    } else {
                        Navigation.wanderTarget = null;
                    }
//                    else{
//                        Direction ranDir = Parameters.directions[Parameters.rng.nextInt(Parameters.directions.length)];
//                        if (rc.canMove(ranDir)) {
//                            rc.move(ranDir);
//                        }
//                    }
                }
                else {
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
