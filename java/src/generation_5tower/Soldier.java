package generation_5tower;

import battlecode.common.*;

public class Soldier {

    static MapInfo assignedTile;
    static RobotInfo nearbyPaintTower;

    public static void runSoldier(RobotController rc) throws GameActionException {

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();

//         before anything check paint levels
        if (nearbyPaintTower != null) {
            if (rc.getPaint() < rc.getType().paintCapacity / 4) {
                int transferAmount = Math.min(rc.getType().paintCapacity - rc.getPaint(), nearbyPaintTower.getPaintAmount());
                if (!rc.canSenseRobotAtLocation(nearbyPaintTower.getLocation()) || !rc.canTransferPaint(nearbyPaintTower.getLocation(), -transferAmount)) {
                    if (rc.isMovementReady()) {
                        Direction dir = rc.getLocation().directionTo(nearbyPaintTower.getLocation());
                        if (rc.canMove(dir)) {
                            rc.move(dir);
                        }
                    }
                } else {
                    rc.transferPaint(nearbyPaintTower.getLocation(), -transferAmount);
                }
                return;
            }
        }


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
        } else {
            if (rc.canSenseRobotAtLocation(assignedTile.getMapLocation())) {
                assignedTile = null;
            }
            else {
                attemptTowerBuild(rc);
            }
//            assignedTile = null;
//            if (rc.getTeam() == Team.B) {
//                for (int i = nearbyTiles.length; --i >= 0; ) {
//                    if (shouldWorkForTowerAtTarget(rc, nearbyTiles[i])) {
//                        assignedTile = nearbyTiles[i];
//                        break;
//                    }
//                }
//            } else {
//                for (MapInfo tile : nearbyTiles) {
//                    if (shouldWorkForTowerAtTarget(rc, tile)) {
//                        assignedTile = tile;
//                        break;
//                    }
//                }
//            }
        }


        if (rc.getNumberTowers() < 25 && assignedTile != null) {
            rc.setIndicatorString("have target!  " + assignedTile.getMapLocation().x + " " + assignedTile.getMapLocation().y);
            MapLocation targetLoc = assignedTile.getMapLocation();
            Direction dir = rc.getLocation().directionTo(targetLoc);
            if (rc.canMove(dir))
                rc.move(dir);


            UnitType tower = Util.getTypeTowerToBuild();
            MapLocation shouldBeMarked = assignedTile.getMapLocation().subtract(dir);
            if (rc.canSenseLocation(shouldBeMarked) && rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(tower, targetLoc)){
                rc.markTowerPattern(tower, targetLoc);
            }



            // Fill in any spots in the pattern with the appropriate paint.
            for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)) {
//                boolean useSecondaryColor = Util.getRuinPaintMarkNeeded(patternTile, assignedTile);
                boolean useSecondaryColor = patternTile.getMark().isSecondary();
                if ((patternTile.getPaint() == PaintType.EMPTY || patternTile.getPaint().isSecondary() != useSecondaryColor) && !patternTile.hasRuin()) {
                    if (rc.canAttack(patternTile.getMapLocation())) {
                        rc.attack(patternTile.getMapLocation(), useSecondaryColor);
                        // check if it was the last tile
                        if (Util.checkIfLastTileInPattern(patternTile, assignedTile)) {
                            // mark spot so that we dont come back?
                            attemptTowerBuild(rc);
//                            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc)){
//                                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc);
//                                rc.setTimelineMarker("Tower built", 0, 255, 0);
//                            }

                            assignedTile = null;
                            rc.setIndicatorString("looking for target");
                        }

                        break;
                    }
                }
            }

        }

//      maybe only check every few turns?
        Navigation.wander(rc);
        Direction dir = rc.getLocation().directionTo(Navigation.wanderTarget);
        if (rc.canMove(dir)) {
            rc.move(dir);
        } else {
            Navigation.wanderTarget = null;
        }


        // Try to paint beneath us as we walk to avoid paint penalties.
        // Avoiding wasting paint by re-painting our own tiles.
        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (!currentTile.getPaint().isAlly() && rc.canAttack(rc.getLocation())) {
            rc.attack(rc.getLocation());
        }

        if (RobotPlayer.turnCount % 1 == 0) {
            for (MapInfo mapInfo : nearbyTiles) {
                if (mapInfo.hasRuin() && rc.canSenseRobotAtLocation(mapInfo.getMapLocation())) {
                    RobotInfo ri = rc.senseRobotAtLocation(mapInfo.getMapLocation());
                    if (ri.getTeam() == rc.getTeam() && ri.getType() == UnitType.LEVEL_ONE_PAINT_TOWER) {
                        nearbyPaintTower = ri;
                    } else if (nearbyPaintTower == null) {
                        nearbyPaintTower = ri;
                    }
                }
            }
        }


    }


    static boolean shouldWorkForTowerAtTarget(RobotController rc, MapInfo tile) throws GameActionException {
        if (!tile.hasRuin()) return false;
        if (rc.canSenseRobotAtLocation(tile.getMapLocation())) return false;


        // check if there are enemy tiles near ruin
        return true;
//        MapInfo[] mapInfos = rc.senseNearbyMapInfos(tile.getMapLocation(), 4);
//
//        for (MapInfo mi : mapInfos) {
//            if (mi.getPaint() == PaintType.EMPTY && !mi.hasRuin()) {
//                return true;
//            }
//        }
//
//        return false;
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

}
