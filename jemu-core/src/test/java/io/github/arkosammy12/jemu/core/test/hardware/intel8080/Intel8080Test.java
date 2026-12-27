package io.github.arkosammy12.jemu.core.test.hardware.intel8080;

import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.stream.Stream;

public class Intel8080Test {

    @TestFactory
    public Stream<DynamicTest> singleStepTests() {
        return SingleStepTestRunner.runSingleStepTests("Intel 8080", "submodules/tests/8080-ssts/v1/full/core", Intel8080SingleStepTestRunner::new, path -> path.toString().endsWith(".json.gz"));
    }

}