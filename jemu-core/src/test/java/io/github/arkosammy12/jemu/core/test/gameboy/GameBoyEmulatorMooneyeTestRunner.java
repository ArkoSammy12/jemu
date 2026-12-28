package io.github.arkosammy12.jemu.core.test.gameboy;


import io.github.arkosammy12.jemu.core.hardware.SM83;

import java.io.IOException;
import java.nio.file.Path;

public class GameBoyEmulatorMooneyeTestRunner extends GameBoyEmulatorTestRunner {

    public GameBoyEmulatorMooneyeTestRunner(Path testROMPath, Model model) throws IOException {
        super(testROMPath, model);
    }

    @Override
    protected void onCycle() {
        if (this.registersHold(3, 5, 8, 13, 21, 34)) {
            this.setTestResult(TestResult.PASSED);
        }
        if (this.registersHold(0x42, 0x42, 0x42, 0x42, 0x42, 0x42)) {
            this.setTestResult(TestResult.FAILED);
        }
    }

    private boolean registersHold(int b, int c, int d, int e, int h, int l) {
        SM83<?> cpu = this.emulator.getCPU();
        return cpu.getB() == b && cpu.getC() == c && cpu.getD() == d && cpu.getE() == e && cpu.getH() == h && cpu.getL() == l;
    }

}