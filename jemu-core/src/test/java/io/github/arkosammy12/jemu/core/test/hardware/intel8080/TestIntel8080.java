package io.github.arkosammy12.jemu.core.test.hardware.intel8080;

import io.github.arkosammy12.jemu.core.hardware.Intel8080;
import io.github.arkosammy12.jemu.core.test.hardware.TestProcessor;

public class TestIntel8080 extends Intel8080 implements TestProcessor<Intel8080TestCase> {

    public TestIntel8080(SystemBus systemBus) {
        super(systemBus);
    }

    public void acceptTestCase(Intel8080TestCase testCase) {
        Intel8080TestState initialState = testCase.getInitialState();

        setPC(initialState.getRegisters().getPC());
        setSP(initialState.getRegisters().getSP());

        setFlags(initialState.getRegisters().getFlags());

        setA(initialState.getRegisters().getA());
        setB(initialState.getRegisters().getB());
        setC(initialState.getRegisters().getC());
        setD(initialState.getRegisters().getD());
        setE(initialState.getRegisters().getE());
        setH(initialState.getRegisters().getH());
        setL(initialState.getRegisters().getL());

        setINTE(initialState.getControl().getINTE());
        setHalted(initialState.getControl().getHalted());
        setEIPending(initialState.getControl().getEIPending());
    }

    @Override
    public void reset() {
        this.programCounter = 0x0000;
        this.stackPointer = 0x0000;
        this.instructionRegister = 0x00;
        this.x = 0;
        this.y = 0;
        this.z = 0;
        this.p = 0;
        this.q = 0;

        this.BC = 0x0000;
        this.DE = 0x0000;
        this.HL = 0x0000;
        this.WZ = 0x0000;

        this.accumulator = 0x00;
        this.temporaryAccumulator = 0x00;
        this.temporaryRegister = 0x00;
        this.alu = 0x00;

        this.flagRegister = 0x00;

        this.interruptFlipFlop = false;
        this.interruptEnableFlipFlop = false;

        this.tState = TState.T1;
        this.mCycle = MCycle.M1;
        this.addressLatch = 0x0000;
        this.mStatus = MStatus.INSTRUCTION_FETCH;
        this.conditionMet = false;
        this.eiPending = false;
        this.halted = false;
        this.exitingHalt = false;

        this.sync = false;
        this.dbIn = false;
        this.wr = false;

        this.holdFlipFlop = false;
        this.holdAcknowledge = false;
    }

    @Override
    public void loadTestCase(Intel8080TestCase testCase) {
        Intel8080TestState initialState = testCase.getInitialState();

        setPC(initialState.getRegisters().getPC());
        setSP(initialState.getRegisters().getSP());

        setFlags(initialState.getRegisters().getFlags());

        setA(initialState.getRegisters().getA());
        setB(initialState.getRegisters().getB());
        setC(initialState.getRegisters().getC());
        setD(initialState.getRegisters().getD());
        setE(initialState.getRegisters().getE());
        setH(initialState.getRegisters().getH());
        setL(initialState.getRegisters().getL());

        setINTE(initialState.getControl().getINTE());
        setHalted(initialState.getControl().getHalted());
        setEIPending(initialState.getControl().getEIPending());
    }

}
