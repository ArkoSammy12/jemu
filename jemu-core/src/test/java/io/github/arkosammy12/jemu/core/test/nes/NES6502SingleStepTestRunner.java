package io.github.arkosammy12.jemu.core.test.nes;

import io.github.arkosammy12.jemu.core.test.hardware.mos6502.Test6502SingleStepTestRunner;

public final class NES6502SingleStepTestRunner extends Test6502SingleStepTestRunner<TestNES6502<NES6502SingleStepTestRunner>> {

    @Override
    protected TestNES6502<NES6502SingleStepTestRunner> createTestProcessor() {
        return new TestNES6502<>(this);
    }

}