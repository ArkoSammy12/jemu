package io.github.arkosammy12.jemu.core.test.cpu;

import io.github.arkosammy12.jemu.core.hardware.Intel8080;
import io.github.arkosammy12.jemu.core.test.ssts.intel8080.Intel8080TestCase;
import io.github.arkosammy12.jemu.core.test.ssts.intel8080.Intel8080TestState;

public class TestIntel8080 extends Intel8080 {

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

}
