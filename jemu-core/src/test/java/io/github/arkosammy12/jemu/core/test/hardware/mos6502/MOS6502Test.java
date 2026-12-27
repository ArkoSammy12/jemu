package io.github.arkosammy12.jemu.core.test.hardware.mos6502;

import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.stream.Stream;

public class MOS6502Test {

    @TestFactory
    public Stream<DynamicTest> singleStepTests() {
        return SingleStepTestRunner.runSingleStepTests("MOS6502", "submodules/tests/65x02-ssts/6502/v1", MOS6502SingleStepTestRunner::new);
    }

}