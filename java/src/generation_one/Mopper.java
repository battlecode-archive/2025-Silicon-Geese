package generation_one;

import battlecode.common.*;

import java.awt.*;

public class Mopper {
    public static void runMopper(RobotController rc) throws GameActionException {
        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();
        // Search for a nearby ruin to complete.
        MapInfo curRuin = null;


        if (rc.getTeam() == Team.B){
            for(int i = nearbyTiles.length; --i >= 0;) {
                if (nearbyTiles[i].hasRuin()){
                    curRuin = nearbyTiles[i];
                }
            }
        }else {
            for (MapInfo tile : nearbyTiles){
                if (tile.hasRuin()){
                    curRuin = tile;
                }
            }
        }

        if (curRuin != null && rc.getRoundNum() > 50){
            MapLocation targetLoc = curRuin.getMapLocation();
            Direction dir = rc.getLocation().directionTo(targetLoc);
            if (rc.canMove(dir))
                rc.move(dir);
            // Mark the pattern we need to draw to build a tower here if we haven't already.
            MapLocation shouldBeMarked = curRuin.getMapLocation().subtract(dir);
            if (rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)){
                rc.markTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
            }
            // Fill in any spots in the pattern with the appropriate paint.
            for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)){
                if (patternTile.getMark() != patternTile.getPaint() && patternTile.getMark() != PaintType.EMPTY && patternTile.getPaint() != PaintType.EMPTY){
                    boolean useSecondaryColor = patternTile.getMark() == PaintType.ALLY_SECONDARY;
                    if (rc.canAttack(patternTile.getMapLocation())){
                        rc.attack(patternTile.getMapLocation(), useSecondaryColor);
                    } else {
                        Direction dir_to_tile = rc.getLocation().directionTo(patternTile.getMapLocation());
                        if (rc.canMove(dir_to_tile)){
                            rc.move(dir_to_tile);
                        }
                    }

                }
            }
            // Complete the ruin if we can.
            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)){
                rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
                rc.setTimelineMarker("Tower built", 0, 255, 0);
            }
        }

        // maybe only check every few turns?
        if (rc.isMovementReady()){
            Navigation.wander(rc);
            Direction dir = rc.getLocation().directionTo(Navigation.wanderTarget);
            if (rc.canMove(dir)) {
                rc.move(dir);
            }else{
                Navigation.wanderTarget = null;
            }
        }


        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (!currentTile.getPaint().isAlly() && rc.canAttack(rc.getLocation())){
            rc.attack(rc.getLocation());
        }

        // We can also move our code into different methods or classes to better organize it!
//        RobotPlayer.updateEnemyRobots(rc);
    }
}
