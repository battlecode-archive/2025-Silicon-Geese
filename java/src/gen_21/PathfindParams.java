package gen_21;

public class PathfindParams {
    float allyTileCost;
    float emptyTileCost;
    float enemyTileCost;
    float repeatPositionCost;
    float closerTileBuff;
    float tileSparsityBuff;
    float allyRobotCost;
    boolean avoidGoingDeepIntoEnemyTerritory;

    PathfindParams(float _allyTileCost,
                   float _emptyTileCost,
                   float _enemyTileCost,
                   float _repeatPositionCost,
                   float _closerTileBuff,
                   float _tileSparsityBuff,
                   float _allyRobotCost,
                   boolean _cancelEnemyLocation){
        this.allyTileCost = _allyTileCost;
        this.emptyTileCost = _emptyTileCost;
        this.enemyTileCost = _enemyTileCost;
        this.repeatPositionCost = _repeatPositionCost;
        this.closerTileBuff = _closerTileBuff;
        this.tileSparsityBuff = _tileSparsityBuff;
        this.allyRobotCost = _allyRobotCost;
        this.avoidGoingDeepIntoEnemyTerritory = _cancelEnemyLocation;
    }
}
