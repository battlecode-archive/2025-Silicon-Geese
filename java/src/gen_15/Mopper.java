package gen_15;

import battlecode.common.*;

public class Mopper {
    static MapInfo assignedRuin;
    static MapInfo assignedTile;
    static int assignedSoldierToFollow;

    static MapInfo assignedNonTowerTile;
    static MapInfo safeTile;

    public static void runMopper(RobotController rc) throws GameActionException {

        Comms.checkMessagesAndUpdateMemory(rc);

        // shitty mopper refill?
        RobotInfo[] nearbyTransferTargets = rc.senseNearbyRobots(2, rc.getTeam());
        for (RobotInfo ri : nearbyTransferTargets){
            if (ri.getType() == UnitType.SOLDIER){
                int transferAmount = Math.min(rc.getPaint()-15, ri.getType().paintCapacity-ri.getPaintAmount());
                if (transferAmount > 0){
                    if (rc.canTransferPaint(ri.getLocation(), transferAmount)){
                        rc.transferPaint(ri.getLocation(), transferAmount);
                    }
                }
            }
        }

        RobotInfo[] nearbyAllies = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo ri : nearbyAllies) {
            Comms.suggestPaintTowerLocToTower(rc, ri.getLocation());
        }

        if(RobotPlayer.attemptRefill(rc, true)){
            return;
        };

        if (rc.isMovementReady()) {
            MapInfo[] mapInfos = rc.senseNearbyMapInfos(-1);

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


            boolean overrideFoundTile= false;
            boolean foundTile = false;

            nearbyTransferTargets = rc.senseNearbyRobots(-1, rc.getTeam().opponent());

            for (MapInfo mapInfo : mapInfos) {
                if (mapInfo.getPaint().isAlly()) {
                    if (safeTile != null && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(safeTile.getMapLocation())) {
                        safeTile = mapInfo;
                    } else if (safeTile == null) {
                        safeTile = mapInfo;
                    }

                }


                // TODO fix this jawn. because now we don't stupod
                // also check if there is an enemy tile on an ally marked spot
                // if so clear it dumass

                if (assignedNonTowerTile == null && !overrideFoundTile) {
                    if (mapInfo.getPaint().isEnemy() && mapInfo.getMark().isAlly() && !mapInfo.isWall() && !mapInfo.hasRuin()){
                        tempTile = mapInfo;
                        overrideFoundTile = true;
                    }
                    if (!overrideFoundTile){
                        boolean enemyTower = false;
                        for (RobotInfo ri : nearbyTransferTargets){
                            if (ri.getType().isTowerType() && ri.getLocation().distanceSquaredTo(mapInfo.getMapLocation())<ri.getType().actionRadiusSquared){
                                enemyTower = true;
                                break;
                            }
                        }

                        if (tempTile != null && !enemyTower && mapInfo.getPaint() != PaintType.EMPTY && mapInfo.getPaint().isEnemy() && !mapInfo.hasRuin() && mapInfo.isPassable() && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                            tempTile = mapInfo;
                            foundTile = true;
                        } else if (tempTile == null) {
                            // not found still just so that it sstarts
                            tempTile = mapInfo;
                        }
                    }
                }

            }

            if (tempTile != null && foundTile) {
                assignedNonTowerTile = tempTile;
            }

            if (assignedNonTowerTile != null){
                rc.setIndicatorString("NonTowerTile " + assignedNonTowerTile.getMapLocation());
            }



            if (assignedNonTowerTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) < 1) {
                if (rc.canAttack(assignedNonTowerTile.getMapLocation())){
                    rc.attack(assignedNonTowerTile.getMapLocation());
                    assignedNonTowerTile = null;
                    Navigation.lastLeftInBugNav = null;
                }
                else if (!Navigation.bugNavMopperScaredyCat(rc, assignedNonTowerTile.getMapLocation())) {
                    assignedNonTowerTile = null;
                    Navigation.lastLeftInBugNav = null;
                } else {
                    rc.setIndicatorString("line 105");
                }
            } else if (assignedNonTowerTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) >= 1) {
                if (!Navigation.weightedBugNav(rc, safeTile.getMapLocation())) {
//                    rc.setIndicatorString("safetile " + safeTile.toString());
                    safeTile = null;
                    Navigation.lastLeftInBugNav = null;
                } else {
                    rc.setIndicatorString("line 110");
                }
            }


            // instead of following solder maybe have center bias navigation?
            // and check if its navigating on ally tiles?

            if (assignedNonTowerTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) < 15) {
                Direction dir = rc.getLocation().directionTo(assignedNonTowerTile.getMapLocation());

                if (rc.canSenseLocation(assignedNonTowerTile.getMapLocation()) && rc.canSenseLocation(rc.getLocation().add(dir))){
                    if(rc.senseMapInfo(rc.getLocation().add(dir)).getPaint().isAlly()) {
                        if(!Navigation.bugNavMopperScaredyCat(rc, assignedNonTowerTile.getMapLocation())){
//                            rc.setIndicatorString("line 122");
                            assignedNonTowerTile = null;
                            Navigation.lastLeftInBugNav = null;
                        } else {
                            rc.setIndicatorString("line 125");
                        }
                    }
                } else {
                    assignedNonTowerTile = null;
                    Navigation.lastLeftInBugNav = null;
                }
            }
            else if (Memory.currentDuty != null) {
                Navigation.wanderTarget = Memory.currentDuty.getTargetLocation();
                // System.out.println("[runMopper] no assignedNonTowerTile or safeTile in range, but have active duty! resp. to " + Memory.currentDuty);
            }
            else {
                Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()<30 ? 3 : 7, rc.getMapHeight()<30 ? 3 : 7);
                Direction dir = rc.getLocation().directionTo(Navigation.wanderTarget);
                if (rc.canSenseLocation(rc.getLocation().add(dir))) {
                    if (!Navigation.bugNavMopperScaredyCat(rc, Navigation.wanderTarget)){
//                        rc.setIndicatorString("line 137");
                        Navigation.wanderTarget = null;
                        Navigation.lastLeftInBugNav = null;
                    } else {
                        if (rc.canSenseLocation(Navigation.wanderTarget)){
                            if (rc.canSenseLocation(Navigation.wanderTarget)) {
                                if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable())  {
                                    Navigation.wanderTarget = null;
                                    Navigation.lastLeftInBugNav = null;
                                } else if (rc.getLocation().equals(Navigation.wanderTarget)) {
                                    Navigation.wanderTarget = null;
                                    Navigation.lastLeftInBugNav = null;
                                }
                            }
                        }
//                        rc.setIndicatorString("line 142");
                    }
                }
                else {
                    Navigation.wanderTarget = null;
                    Navigation.lastLeftInBugNav = null;
                }
            }

            RobotPlayer.scanRefillTower(rc);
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
