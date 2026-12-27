package io.github.arkosammy12.jemu.core.test.hardware.sm83;

import io.github.arkosammy12.jemu.core.hardware.SM83;
import io.github.arkosammy12.jemu.core.test.hardware.TestProcessor;

import java.util.Arrays;

public class TestSM83<S extends SM83.SystemBus> extends SM83<S> implements TestProcessor<SM83TestCase> {

    public TestSM83(S systemBus) {
        super(systemBus);
    }

    @Override
    public void reset() {
        Arrays.fill(this.hram, 0x00);

        this.programCounter = 0x0000;
        this.stackPointer = 0x0000;
        this.instructionRegister = 0x00;
        this.x = 0;
        this.y = 0;
        this.z = 0;
        this.p = 0;
        this.q = 0;

        this.interruptMasterEnable = false;
        this.enableInterrupts = false;

        this.AF = 0x00;
        this.BC = 0x00;
        this.DE = 0x00;
        this.HL = 0x00;

        this.WZ = 0x00;

        this.machineCycleHalf = MachineCycleHalf.EXECUTE;
        this.mode = Mode.EXECUTING;
        this.opcodeIsPrefixed = false;
        this.haltBug = false;
        this.servicingInterrupt = false;
        this.machineCycleIndex = 0;
    }

    @Override
    public void loadTestCase(SM83TestCase testCase) {
        SM83TestState initialState = testCase.getInitialState();

        this.setPC(initialState.getPC());
        this.setSP(initialState.getSP());

        this.setAF((initialState.getA() << 8) | initialState.getF());
        this.setB(initialState.getB());
        this.setC(initialState.getC());
        this.setD(initialState.getD());
        this.setE(initialState.getE());
        this.setH(initialState.getH());
        this.setL(initialState.getL());

        this.setIME(initialState.getIME() != 0);
        //his.setEI(initialState.getIE() != 0);
    }

}
