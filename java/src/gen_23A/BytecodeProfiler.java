package gen_23A;

import battlecode.common.Clock;

public class BytecodeProfiler {

    public static void logBytecodeCount(String label) {
        int currBytecode = Clock.getBytecodeNum();
        // System.out.println("@" + label + ": bytecode# " + currBytecode);
    }
}
