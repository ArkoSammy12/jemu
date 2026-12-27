package io.github.arkosammy12.jemu.core.test.hardware;

import io.github.arkosammy12.jemu.core.common.Bus;

public interface TestBus<T extends SingleStepTestCase> extends Bus {

    void reset();

    void loadTestCase(T testCase);

    int getByte(int address);

}
