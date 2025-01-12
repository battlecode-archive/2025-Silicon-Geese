package gen_10;

import battlecode.common.*;

public class Soldier {

    static MapInfo assignedTile;
    static MapInfo nearestSafeTile;
    static MapInfo targetNonTowerTile;

    static boolean zerg;
    static boolean foundInitialEnemyTower;



    public static void initSoldier(RobotController rc, boolean _zurg) throws GameActionException {

        if (rc.getRoundNum() < 5) {
            zerg = true;
            Navigation.wanderTarget = new MapLocation(rc.getMapWidth()-1 - Navigation.spawnLocation.x, rc.getMapHeight()-1 - Navigation.spawnLocation.y);
        }
    }

    public static void runSoldier(RobotController rc) throws GameActionException {

        if(false){
            zergRush(rc);
            return;
        }


        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();

        // attempt refill
        // depending on how far away it is scale minimum paint it needs before refilling
        // that way it can make it back
        if (RobotPlayer.attemptRefill(rc, false)){
            rc.setIndicatorString("REFILLING RETURN TURE!");
            return;
        }


        // will tower build and check for safe tiles
        // if not check for safe tiles

        if (attackTower(rc)){

        }


        if(!towerBuilding(rc, nearbyTiles)){
            scanForNonTowerAndSafetyTile(rc, nearbyTiles);
        }



        // resense
        if (targetNonTowerTile != null && rc.canSenseLocation(targetNonTowerTile.getMapLocation())){

            if (assignedTile == null){
                targetNonTowerTile = rc.senseMapInfo(targetNonTowerTile.getMapLocation());
            } else if (assignedTile.getMapLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())<4){
                targetNonTowerTile = null;
            }

        }
        else {
            targetNonTowerTile = null;
        }

        // check to see if within safe tile and has a target
        if (targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20) {
            // attack if possible
            if (rc.canAttack(targetNonTowerTile.getMapLocation())){
                rc.setIndicatorString("attacked non tower");
                rc.attack(targetNonTowerTile.getMapLocation(), Util.getSRPPaintColor(targetNonTowerTile.getMapLocation()));
                MapLocation[] centers = Util.getSRPCenters(targetNonTowerTile.getMapLocation());
                for (MapLocation center : centers) {
                    if (rc.canCompleteResourcePattern(center)) {
                        System.out.println("Center: " + center.x + " " + center.y);
                        rc.completeResourcePattern(center);
                    }
                }
                targetNonTowerTile = null;
            }

            // other wise go to it
            else if (!Navigation.bugNav(rc, targetNonTowerTile.getMapLocation())) {
                targetNonTowerTile = null;
                System.out.println("cant move towards empty tile");
            }

        }

        else if (targetNonTowerTile != null && !targetNonTowerTile.getMark().isAlly() && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20) {
            if (!Navigation.bugNav(rc, nearestSafeTile.getMapLocation())) {
                nearestSafeTile = null;
            }
        }


