package gen_20tuned_3;

public class PathfindParams {
    float allyTileCost;
    float emptyTileCost;
    float enemyTileCost;
    float repeatPositionCost;
    float closerTileBuff;
    float tileSparsityBuff;
    float allyRobotCost;

    PathfindParams(float _allyTileCost,
                   float _emptyTileCost,
                   float _enemyTileCost,
                   float _repeatPositionCost,
                   float _closerTileBuff,
                   float _tileSparsityBuff,
                   float _allyRobotCost){
        this.allyTileCost = _allyTileCost;
        this.emptyTileCost = _emptyTileCost;
        this.enemyTileCost = _enemyTileCost;
        this.repeatPositionCost = _repeatPositionCost;
        this.closerTileBuff = _closerTileBuff;
        this.tileSparsityBuff = _tileSparsityBuff;
        this.allyRobotCost = _allyRobotCost;
    }
}
