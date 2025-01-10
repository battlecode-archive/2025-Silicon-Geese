package generation_7_w_splashers;

public enum TileType {
    EMPTY(0b000),
    ALLY_PRIMARY(0b001),
    ALLY_SECONDARY(0b010),
    ENEMY_COLOR(0b011),
    WALL(0b100),
    RUIN(0b101),
    ALLY_TOWER(0b110),
    ENEMY_TOWER(0b111);

    private final int encoded;

    TileType(int encoded) {
        this.encoded = encoded;
    }
}