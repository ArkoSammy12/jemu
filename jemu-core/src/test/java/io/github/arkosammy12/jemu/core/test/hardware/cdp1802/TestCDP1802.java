package io.github.arkosammy12.jemu.core.test.hardware.cdp1802;

import io.github.arkosammy12.jemu.core.hardware.CDP1802;
import io.github.arkosammy12.jemu.core.test.hardware.TestProcessor;

import java.util.Arrays;

public class TestCDP1802 extends CDP1802 implements TestProcessor<CDP1802TestCase> {

    public TestCDP1802(SystemBus systemBus) {
        super(systemBus);
    }

    @Override
    public void reset() {
        this.accumulator = 0x00;
        this.dataFlagRegister = false;
        this.auxiliaryHoldingRegister = 0x00;
        Arrays.fill(this.registers, 0x00);
        this.programCounterIndex = 0x00;
        this.dataPointerIndex = 0x00;
        this.lowOrderInstructionDigit = 0x00;
        this.highOrderInstructionDigit = 0x00;
        this.temporaryRegister = 0x00;
        this.interruptEnable = false;
        this.outputFlipFlop = false;

        this.machineCycleHalf = MachineCycleHalf.EXECUTE;
        this.currentMode = Mode.RUN;
        this.currentState = State.S0_FETCH;
        this.s1ExecuteSecondCycle = false;
        this.idling = false;
        this.dmaInOnLoadCycle = false;
    }

    @Override
    public void loadTestCase(CDP1802TestCase testCase) {
        CDP1802TestState initialState = testCase.getInitialState();

        this.setP(initialState.getP());
        this.setX(initialState.getX());
        this.setN(initialState.getN());
        this.setI(initialState.getI());
        this.setT(initialState.getT());
        this.setD(initialState.getD());
        this.setDF(initialState.getDF() != 0);
        this.setIE(initialState.getIE() != 0);
        this.setQ(initialState.getQ() != 0);

        for (int i = 0; i < 16; i++) {
            this.setR(i, initialState.getR(i));
        }
    }

}