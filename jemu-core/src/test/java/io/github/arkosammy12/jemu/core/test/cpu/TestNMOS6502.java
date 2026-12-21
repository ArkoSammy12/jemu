package io.github.arkosammy12.jemu.core.test.cpu;

import io.github.arkosammy12.jemu.core.hardware.MOS6502;
import io.github.arkosammy12.jemu.core.test.ssts.mos6502.MOS6502TestCase;
import io.github.arkosammy12.jemu.core.test.ssts.mos6502.MOS6502TestState;

public class TestNMOS6502<S extends MOS6502.SystemBus> extends MOS6502<S> {

    public TestNMOS6502(S systemBus) {
        super(systemBus);
    }

    public void acceptTestCase(MOS6502TestCase testCase) {

        MOS6502TestState initialState = testCase.getInitialState();

        this.setPC(initialState.getPC());
        this.setA(initialState.getA());
        this.setS(initialState.getSP());
        this.setX(initialState.getX());
        this.setY(initialState.getY());
        this.setP(initialState.getP());

        // Prevent the initial reset from being triggered
        this.brkSource = null;
    }

    @Override
    protected void executeAX(int digit) {
        switch (digit) {
            case 0xB -> { // LXA, immediate
                switch (subCycleIndex) {
                    case 0 -> {
                        setPC(getPC() + 1);
                        subCycleIndex = 1;
                    }
                    case 1 -> {
                        setOperand(systemBus.getBus().readByte(getPC()));
                        pollInterrupts();
                        subCycleIndex = 2;
                    }
                    case 2 -> {
                        setPC(getPC() + 1);
                        int value = ((getA() | 0xEE) & getOperand()) & 0xFF;
                        setA(value);
                        setX(value);
                        setFN((value & 0x80) != 0);
                        setFZ(value == 0);
                        subCycleIndex = 3;
                    }
                    case 3 -> {
                        subCycleIndex = TERMINATE_INSTRUCTION;
                    }
                }
            }
            default -> super.executeAX(digit);
        }
    }

}