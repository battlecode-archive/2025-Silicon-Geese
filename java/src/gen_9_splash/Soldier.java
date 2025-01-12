package gen_9_splash;

import battlecode.common.*;

public class Soldier {

    static MapInfo assignedTile;
    static RobotInfo nearbyPaintTower;
    static MapInfo nearestSafeTile;
    static MapInfo assignedEnemyTile;

    public static void runSoldier(RobotController rc) throws GameActionException {

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();

        // attempt refill
        // depending on how far away it is scale minimum paint it needs before refilling
        // that way it can make it back
        if (RobotPlayer.attemptRefill(rc)){
            return;
        }


        // will tower build and check for safe tiles
        // if not check for safe tiles
        MapInfo tempTile = null;
        if(!towerBuilding(rc, nearbyTiles)){
            rc.setIndicatorString("cant tower build!");
//            assignedEnemyTile = null;
            for (MapInfo patternTile : nearbyTiles) {
                if (patternTile.getMapLocation().x % 4 == 2 && patternTile.getMapLocation().x % 4 == 2  ) {
                    if(rc.canCompleteResourcePattern(patternTile.getMapLocation())){
//                        System.out.println( "Center: " +  center.x  + " " + center.y);
                        rc.completeResourcePattern(Util.getSRPCenter(patternTile.getMapLocation()));
                    }
                }

                if (patternTile.getPaint().isAlly()) {
                    if (nearestSafeTile !=  null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                        nearestSafeTile = patternTile;
                    } else if (nearestSafeTile == null) {
                        nearestSafeTile = patternTile;
                    }
                }


                boolean color = Util.getSRPPaintColor(patternTile.getMapLocation());
                if (assignedEnemyTile == null && (patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isAlly() && color != patternTile.getPaint().isSecondary() && !patternTile.getMark().isAlly())) && !patternTile.hasRuin() && (patternTile.isPassable()/* || patternTile.getMapLocation().equals(rc.getLocation())*/)) {
                    if (tempTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                        tempTile = patternTile;
                    } else if (tempTile == null) {
                        tempTile = patternTile;
                    }
                }
            }
        }
        if (tempTile != null) {
            assignedEnemyTile = tempTile;
            rc.setIndicatorString("found empty or enemy! " + assignedEnemyTile.getMapLocation() + " " + (assignedTile == null) + " " + (nearestSafeTile!=null) + " " + !assignedEnemyTile.getMark().isAlly() + " " + (rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20));

        }



        // srp building for now just paint whatever
//        for (MapInfo mapInfo : nearbyTiles) {
//            if (mapInfo.getPaint() == PaintType.EMPTY && rc.canAttack(mapInfo.getMapLocation())) {
//                rc.attack(mapInfo.getMapLocation());
//            }
//        }


        // if see enemy territory
        // go in and out
//        if (assignedEnemyTile != null && rc.canSenseLocation(assignedEnemyTile.getMapLocation())){
//            assignedEnemyTile = rc.senseMapInfo(assignedEnemyTile.getMapLocation());
//        }else {
//            assignedEnemyTile = null;
//        }
        if (assignedEnemyTile != null && !assignedEnemyTile.getMark().isAlly() && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20)
        {
            rc.setIndicatorString("Enemy Empty " + assignedEnemyTile.getMapLocation().toString());
            if (rc.canAttack(assignedEnemyTile.getMapLocation())){
//                rc.setIndicatorString("attacked for resource");
                rc.attack(assignedEnemyTile.getMapLocation(), Util.getSRPPaintColor(assignedEnemyTile.getMapLocation()));
                MapLocation center = Util.getSRPCenter(assignedEnemyTile.getMapLocation());
                if(rc.canCompleteResourcePattern(center)){
                    System.out.println( "Center: " +  center.x  + " " + center.y);
                    rc.completeResourcePattern(Util.getSRPCenter(assignedEnemyTile.getMapLocation()));
                }
                assignedEnemyTile = null;
                Navigation.wanderTarget = null;
            }
            else if (!Navigation.bugNav(rc, assignedEnemyTile.getMapLocation())) {
                assignedEnemyTile = null;
                Navigation.wanderTarget = null;
                System.out.println("cant move towards empty tile");
            }
        }
        else if (assignedEnemyTile != null && !assignedEnemyTile.getMark().isAlly() && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20)
        {
            rc.setIndicatorString("Enemy Empty " + assignedEnemyTile.getMapLocation().toString());
            if (!Navigation.bugNav(rc, nearestSafeTile.getMapLocation())) {
                nearestSafeTile = null;
            }
        }
        else if (assignedTile == null  && assignedEnemyTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20)
        {
            rc.setIndicatorString("Attack Marked Empty " + assignedEnemyTile.getMapLocation().toString());
            if (rc.canAttack(assignedEnemyTile.getMapLocation())){
//                rc.setIndicatorString("attacked for resource");
                rc.attack(assignedEnemyTile.getMapLocation(), Util.getSRPPaintColor(assignedEnemyTile.getMapLocation()));
                MapLocation center = Util.getSRPCenter(assignedEnemyTile.getMapLocation());
                if(rc.canCompleteResourcePattern(center)){
                    System.out.println( "Center: " +  center.x  + " " + center.y);
                    rc.completeResourcePattern(Util.getSRPCenter(assignedEnemyTile.getMapLocation()));
                }
                assignedEnemyTile = null;
                Navigation.wanderTarget = null;
            }
            else if (!Navigation.bugNav(rc, assignedEnemyTile.getMapLocation())) {
                assignedEnemyTile = null;
                Navigation.wanderTarget = null;
                System.out.println("cant move towards empty tile");
            }
        }
//        else {
//            rc.setIndicatorString("ball sack");
//        }

//      maybe only check every few turns?

