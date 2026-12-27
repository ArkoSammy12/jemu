package io.github.arkosammy12.jemu.core.test.hardware.mos6502;

import io.github.arkosammy12.jemu.core.hardware.MOS6502;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import io.github.arkosammy12.jemu.core.test.nes.NES6502SingleStepTestRunner;
import io.github.arkosammy12.jemu.core.test.util.FlatTestBus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public sealed abstract class Test6502SingleStepTestRunner <P extends Test6502> extends SingleStepTestRunner<MOS6502TestCase, P, FlatTestBus<MOS6502TestCase>> implements MOS6502.SystemBus permits MOS6502SingleStepTestRunner, NES6502SingleStepTestRunner {

    @Override
    protected Class<MOS6502TestCase> getTestCaseClass() {
        return MOS6502TestCase.class;
    }

    @Override
    protected FlatTestBus<MOS6502TestCase> createTestBus() {
        return new FlatTestBus<>();
    }

    @Override
    protected void runTestCase(MOS6502TestCase testCase, P testProcessor, FlatTestBus<MOS6502TestCase> testBus) {
        List<List<Object>> cycles = testCase.getCycles();
        for (int i = 0; i < cycles.size(); i++) {
            List<Object> cycle = cycles.get(i);
            testProcessor.cycle();
            testProcessor.cycle();

            MOS6502.ReadWriteCycle readWriteCycle = cycle.get(2).equals("read") ? MOS6502.ReadWriteCycle.READ : MOS6502.ReadWriteCycle.WRITE;
            assertEquals(((Number) cycle.get(0)).intValue(), testBus.getLastAddress(), this.getMessageSupplier(testCase, "Bus access address. Cycle: %d".formatted(i)));
            assertEquals(((Number) cycle.get(1)).intValue(), testBus.getLastValue(), this.getMessageSupplier(testCase, "Bus access value. Cycle: %d".formatted(i)));
            assertEquals(readWriteCycle, testProcessor.getReadWriteCycle(), this.getMessageSupplier(testCase, "Bus access type. Cycle: %d".formatted(i)));
        }

        testProcessor.cycle();
        testProcessor.cycle();
    }

    @Override
    protected void compareProcessorState(MOS6502TestCase testCase, P testProcessor) {
        MOS6502TestState finalState = testCase.getFinalState();

        assertEquals(finalState.getPC(), testProcessor.getPC(), this.getMessageSupplier(testCase, "PC"));
        assertEquals(finalState.getSP(), testProcessor.getS(), this.getMessageSupplier(testCase, "SP"));
        assertEquals(finalState.getA(), testProcessor.getA(), this.getMessageSupplier(testCase, "A"));
        assertEquals(finalState.getX(), testProcessor.getX(), this.getMessageSupplier(testCase, "X"));
        assertEquals(finalState.getY(), testProcessor.getY(), this.getMessageSupplier(testCase, "Y"));
        assertEquals(finalState.getP(), testProcessor.getP(), this.getMessageSupplier(testCase, "P"));
    }

    @Override
    public boolean getIRQ() {
        return false;
    }

    @Override
    public boolean getNMI() {
        return false;
    }

    @Override
    public boolean getRES() {
        return false;
    }

    @Override
    public boolean getRDY() {
        return false;
    }

}