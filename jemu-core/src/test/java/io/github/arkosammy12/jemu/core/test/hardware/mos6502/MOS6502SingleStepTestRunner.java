package io.github.arkosammy12.jemu.core.test.hardware.mos6502;

public final class MOS6502SingleStepTestRunner extends Test6502SingleStepTestRunner<TestMOS6502<MOS6502SingleStepTestRunner>> {

    @Override
    protected TestMOS6502<MOS6502SingleStepTestRunner> createTestProcessor() {
        return new TestMOS6502<>(this);
    }

}