        if (Navigation.wanderTarget == null) {
            int spreadOutOrCenter = Global.rng.nextInt(2);

            if (assignedTile != null){
                Navigation.biasedWander(rc, assignedTile.getMapLocation(), 5, 5);
            } else {
                if (spreadOutOrCenter == 0 && rc.getRoundNum() > 20){
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()*2/3, rc.getMapHeight()*2/3);
                } else {
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
                }
            }
        }

        if (rc.isMovementReady()) {
//            rc.setIndicatorString("Wander Target " + Navigation.wanderTarget.x + " " + Navigation.wanderTarget.y);
            if (rc.isActionReady()){
                if (Navigation.bugNav(rc, Navigation.wanderTarget)) {

                }
            }

            // BASICALLY PREVENTS MOVING INTO EMPTY TILES
            else {
                if (Navigation.bugNavMopper(rc, Navigation.wanderTarget)) {

                }
            }

        }


        if (rc.canSenseLocation(Navigation.wanderTarget)) {
            if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable())  {
                Navigation.wanderTarget = null;
                Navigation.lastLeftInBugNav = null;
            } else if (rc.getLocation().equals(Navigation.wanderTarget)) {
                Navigation.wanderTarget = null;
                Navigation.lastLeftInBugNav = null;
            }
        }
        



        // Try to paint beneath us as we walk to avoid paint penalties.
        // Avoiding wasting paint by re-painting our own tiles.

        if (!zerg){
            MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
            if (!currentTile.getPaint().isAlly() && rc.canAttack(rc.getLocation())) {
                rc.attack(rc.getLocation());
            }
        }


        RobotPlayer.scanRefillTower(rc);
    }

    static boolean attackTower(RobotController rc) throws GameActionException {
        RobotInfo[] ris = rc.senseNearbyRobots(9, rc.getTeam().opponent());
        for (RobotInfo ri : ris){
            if(ri.getType().isTowerType() && rc.canAttack(ri.getLocation())){
                rc.attack(ri.getLocation());
                return true;
            }
        }
        return false;
    }

    static void zergRush(RobotController rc) throws GameActionException{
        if (zerg){
            rc.setIndicatorString("wander target " + Navigation.wanderTarget.toString());
            boolean foundOneRn = false;

            if (!foundInitialEnemyTower && rc.getLocation().equals(Navigation.wanderTarget)){
                RobotInfo[] ris = rc.senseNearbyRobots(9);
                for (RobotInfo ri : ris){
                    if (ri.getTeam() != rc.getTeam() && ri.getType().isTowerType()){
                        Navigation.wanderTarget = ri.getLocation();
                        foundOneRn = true;
                    }
                }
            }



            if (foundOneRn){
                foundInitialEnemyTower = true;
            } else if (foundInitialEnemyTower && !foundOneRn){
                if (!rc.canSenseRobotAtLocation(Navigation.wanderTarget)){
                    zerg = false;
                    Navigation.wanderTarget = Navigation.spawnLocation;
                }
            }

            Navigation.bugNav(rc, Navigation.wanderTarget);

            if (foundInitialEnemyTower){
                if (rc.canAttack(Navigation.wanderTarget)){
                    rc.attack(Navigation.wanderTarget);
                }
            }

            return;
        }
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
                RobotPlayer.overrideRefill = true;
                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedTile.getMapLocation());
                rc.setTimelineMarker("Tower Built", 0, 255, 0);
            } else if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation())) {
                RobotPlayer.overrideRefill = true;
                rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation());
                rc.setTimelineMarker("Tower Built", 0, 255, 0);
            }

        }
    }


    static void scanForNonTowerAndSafetyTile(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException{
        targetNonTowerTile = null;
        MapInfo tempTile = null;

        for (MapInfo patternTile : nearbyTiles) {
            if (Util.isSRPCenter(patternTile.getMapLocation())) {
                if(rc.canCompleteResourcePattern(patternTile.getMapLocation())){
                    rc.completeResourcePattern(patternTile.getMapLocation());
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



            if (targetNonTowerTile == null && (patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isAlly() && color != patternTile.getPaint().isSecondary())) && !patternTile.hasRuin() && (patternTile.isPassable() || patternTile.getMapLocation().equals(rc.getLocation()))) {
                if (tempTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                    tempTile = patternTile;
                } else if (tempTile == null) {
                    tempTile = patternTile;
                }
            }
        }

        if (tempTile != null) {
            targetNonTowerTile = tempTile;
            rc.setIndicatorString("Empty " + targetNonTowerTile.getMapLocation());
        }
    }




    static boolean towerBuilding(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
        targetNonTowerTile = null;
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
            }
            else {
                attemptTowerBuild(rc);
            }
        }
        else {
            System.out.println("Cancel Towering");
            assignedTile = null;
        }

        if (rc.getNumberTowers() < 25 && assignedTile != null) {
            rc.setIndicatorString("have target!  " + assignedTile.getMapLocation().x + " " + assignedTile.getMapLocation().y);

            Global.GenericTowerType tower = Util.getTypeTowerToBuild(rc);


            MapInfo farthestTile = null;
            MapInfo tooFarTile = null;
            MapInfo tempTile = null;

            nearbyTiles = rc.senseNearbyMapInfos(assignedTile.getMapLocation(), 8);
            for (MapInfo patternTile : nearbyTiles) {

                if (patternTile.getPaint().isAlly()) {
                    if (nearestSafeTile !=  null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                        nearestSafeTile = patternTile;
                    } else if (nearestSafeTile == null) {
                        nearestSafeTile = patternTile;
                    }
                }


                boolean check = patternTile.getMapLocation().distanceSquaredTo(assignedTile.getMapLocation())>4;

                boolean color = Util.getSRPPaintColor(patternTile.getMapLocation());
                if (targetNonTowerTile == null && (patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isAlly() && color != patternTile.getPaint().isSecondary() && !patternTile.getMark().isAlly())) && !patternTile.hasRuin() && (patternTile.isPassable() || rc.getLocation().equals(patternTile.getMapLocation())) && check) {
                    if (tempTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                        tempTile = patternTile;
                    } else if (tempTile == null) {
                        tempTile = patternTile;
                    }
                }



                boolean useSecondaryColor = Util.getTowerPatternColor(rc, assignedTile, patternTile, tower);
                if ((patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isSecondary() != useSecondaryColor && patternTile.getPaint().isAlly())) && !patternTile.hasRuin()) {
                    if (rc.canAttack(patternTile.getMapLocation())) {
                        if (farthestTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) > rc.getLocation().distanceSquaredTo(farthestTile.getMapLocation()))
                        {
                            farthestTile = patternTile;
                        }
                        else if (farthestTile == null){
                            farthestTile = patternTile;
                        }
                    }else {
                        tooFarTile = patternTile;
                    }
                }
            }

            if (tempTile != null) {
                targetNonTowerTile = tempTile;
            }

            if (farthestTile == null){
                if (tooFarTile != null && Navigation.bugNav(rc, tooFarTile.getMapLocation())) {
//                    boolean useSecondaryColor = tooFarTile.getMark().isSecondary();
                    boolean useSecondaryColor = Util.getTowerPatternColor(rc, assignedTile, tooFarTile, tower);
                    if (rc.canAttack(tooFarTile.getMapLocation())) {
                        rc.setIndicatorString("attacked too far" + tooFarTile.getMapLocation().x + " " + tooFarTile.getMapLocation().y);
                        rc.attack(tooFarTile.getMapLocation(), useSecondaryColor);
                    }

                    attemptTowerBuild(rc);

                    assignedTile = null;
//                    rc.setIndicatorString("looking for target");

                }
            }

            else {
//                boolean useSecondaryColor = farthestTile.getMark().isSecondary();
                boolean useSecondaryColor = Util.getTowerPatternColor(rc, assignedTile, farthestTile, tower);
                rc.attack(farthestTile.getMapLocation(), useSecondaryColor);
                rc.setIndicatorString("attacked farthest " + farthestTile.getMapLocation().x + " " + farthestTile.getMapLocation().y);

                attemptTowerBuild(rc);

                assignedTile = null;
//                rc.setIndicatorString("looking for target");

            }

            return true;
        }
        return false;

    }

}
