package angus_generation;

import battlecode.common.*;
import generation_5tower.Parameters;


public class Tower {
    static int spawnCounter = 0; //excludes soldiers
    static boolean attackMode = false; //Should the tower try to take map control or focus on generating resources when spawning bots?

    public static void runTower(RobotController rc) throws GameActionException {


        /*Evaluates what playstyle the tower should take based on its distance from the center.
          If within the center ~35% of the map, the tower should try to get more map control
         */
        int centerRadiusX = (int) (rc.getMapWidth() * .35);
        int centerRadiusY = (int) (rc.getMapWidth() * .35);
        //Truncation!!!!
        int middleOfMapX = rc.getMapWidth()/2;
        int middleOfMapY = rc.getMapWidth()/2;
        if (rc.getLocation().x > middleOfMapX - centerRadiusX && rc.getLocation().x < middleOfMapX + centerRadiusX && rc.getLocation().y > middleOfMapY - centerRadiusY && rc.getLocation().y < middleOfMapY + centerRadiusY){
            attackMode = true;
        }
        Direction dirToCenter = rc.getLocation().directionTo(new MapLocation(middleOfMapX, middleOfMapY));
        // First 2 turns, spawn 2 soldiers at the paint tower
        if (rc.getRoundNum() <= 2 && rc.getType() == UnitType.LEVEL_ONE_PAINT_TOWER) {
            if (rc.canBuildRobot(UnitType.SOLDIER, rc.getLocation().add(dirToCenter))){
                rc.buildRobot(UnitType.SOLDIER, rc.getLocation().add(dirToCenter));
            }
            //Nothing else to do, its the first 2 turns. Here I assume that the opps. towers aren't next to ours
            //TODO: Maybe send a message to the bot about its role?
            return;
        }

        Direction ranDir = Parameters.directions[Parameters.rng.nextInt(Parameters.directions.length)];

        //Try to have the soldiers go around the map in earlygame to explore and make patterns
        if (rc.getMoney() >= 1250 && rc.getRoundNum() <= 100 && rc.canBuildRobot(UnitType.SOLDIER, rc.getLocation().add(ranDir))){
            rc.buildRobot(UnitType.SOLDIER, rc.getLocation().add(ranDir));
        }


        //spawn splashers
        if (attackMode && rc.getMoney() >= 1400 && rc.canBuildRobot(UnitType.SPLASHER, rc.getLocation().add(dirToCenter))){
            rc.buildRobot(UnitType.SPLASHER, rc.getLocation().add(dirToCenter));
        }



        //attacking, for now just a0e attacks
        rc.attack(null);

    }



}
