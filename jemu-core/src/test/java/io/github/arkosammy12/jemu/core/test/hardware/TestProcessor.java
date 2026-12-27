package io.github.arkosammy12.jemu.core.test.hardware;

import io.github.arkosammy12.jemu.core.common.Processor;

public interface TestProcessor<T extends SingleStepTestCase> extends Processor {

    void reset();

    void loadTestCase(T testCase);

}