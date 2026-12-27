package io.github.arkosammy12.jemu.core.test.hardware.cdp1802;

import io.github.arkosammy12.jemu.core.hardware.CDP1802;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import io.github.arkosammy12.jemu.core.test.util.FlatTestBus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class CDP1802SingleStepTestRunner extends SingleStepTestRunner<CDP1802TestCase, TestCDP1802, FlatTestBus<CDP1802TestCase>> implements CDP1802.SystemBus {

    @Override
    protected Class<CDP1802TestCase> getTestCaseClass() {
        return CDP1802TestCase.class;
    }

    @Override
    protected TestCDP1802 createTestProcessor() {
        return new TestCDP1802(this);
    }

    @Override
    protected FlatTestBus<CDP1802TestCase> createTestBus() {
        return new FlatTestBus<>();
    }

    @Override
    protected void runTestCase(CDP1802TestCase testCase, TestCDP1802 testProcessor, FlatTestBus<CDP1802TestCase> testBus) {
        List<List<Object>> cycles = testCase.getCycles();

        for (List<Object> _ : cycles) {
            testProcessor.cycle();
            testProcessor.cycle();
            // TODO: Test bus values
        }
    }

    @Override
    protected void compareProcessorState(CDP1802TestCase testCase, TestCDP1802 testProcessor) {
        CDP1802TestState finalState = testCase.getFinalState();

        assertEquals(finalState.getP(), testProcessor.getP(), this.getMessageSupplier(testCase, "P"));
        assertEquals(finalState.getX(), testProcessor.getX(), this.getMessageSupplier(testCase, "X"));
        assertEquals(finalState.getN(), testProcessor.getN(), this.getMessageSupplier(testCase, "N"));
        assertEquals(finalState.getI(), testProcessor.getI(), this.getMessageSupplier(testCase, "I"));
        assertEquals(finalState.getT(), testProcessor.getT(), this.getMessageSupplier(testCase, "T"));
        assertEquals(finalState.getD(), testProcessor.getD(), this.getMessageSupplier(testCase, "D"));
        assertEquals(finalState.getDF() != 0, testProcessor.getDF(), this.getMessageSupplier(testCase, "DF"));
        assertEquals(finalState.getIE() != 0, testProcessor.getIE(), this.getMessageSupplier(testCase, "IE"));
        assertEquals(finalState.getQ() != 0, testProcessor.getQ(), this.getMessageSupplier(testCase, "Q"));

        for (int i = 0; i < 16; i++) {
            assertEquals(finalState.getR(i), testProcessor.getR(i), this.getMessageSupplier(testCase, "R(%d)".formatted(i)));
        }
    }

    @Override
    public boolean getCLEAR() {
        return false;
    }

    @Override
    public boolean getWAIT() {
        return false;
    }

    @Override
    public boolean getDMAIN() {
        return false;
    }

    @Override
    public boolean getDMAOUT() {
        return false;
    }

    @Override
    public boolean getINT() {
        return false;
    }

    @Override
    public boolean getEF1() {
        return true;
    }

    @Override
    public boolean getEF2() {
        return true;
    }

    @Override
    public boolean getEF3() {
        return true;
    }

    @Override
    public boolean getEF4() {
        return true;
    }

    @Override
    public int readDMAIN(int address) {
        return 0;
    }

    @Override
    public void writeDMAOUT(int address, int value) {

    }

    @Override
    public int readIO(int port) {
        return 0;
    }

    @Override
    public void writeIO(int port, int value) {

    }

}