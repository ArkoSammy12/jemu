package io.github.arkosammy12.jemu.core.test.hardware.sm83;

import io.github.arkosammy12.jemu.core.hardware.SM83;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestRunner;
import io.github.arkosammy12.jemu.core.test.util.FlatTestBus;

import java.util.List;

import static io.github.arkosammy12.jemu.core.hardware.SM83.PREFIX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.abort;

public class SM83SingleStepTestRunner extends SingleStepTestRunner<SM83TestCase, TestSM83<SM83SingleStepTestRunner>, FlatTestBus<SM83TestCase>> implements SM83.SystemBus {

    private boolean prefixed;

    @Override
    protected Class<SM83TestCase> getTestCaseClass() {
        return SM83TestCase.class;
    }

    @Override
    protected TestSM83<SM83SingleStepTestRunner> createTestProcessor() {
        return new TestSM83<>(this);
    }

    @Override
    protected FlatTestBus<SM83TestCase> createTestBus() {
        return new FlatTestBus<>();
    }

    @Override
    protected void reset() {
        super.reset();
        this.prefixed = false;
    }

    @Override
    protected void runTestCase(SM83TestCase testCase, TestSM83<SM83SingleStepTestRunner> testProcessor, FlatTestBus<SM83TestCase> testBus) {
        if (testCase.getName().startsWith("76")) {
            abort("Skipping SSTs for SM83 instruction 'halt'");
        }

        List<List<Object>> cycles = testCase.getCycles();

        testProcessor.cycle();
        testProcessor.cycle();
        if (testProcessor.getIR() == PREFIX) {
            testProcessor.cycle();
            testProcessor.cycle();
            this.prefixed = true;
        }

        for (List<Object> _ : cycles) {
            testProcessor.cycle();
            testProcessor.cycle();
            // TODO: Test bus values
        }
    }

    @Override
    protected void compareProcessorState(SM83TestCase testCase, TestSM83<SM83SingleStepTestRunner> testProcessor) {
        SM83TestState finalState = testCase.getFinalState();

        assertEquals(finalState.getPC(), (testProcessor.getPC()) - (this.prefixed ? 2: 1) & 0xFFFF, this.getMessageSupplier(testCase, "PC"));
        assertEquals(finalState.getSP(), testProcessor.getSP(), this.getMessageSupplier(testCase, "SP"));

        assertEquals(finalState.getA(), testProcessor.getA(), this.getMessageSupplier(testCase, "A"));
        assertEquals(finalState.getF(), testProcessor.getAF() & 0xFF, this.getMessageSupplier(testCase, "F"));
        assertEquals(finalState.getB(), testProcessor.getB(), this.getMessageSupplier(testCase, "B"));
        assertEquals(finalState.getC(), testProcessor.getC(), this.getMessageSupplier(testCase, "C"));
        assertEquals(finalState.getD(), testProcessor.getD(), this.getMessageSupplier(testCase, "D"));
        assertEquals(finalState.getE(), testProcessor.getE(), this.getMessageSupplier(testCase, "E"));
        assertEquals(finalState.getH(), testProcessor.getH(), this.getMessageSupplier(testCase, "H"));
        assertEquals(finalState.getL(), testProcessor.getL(), this.getMessageSupplier(testCase, "L"));

        // Test repo says to ignore the IME and IE registers for now

        /*
        assertEquals(finalState.getIME() != 0, this.cpu.getIME());
        assertEquals(finalState.IE() != 0, TODO);
         */
    }


    @Override
    public int getIE() {
        return 0;
    }

    @Override
    public int getIF() {
        return 0;
    }

    @Override
    public void setIF(int value) {

    }

    @Override
    public boolean isButtonHeld() {
        return false;
    }

    @Override
    public void onStopInstruction(boolean resetDiv) {

    }

    @Override
    public void onIDURead(int originalValue) {

    }

    @Override
    public void onIDUWrite(int originalValue) {

    }

}