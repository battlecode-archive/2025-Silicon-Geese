package gen_18;

import battlecode.common.*;

public class Mopper {
    static MapInfo assignedRuin;
    static MapInfo assignedTile;
    static int assignedSoldierToFollow;

    static MapInfo assignedNonTowerTile;
    static MapInfo safeTile;

    static int[] swingCheck = new int[4];

    public static void runMopper(RobotController rc) throws GameActionException {
        Comms.checkMessagesAndUpdateMemory(rc);
        RobotPlayer.scanRefillTower(rc);


        if (rc.isActionReady()){
            // attack!
            // iterate through directions?
            // radius sqrt(7) so that basically 5x5 without the corners
            RobotInfo[] swingables = rc.senseNearbyRobots(7, rc.getTeam().opponent());
            int swingableLength = swingables.length;
            for (int i = swingableLength; --i >= 0;){
                if (swingables[i].getType().isTowerType()) continue;
                if (swingables[i].getLocation().x > rc.getLocation().x){
                    swingCheck[1]++; // right side
                } else if (swingables[i].getLocation().x < rc.getLocation().x){
                    swingCheck[3]++; // left side
                }

                if (swingables[i].getLocation().y > rc.getLocation().y){
                    swingCheck[0]++; // above
                } else if (swingables[i].getLocation().y < rc.getLocation().y){
                    swingCheck[2]++; // below
                }
            }
            int maxIndex = 3;
            for (int i = 3; --i>=0;){
                if (swingCheck[i] > swingCheck[maxIndex]){
                    maxIndex = i;
                }
            }
//            if (swingCheck[maxIndex] <= 0) maxIndex = 10; // make it out of bounds so that we don't try to attack

            // only worth if there is more one robot
            if (swingCheck[maxIndex]> Global.robotSwingThreshold){
                rc.setIndicatorString("about to swing!");
                if (rc.canMopSwing(Global.directions[maxIndex*2])){
                    rc.mopSwing(Global.directions[maxIndex*2]);
                    rc.setIndicatorString("swung!");
                } else {
                    for (int i = 4; --i>=0;){
                        if (swingCheck[i] > Global.robotSwingThreshold && rc.canMopSwing(Global.directions[i*2])) {
                            rc.mopSwing(Global.directions[i*2]);
                            rc.setIndicatorString("swung!");
                            break;
                        }
                    }
                }
            }

            swingCheck[0] = 0; swingCheck[1] = 0; swingCheck[2] = 0; swingCheck[3] = 0;
        }




        if(RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/5, (int) (rc.getType().paintCapacity/2.5),  true)){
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


            boolean overrideFoundTile = false;
            boolean foundTile = false;

            RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam().opponent());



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
                        for (RobotInfo ri : ris){
                            if (ri.getType().isTowerType() && ri.getLocation().distanceSquaredTo(mapInfo.getMapLocation())<ri.getType().actionRadiusSquared){
                                enemyTower = true;
                                break;
                            }
                        }

                        if (tempTile != null && !enemyTower && mapInfo.getPaint().isEnemy() && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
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
//                rc.setIndicatorString("NonTowerTile " + assignedNonTowerTile.getMapLocation());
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
//                    rc.setIndicatorString("line 105");
                }
            } else if (assignedNonTowerTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) >= 1) {
                if (!Navigation.bugNav(rc, safeTile.getMapLocation())) {
//                    rc.setIndicatorString("safetile " + safeTile.toString());
                    safeTile = null;
                    Navigation.lastLeftInBugNav = null;
                } else {
//                    rc.setIndicatorString("line 110");
                }
            }


            // instead of following solder maybe have center bias navigation?
            // and check if its navigating on ally tiles?

            if (assignedNonTowerTile != null && safeTile != null && rc.getLocation().distanceSquaredTo(safeTile.getMapLocation()) < 15) {
                Direction dir = rc.getLocation().directionTo(assignedNonTowerTile.getMapLocation());

                if (rc.canSenseLocation(assignedNonTowerTile.getMapLocation()) && rc.canSenseLocation(rc.getLocation().add(dir))){
                    if(rc.senseMapInfo(rc.getLocation().add(dir)).getPaint().isAlly()) {
                        // don't move into it immediately?
                        if(rc.isActionReady() && !Navigation.bugNavMopperScaredyCat(rc, assignedNonTowerTile.getMapLocation())){
//                            rc.setIndicatorString("line 122");
                            assignedNonTowerTile = null;
                            Navigation.lastLeftInBugNav = null;
                        } else {
//                            rc.setIndicatorString("line 125");
                        }
                    }
                } else {
                    assignedNonTowerTile = null;
                    Navigation.lastLeftInBugNav = null;
                }
            }


            else {
                Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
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


            // at the end cuz i dont want to prioritize action on this
            // crappy mopper refill?
            ris = rc.senseNearbyRobots(-1, rc.getTeam());
            for (RobotInfo ri : ris){
                if (ri.getType().isRobotType()){
                    if (ri.getType() == UnitType.MOPPER){
                        int transferAmount = rc.getPaint() - (rc.getPaint() + ri.getPaintAmount()) / 2;
                        if (rc.getPaint() > ri.getPaintAmount() && rc.canTransferPaint(ri.getLocation(), transferAmount)){
                            rc.transferPaint(ri.getLocation(), transferAmount);
                        }
                    }
                    else {
                        int transferAmount = Math.min(rc.getPaint()-30, ri.getType().paintCapacity-ri.getPaintAmount());
                        if (transferAmount > 20){
                            if (rc.canTransferPaint(ri.getLocation(), transferAmount)){
                                rc.transferPaint(ri.getLocation(), transferAmount);
                            }
                        }
                    }
                }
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
