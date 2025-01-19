package gen_16;

import java.util.Random;

public class Global {
    public static final Random rng = new Random();


    public enum GenericTowerType {
        NONE,
        PAINT,
        MONEY,
        DEFENSE
    }

    public static double[] DefaultTileWeights = {1.2, 1.0, 100.8}; //ally, neutral, enemy
}
