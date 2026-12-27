package io.github.arkosammy12.jemu.core.test.hardware.cdp1802;

import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.stream.Stream;

public class CDP1802Test {

    @TestFactory
    public Stream<DynamicTest> singleStepTests() {
        return SingleStepTestRunner.runSingleStepTests("CDP1802", "submodules/tests/cdp1802-ssts/v2", CDP1802SingleStepTestRunner::new);
    }

}