package io.github.arkosammy12.jemu.core.test.hardware.sm83;

import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.stream.Stream;

public class SM83Test {

    @TestFactory
    public Stream<DynamicTest> singleStepTests() {
        return SingleStepTestRunner.runSingleStepTests("SM83", "submodules/tests/sm83-ssts/v1", SM83SingleStepTestRunner::new);
    }

}
