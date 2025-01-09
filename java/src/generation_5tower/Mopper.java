package generation_5tower;

import battlecode.common.*;

public class Mopper {
    static MapInfo assignedRuin;
    static int assignedSoldierToFollow;
    public static void runMopper(RobotController rc) throws GameActionException {

        if (rc.isMovementReady()) {
            MapInfo[] mapInfos = rc.senseNearbyMapInfos(-1);
            for (MapInfo mapInfo : mapInfos) {
                if (mapInfo.hasRuin() && !rc.canSenseRobotAtLocation(mapInfo.getMapLocation())) {
                    assignedRuin = mapInfo;
                }
            }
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

            if (assignedRuin != null && rc.canSenseLocation(assignedRuin.getMapLocation())) {
                mapInfos = rc.senseNearbyMapInfos(assignedRuin.getMapLocation(),8);
                rc.setIndicatorString("assigned ruin " + assignedRuin.getMapLocation().x + " " + assignedRuin.getMapLocation().y + " " + mapInfos.length);
            }

            int actionCounter = 0;
            for(MapInfo mapInfo : mapInfos) {
                if (!mapInfo.getPaint().isAlly() && mapInfo.getPaint() != PaintType.EMPTY) {
                    if(rc.canAttack(mapInfo.getMapLocation())) {
                        rc.attack(mapInfo.getMapLocation());
                        actionCounter++;
                    }
                    Direction dir = rc.getLocation().directionTo(mapInfo.getMapLocation());
                    if(rc.canMove(dir)){
                        rc.move(dir);
                        actionCounter++;
                    }

                    if (actionCounter >= 2) {
                        return;
                    }
                }
            }



            for(MapInfo mapInfo : mapInfos) {
                if (!mapInfo.getPaint().isAlly() && mapInfo.getPaint() != PaintType.EMPTY) {
                    if(rc.canAttack(mapInfo.getMapLocation())) {
                        rc.attack(mapInfo.getMapLocation());
                        return;
                    }
                }
            }


            followSoldier(rc);

            Navigation.wander(rc);
            Direction dir = rc.getLocation().directionTo(Navigation.wanderTarget);
            if (rc.canMove(dir)){
                rc.move(dir);
            }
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
