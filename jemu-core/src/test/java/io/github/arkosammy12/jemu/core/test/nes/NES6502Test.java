package io.github.arkosammy12.jemu.core.test.nes;

import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.stream.Stream;

public class NES6502Test {

    @TestFactory
    public Stream<DynamicTest> singleStepTests() {
        return SingleStepTestRunner.runSingleStepTests("NES6502", "submodules/tests/65x02-ssts/nes6502/v1", NES6502SingleStepTestRunner::new);
    }

}