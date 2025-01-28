package gen_o1;

import battlecode.common.*;

public class Tuning {

    /* write based on:
        MapSize Global.mapSizeCategory, int Global.numTowers, int Global.roundNumber, int Global.chipCount

        u can write presets for spawning and stuff in global then use it here
    */
    public static SpawnParams getRobotSpawnDistribution(){
        if(8 < Global.roundNumber && Global.roundNumber < 60) return Global.startGameSpawning;
        if(Global.roundNumber > 300) return Global.endGameSpawning;
        return Global.defaultSpawning;
    }

    public static TowerParams getTowerSpawnDistribution(){
        return Global.towerSpawning;
    }
}
