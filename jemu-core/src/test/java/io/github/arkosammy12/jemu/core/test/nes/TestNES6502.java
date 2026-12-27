package io.github.arkosammy12.jemu.core.test.nes;

import io.github.arkosammy12.jemu.core.hardware.MOS6502;
import io.github.arkosammy12.jemu.core.nes.NES6502;
import io.github.arkosammy12.jemu.core.test.hardware.mos6502.MOS6502TestCase;
import io.github.arkosammy12.jemu.core.test.hardware.mos6502.MOS6502TestState;
import io.github.arkosammy12.jemu.core.test.hardware.mos6502.Test6502;

public final class TestNES6502<S extends MOS6502.SystemBus> extends NES6502<S> implements Test6502 {

    public TestNES6502(S systemBus) {
        super(systemBus);
    }

    @Override
    public void reset() {
        this.programCounter = 0x0000;
        this.accumulator = 0x00;
        this.X = 0x00;
        this.Y = 0x00;
        this.processorStatus = M_MASK;
        this.stackPointer = 0x00;

        this.instructionRegister = -1;

        this.subCycleIndex = 0;
        this.operand = 0;
        this.address = 0;
        this.pointer = 0;
        this.target = 0;
        this.finalVar = 0;
        this.temp = 0;
        this.boundaryCrossed = false;
        this.rdyFlag = false;

        this.phase = Phase.PHI_1;
        this.readWriteCycle = ReadWriteCycle.READ;
        this.isHalted = false;
        this.lastAddress = 0;
        this.sync = false;

        this.oldNMI = false;
        this.nmiEdgeLatch = false;
        this.disablePCWrites = false;
        this.brkSource = BRKSource.RESET;
        this.pushB = false;
        this.syncOnThisPHI1 = false;
    }

    @Override
    public void loadTestCase(MOS6502TestCase testCase) {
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
        if (digit == 0xB) { // LXA, immediate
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
        } else {
            super.executeAX(digit);
        }
    }

}