        if (assignedEnemyTile == null){
//            MapLocation centerBoard = new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2);
//            MapLocation flippedSpawn = new MapLocation (rc.getMapWidth() - RobotPlayer.spawnTile.x, rc.getMapHeight() - RobotPlayer.spawnTile.y);

            if (Navigation.wanderTarget == null) {
                int spreadOutOrCenter = Parameters.rng.nextInt(2);
                if (spreadOutOrCenter == 0 && rc.getRoundNum() > 20){
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()*2/3, rc.getMapHeight()*2/3);
                } else {
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
                }
            }

            if (rc.isMovementReady()) {
                rc.setIndicatorString("Wander Target " + Navigation.wanderTarget.x + " " + Navigation.wanderTarget.y);
                if (!Navigation.bugNav(rc, Navigation.wanderTarget)) {
                    Navigation.wanderTarget = null;
                    Navigation.lastLeftInBugNav = null;
                }
            }


            if (Navigation.wanderTarget != null && rc.canSenseLocation(Navigation.wanderTarget)) {
                if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable())  {
                    Navigation.wanderTarget = null;
                    Navigation.lastLeftInBugNav = null;
                } else if (rc.getLocation().equals(Navigation.wanderTarget)) {
                    Navigation.wanderTarget = null;
                    Navigation.lastLeftInBugNav = null;
                }

            }
        }


        // Try to paint beneath us as we walk to avoid paint penalties.
        // Avoiding wasting paint by re-painting our own tiles.
        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (!currentTile.getPaint().isAlly() && rc.canAttack(rc.getLocation())) {
            rc.attack(rc.getLocation());
        }

        RobotPlayer.scanRefillTower(rc, nearbyTiles);
    }


    static boolean shouldWorkForTowerAtTarget(RobotController rc, MapInfo tile) throws GameActionException {
        if (!tile.hasRuin()) return false;
        if (rc.canSenseRobotAtLocation(tile.getMapLocation())) return false;


        // check if there are enemy tiles near ruin
        return true;
    }

    static void attemptTowerBuild(RobotController rc) throws GameActionException {

        if (rc.getNumberTowers() < 25) {
            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedTile.getMapLocation())) {
                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedTile.getMapLocation());
                rc.setTimelineMarker("Tower Built", 0, 255, 0);
            } else if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation())) {
                rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation());
                rc.setTimelineMarker("Tower Built", 0, 255, 0);
            }

        }

    }

    static boolean towerBuilding(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
        assignedEnemyTile = null;
        // Search for a nearby ruin to complete.
        if (assignedTile == null && rc.getNumberTowers() < 25) {
            if (rc.getTeam() == Team.B) {
                for (int i = nearbyTiles.length; --i >= 0; ) {
                    if (shouldWorkForTowerAtTarget(rc, nearbyTiles[i])) {
                        assignedTile = nearbyTiles[i];
                        break;
                    }
                }
            } else {
                for (MapInfo tile : nearbyTiles) {
                    if (shouldWorkForTowerAtTarget(rc, tile)) {
                        assignedTile = tile;
                        break;
                    }
                }
            }
        } else if (assignedTile != null && rc.getNumberTowers() < 25){
            if (rc.canSenseRobotAtLocation(assignedTile.getMapLocation())) {
                assignedTile = null;
                return false;
            }
            else {
                attemptTowerBuild(rc);
            }
        }
        else {
            System.out.println("Cancel Towering");
            assignedTile = null;
            return false;
        }

        if (rc.getNumberTowers() < 25 && assignedTile != null) {
            rc.setIndicatorString("have target!  " + assignedTile.getMapLocation().x + " " + assignedTile.getMapLocation().y);
            MapLocation targetLoc = assignedTile.getMapLocation();

            Direction dir = rc.getLocation().directionTo(targetLoc);
            if (rc.getChips() > 500) {
                if (rc.canMove(dir)) {
                    rc.move(dir);
                    // nearby tiles now out of sync
                    nearbyTiles = rc.senseNearbyMapInfos();
                }
            }
//
//            if (rc.canMove(dir)) {
//                rc.move(dir);
//                // nearby tiles now out of sync
//                nearbyTiles = rc.senseNearbyMapInfos();
//            }


            UnitType tower = Util.getTypeTowerToBuild();
            MapLocation shouldBeMarked = assignedTile.getMapLocation().subtract(dir);
            if (rc.canSenseLocation(shouldBeMarked) && rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(tower, targetLoc)){
                rc.markTowerPattern(tower, targetLoc);
                assignedEnemyTile = null;
            }


            MapInfo farthestTile = null;
            MapInfo tooFarTile = null;
            MapInfo tempTile = null;

            for (MapInfo patternTile : nearbyTiles) {

                if (patternTile.getPaint().isAlly()) {
                    if (nearestSafeTile !=  null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                        nearestSafeTile = patternTile;
                    } else if (nearestSafeTile == null) {
                        nearestSafeTile = patternTile;
                    }
                }


                boolean color = Util.getSRPPaintColor(patternTile.getMapLocation());
                if (assignedEnemyTile == null && (patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isAlly() && color != patternTile.getPaint().isSecondary() && !patternTile.getMark().isAlly())) && !patternTile.hasRuin() && (patternTile.isPassable() /*|| rc.getLocation().equals(patternTile.getMapLocation())*/)) {
                    if (tempTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                        tempTile = patternTile;
                    } else if (tempTile == null) {
                        tempTile = patternTile;
                    }
                }



                boolean useSecondaryColor = patternTile.getMark().isSecondary();
                if ((patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isSecondary() != useSecondaryColor && patternTile.getPaint().isAlly())) && !patternTile.hasRuin() && patternTile.getMark().isAlly()) {
                    if (rc.canAttack(patternTile.getMapLocation())) {
                        if (farthestTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) > rc.getLocation().distanceSquaredTo(farthestTile.getMapLocation()))
                        {
                            farthestTile = patternTile;
                        }
                        else if (farthestTile == null){
                            farthestTile = patternTile;
                        }

//                        break;
                    }else {
                        tooFarTile = patternTile;
                    }
                }
            }

            if (tempTile != null) {
                assignedEnemyTile = tempTile;
            }

            if (farthestTile == null){
                if (tooFarTile != null && Navigation.bugNav(rc, tooFarTile.getMapLocation())) {
                    boolean useSecondaryColor = tooFarTile.getMark().isSecondary();
                    if (rc.canAttack(tooFarTile.getMapLocation())) {
                        rc.setIndicatorString("attacked too far" + tooFarTile.getMapLocation().x + " " + tooFarTile.getMapLocation().y);
                        rc.attack(tooFarTile.getMapLocation(), useSecondaryColor);
                    }
                    // check if it was the last tile
                    if (Util.checkIfLastTileInPattern(tooFarTile, assignedTile)) {
                        // mark spot so that we dont come back?
                        attemptTowerBuild(rc);
//                            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc)){
//                                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc);
//                                rc.setTimelineMarker("Tower built", 0, 255, 0);
//                            }

                        assignedTile = null;
                        rc.setIndicatorString("looking for target");
                    }
                }
            }

            else {
                boolean useSecondaryColor = farthestTile.getMark().isSecondary();
                rc.attack(farthestTile.getMapLocation(), useSecondaryColor);
                rc.setIndicatorString("attacked farthest " + farthestTile.getMapLocation().x + " " + farthestTile.getMapLocation().y);
                // check if it was the last tile
                if (Util.checkIfLastTileInPattern(farthestTile, assignedTile)) {
                    // mark spot so that we dont come back?
                    attemptTowerBuild(rc);
//                            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc)){
//                                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc);
//                                rc.setTimelineMarker("Tower built", 0, 255, 0);
//                            }

                    assignedTile = null;
                    rc.setIndicatorString("looking for target");
                }
            }

            return true;
        }
        return false;

    }

}
