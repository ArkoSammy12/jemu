package io.github.arkosammy12.jemu.core.hardware;

import io.github.arkosammy12.jemu.core.exceptions.EmulatorException;
import io.github.arkosammy12.jemu.core.common.Processor;

public class SM83<S extends SM83.SystemBus> implements Processor {

    public static final int JOYP_BIT = 4;
    public static final int SERIAL_BIT = 3;
    public static final int TIMER_BIT = 2;
    public static final int LCD_BIT = 1;
    public static final int VBLANK_BIT = 0;

    public static final int JOYP_MASK = 1 << JOYP_BIT;
    public static final int SERIAL_MASK = 1 << SERIAL_BIT;
    public static final int TIMER_MASK = 1 << TIMER_BIT;
    public static final int LCD_MASK = 1 << LCD_BIT;
    public static final int VBLANK_MASK = 1 << VBLANK_BIT;

    private static final int JOYP_INT_VECTOR = 0x0060;
    private static final int SERIAL_INT_VECTOR = 0x0058;
    private static final int TIMER_INT_VECTOR = 0x0050;
    private static final int LCD_INT_VECTOR = 0x0048;
    private static final int VBL_INT_VECTOR = 0x0040;

    private static final int Z_MASK = 1 << 7;
    private static final int N_MASK = 1 << 6;
    private static final int H_MASK = 1 << 5;
    private static final int C_MASK = 1 << 4;

    public static final int PREFIX = 0xCB;
    protected static final int TERMINATE_INSTRUCTION = -1;

    protected final S systemBus;

    protected final int[] hram = new int[127];

    protected int programCounter; // PC, 16 bits
    protected int stackPointer; // SP, 16 bits
    protected int instructionRegister; // IR, 8 bits
    protected int x;
    protected int y;
    protected int z;
    protected int p;
    protected int q;

    protected boolean interruptMasterEnable;
    protected boolean enableInterrupts;

    protected int AF; // 16 bits
    protected int BC; // 16 bits
    protected int DE; // 16 bits
    protected int HL; // 16 bits

    protected int WZ; // 16 bits

    protected MachineCycleHalf machineCycleHalf = MachineCycleHalf.EXECUTE;
    protected Mode mode = Mode.EXECUTING;
    protected boolean opcodeIsPrefixed = false;
    protected boolean haltBug = false;
    protected boolean servicingInterrupt = false;
    protected int machineCycleIndex = 0;

    public SM83(S systemBus) {
        this.systemBus = systemBus;
    }

    public Mode getMode() {
        return this.mode;
    }

    public int readHRAM(int address) {
        return this.hram[address & 0x7F];
    }

    public void writeHRAM(int address, int value) {
        this.hram[address & 0x7F] = value & 0xFF;
    }

    protected void setPC(int value) {
        this.programCounter = value & 0xFFFF;
    }

    public int getPC() {
        return this.programCounter;
    }

    protected void setSP(int value) {
        this.stackPointer = value & 0xFFFF;
    }

    public int getSP() {
        return this.stackPointer;
    }

    protected void setIR(int value) {
        this.instructionRegister = value & 0xFF;
        this.x = getX(this.instructionRegister);
        this.y = getY(this.instructionRegister);
        this.z = getZ(this.instructionRegister);
        this.p = getP(this.instructionRegister);
        this.q = getQ(this.instructionRegister);
    }

    public int getIR() {
        return this.instructionRegister;
    }

    protected void setIME(boolean value) {
        this.interruptMasterEnable = value;
    }

    public boolean getIME() {
        return this.interruptMasterEnable;
    }

    protected void setEI(boolean value) {
        this.enableInterrupts = value;
    }

    private boolean getEI() {
        return this.enableInterrupts;
    }

    protected void setAF(int value) {
        this.AF = value & 0xFFF0;
    }

    public int getAF() {
        return this.AF;
    }

    protected void setBC(int value) {
        this.BC = value & 0xFFFF;
    }

    private int getBC() {
        return this.BC;
    }

    protected void setDE(int value) {
        this.DE = value & 0xFFFF;
    }

    public int getDE() {
        return this.DE;
    }

    protected void setHL(int value) {
        this.HL = value & 0xFFFF;
    }

    public int getHL() {
        return this.HL;
    }

    protected void setA(int value) {
        setAF((value & 0xFF) << 8 | (this.getAF() & 0xFF));
    }

    public int getA() {
        return (this.AF & 0xFF00) >>> 8;
    }

    protected void setFZ(boolean value) {
        setAF(value ? getAF() | Z_MASK : getAF() & ~Z_MASK);
    }

    public boolean getFZ() {
        return (getAF() & Z_MASK) != 0;
    }

    protected void setFN(boolean value) {
        setAF(value ? getAF() | N_MASK : getAF() & ~N_MASK);
    }

    public boolean getFN() {
        return (getAF() & N_MASK) != 0;
    }

    protected void setFH(boolean value) {
        setAF(value ? getAF() | H_MASK : getAF() & ~H_MASK);
    }

    public boolean getFH() {
        return (getAF() & H_MASK) != 0;
    }

    protected void setFC(boolean value) {
        setAF(value ? getAF() | C_MASK : getAF() & ~C_MASK);
    }

    public boolean getFC() {
        return (getAF() & C_MASK) != 0;
    }

    protected void setB(int value) {
        setBC((value & 0xFF) << 8 | getC());
    }

    public int getB() {
        return (this.BC & 0xFF00) >>> 8;
    }

    protected void setC(int value) {
        setBC(this.getB() << 8 | (value & 0xFF));
    }

    public int getC() {
        return this.BC & 0xFF;
    }

    protected void setD(int value) {
        setDE((value & 0xFF) << 8 | getE());
    }

    public int getD() {
        return (this.DE & 0xFF00) >>> 8;
    }

    protected void setE(int value) {
        setDE(getD() << 8 | (value & 0xFF));
    }

    public int getE() {
        return this.DE & 0xFF;
    }

    protected void setH(int value) {
        setHL((value & 0xFF) << 8 | getL());
    }

    public int getH() {
        return (this.HL & 0xFF00) >>> 8;
    }

    protected void setL(int value) {
        setHL(getH() << 8 | (value & 0xFF));
    }

    public int getL() {
        return this.HL & 0xFF;
    }

    protected void setWZ(int value) {
        this.WZ = value & 0xFFFF;
    }

    public int getWZ() {
        return this.WZ;
    }

    protected void setW(int value) {
        setWZ((value & 0xFF) << 8 | getZ());
    }

    public int getW() {
        return (this.WZ & 0xFF00) >>> 8;
    }

    protected void setZ(int value) {
        setWZ(getW() << 8 | (value & 0xFF));
    }

    public int getZ() {
        return this.WZ & 0xFF;
    }

    public int cycle() {
        switch (this.machineCycleHalf) {
            case EXECUTE -> {
                if (getEI()) {
                    setEI(false);
                    setIME(true);
                }

                if (this.machineCycleIndex >= 0) {
                    if (this.servicingInterrupt) {
                        this.serviceInterrupt();
                    } else if (this.opcodeIsPrefixed) {
                        this.executePrefixed();
                    } else {
                        this.execute();
                    }
                    if (this.machineCycleIndex < 0) {
                        this.opcodeIsPrefixed = false;
                    }
                }
            }
            case NEXT_STATE -> {
                if (this.machineCycleIndex < 0) {
                    setIR(this.systemBus.getBus().readByte(getPC()));
                    if (!this.haltBug) {
                        setPC(getPC() + 1);
                    }
                    this.haltBug = false;

                    if (!this.opcodeIsPrefixed && getIME() && interruptsPending()) {
                        this.servicingInterrupt = true;
                        machineCycleIndex = 0;
                    } else if (getIR() == PREFIX && !this.opcodeIsPrefixed) {
                        this.opcodeIsPrefixed = true;
                    } else {
                        machineCycleIndex = 0;
                    }
                }
            }
        }

        this.machineCycleHalf = this.machineCycleHalf.getOpposite();
        return 0;
    }

    private void serviceInterrupt() {
        switch (machineCycleIndex) {
            case 0 -> {
                setPC(getPC() - 1);
                setIME(false);
                machineCycleIndex = 1;
            }
            case 1 -> {
                setSP(getSP() - 1);
                machineCycleIndex = 2;
            }
            case 2 -> {
                systemBus.getBus().writeByte(getSP(), (getPC() & 0xFF00) >>> 8);
                setSP(getSP() - 1);
                setZ(systemBus.getIE());
                machineCycleIndex = 3;
            }
            case 3 -> {
                systemBus.getBus().writeByte(getSP(), getPC() & 0xFF);
                setW(systemBus.getIF());
                machineCycleIndex = 4;
            }
            case 4 -> {
                int IF = getW();
                int IE = getZ();
                int interruptMask = getInterruptMask(IF, IE);
                systemBus.setIF(systemBus.getIF() & ~interruptMask);
                setPC(getInterruptVector(interruptMask));
                this.servicingInterrupt = false;
                machineCycleIndex = TERMINATE_INSTRUCTION;
            }
        }
    }

    protected boolean interruptsPending() {
        return (systemBus.getIE() & systemBus.getIF() & 0x1F) != 0;
    }

    private static int getInterruptMask(int IF, int IE) {
        int intersection = IF & IE & 0x1F;
        return intersection & -intersection;
    }

    private static int getInterruptVector(int servicingInterruptMask) {
        return switch (servicingInterruptMask) {
            case VBLANK_MASK -> VBL_INT_VECTOR;
            case LCD_MASK -> LCD_INT_VECTOR;
            case TIMER_MASK -> TIMER_INT_VECTOR;
            case SERIAL_MASK -> SERIAL_INT_VECTOR;
            case JOYP_MASK -> JOYP_INT_VECTOR;
            default -> 0x0000;
        };
    }

    protected void execute() {
        switch (x) {
            case 0 -> {
                switch (z) {
                    case 0 -> {
                        switch (y) {
                            case 0 -> { // NOP
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 1 -> { // LD (nn), SP
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setW(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        systemBus.getBus().writeByte(getWZ(), getSP() & 0xFF);
                                        setWZ(getWZ() + 1);
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        systemBus.getBus().writeByte(getWZ(), (getSP() & 0xFF00) >>> 8);
                                        machineCycleIndex = 4;
                                    }
                                    case 4 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 2 -> { // STOP
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        if (this.systemBus.isButtonHeld()) {
                                            if (this.interruptsPending()) {
                                                this.systemBus.onStopInstruction(false);
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            } else {
                                                setPC(getPC() + 1);
                                                this.mode = Mode.HALTED;
                                                this.systemBus.onStopInstruction(false);
                                                machineCycleIndex = 1;
                                            }
                                        } else if (this.interruptsPending()) {
                                            this.mode = Mode.STOPPED;
                                            this.systemBus.onStopInstruction(true);
                                            machineCycleIndex = 2;
                                        } else {
                                            setPC(getPC() + 1);
                                            this.mode = Mode.STOPPED;
                                            this.systemBus.onStopInstruction(true);
                                            machineCycleIndex = 2;
                                        }
                                    } case 1 -> {
                                        if (interruptsPending()) { // HALT mode
                                            this.mode = Mode.EXECUTING;
                                            machineCycleIndex = TERMINATE_INSTRUCTION;
                                        } else {
                                            machineCycleIndex = 1;
                                        }
                                    }
                                    case 2 -> {
                                        if (this.systemBus.isButtonHeld()) { // STOP mode
                                            this.mode = Mode.EXECUTING;
                                            machineCycleIndex = TERMINATE_INSTRUCTION;
                                        } else {
                                            machineCycleIndex = 2;
                                        }
                                    }
                                }
                            }
                            case 3 -> { // JR d
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        int e = (int) (byte) getZ();
                                        setWZ(getPC() + e);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        setPC(getWZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 4, 5, 6, 7 -> { // JR cc[y-4], d
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        if (getCC(y - 4)) {
                                            machineCycleIndex = 2;
                                        } else {
                                            machineCycleIndex = 1;
                                        }
                                    }
                                    case 1 -> { // cc == false
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                    case 2 -> { // cc == true
                                        int e = (int) (byte) getZ();
                                        setWZ(getPC() + e);
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        setPC(getWZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                        }
                    }
                    case 1 -> {
                        switch (q) {
                            case 0 -> { // LR rp[p], nn
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setW(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        setRP(p, getWZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 1 -> { // ADD HL, rp[p]
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        int left = getL();
                                        int right = getRP(p) & 0xFF;
                                        int result = left + right;
                                        setL(result);
                                        setFN(false);
                                        setFH((left & 0xF) + (right & 0xF) > 0xF);
                                        setFC(result > 0xFF);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        int left = getH();
                                        int right = (getRP(p) & 0xFF00) >>> 8;
                                        int result = left + right + (getFC() ? 1 : 0);
                                        setH(result);
                                        setFN(false);
                                        setFH((left & 0xF) + (right & 0xF) + (getFC() ? 1 : 0) > 0xF);
                                        setFC(result > 0xFF);
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                        }
                    }
                    case 2 -> {
                        switch (q) {
                            case 0 -> {
                                switch (p) {
                                    case 0 -> { // LD (BC), A
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                systemBus.getBus().writeByte(getBC(), getA());
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 1 -> { // LD (DE), A
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                systemBus.getBus().writeByte(getDE(), getA());
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 2 -> { // LD (HL+), A
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                systemBus.getBus().writeByte(getHL(), getA());
                                                setHL(getHL() + 1);
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 3 -> { // LD (HL-), A
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                systemBus.getBus().writeByte(getHL(), getA());
                                                setHL(getHL() - 1);
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                }
                            }
                            case 1 -> {
                                switch (p) {
                                    case 0 -> { // LD A, (BC)
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                setZ(systemBus.getBus().readByte(getBC()));
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                setA(getZ());
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 1 -> { // LD A, (DE)
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                setZ(systemBus.getBus().readByte(getDE()));
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                setA(getZ());
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 2 -> { // LD A, (HL+)
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                setZ(systemBus.getBus().readByte(getHL()));
                                                setHL(getHL() + 1);
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                setA(getZ());
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 3 -> { // LD A, (HL-)
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                setZ(systemBus.getBus().readByte(getHL()));
                                                setHL(getHL() - 1);
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                setA(getZ());
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 3 -> {
                        switch (q) {
                            case 0 -> { // INC rp[p]
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        systemBus.onIDUWrite(getRP(p));
                                        setRP(p, getRP(p) + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 1 -> { // DEC rp[p]
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        systemBus.onIDUWrite(getRP(p));
                                        setRP(p, getRP(p) - 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                        }
                    }
                    case 4 -> {
                        if (y == 6) { // INC (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    int result = getZ() + 1;
                                    this.systemBus.getBus().writeByte(getHL(), result);
                                    setFZ((result & 0xFF) == 0);
                                    setFN(false);
                                    setFH((getZ() & 0xF) + 1 > 0xF);
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // INC r[y]
                            int ry = getR(y);
                            int result = ry + 1;
                            setR(y, result);
                            setFZ((result & 0xFF) == 0);
                            setFN(false);
                            setFH((ry & 0xF) + 1 > 0xF);
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 5 -> {
                        if (y == 6) { // DEC (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    int result = getZ() - 1;
                                    this.systemBus.getBus().writeByte(getHL(), result);
                                    setFZ((result & 0xFF) == 0);
                                    setFN(true);
                                    setFH((getZ() & 0xF) < 1);
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // DEC r[y]
                            int ry = getR(y);
                            int result = ry - 1;
                            setR(y, result);
                            setFZ((result & 0xFF) == 0);
                            setFN(true);
                            setFH((ry & 0xF) < 1);
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 6 -> {
                        if (y == 6) { // LD (HL), n
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getPC()));
                                    setPC(getPC() + 1);
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), getZ());
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // LD r[y], n
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getPC()));
                                    setPC(getPC() + 1);
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setR(y, getZ());
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        }
                    }
                    case 7 -> {
                        switch (y) {
                            case 0 -> { // RLCA
                                boolean shiftedOut = (getA() & 0x80) != 0;
                                setA((getA() << 1) | (shiftedOut ? 1 : 0));
                                setFZ(false);
                                setFN(false);
                                setFH(false);
                                setFC(shiftedOut);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 1 -> { // RRCA
                                boolean shiftedOut = (getA() & 1) != 0;
                                setA((shiftedOut ? 0x80 : 0x00) | (getA() >>> 1));
                                setFZ(false);
                                setFN(false);
                                setFH(false);
                                setFC(shiftedOut);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 2 -> { // RLA
                                boolean shiftedOut = (getA() & 0x80) != 0;
                                setA((getA() << 1) | (getFC() ? 1 : 0));
                                setFZ(false);
                                setFN(false);
                                setFH(false);
                                setFC(shiftedOut);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 3 -> { // RRA
                                boolean shiftedOut = (getA() & 1) != 0;
                                setA((getFC() ? 0x80 : 0x00) | (getA() >>> 1));
                                setFZ(false);
                                setFN(false);
                                setFH(false);
                                setFC(shiftedOut);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 4 -> { // DAA
                                int correction = 0;
                                if (getFH() || (!getFN() && (getA() & 0x0F) > 0x09)) {
                                    correction |= 0x06;
                                }
                                if (getFC() || (!getFN() && (getA() & 0xFF) > 0x99)) {
                                    correction |= 0x60;
                                    setFC(true);
                                }
                                boolean carry = false;
                                int right = correction;
                                if (getFN()) {
                                    carry = true;
                                    right = (~right) & 0xFF;
                                }
                                int result = (getA() + right + (carry ? 1 : 0));
                                setA(result);
                                setFH(false);
                                setFZ((result & 0xFF) == 0);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 5 -> { // CPL
                                setA(~getA());
                                setFN(true);
                                setFH(true);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 6 -> { // SCF
                                setFN(false);
                                setFH(false);
                                setFC(true);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 7 -> { // CCF
                                setFN(false);
                                setFH(false);
                                setFC(!getFC());
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                        }
                    }
                }
            }
            case 1 -> {
                if (z == 6 && y == 6) { // HALT
                    switch (machineCycleIndex) {
                        case 0 -> {
                            if (interruptsPending()) {
                                //if (!getIME()) {
                                    this.haltBug = true;
                                //}
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            } else {
                                this.mode = Mode.HALTED;
                                machineCycleIndex = 1;
                            }
                        }
                        case 1 -> {
                            if (interruptsPending()) {
                                this.mode = Mode.EXECUTING;
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            } else {
                                machineCycleIndex = 1;
                            }
                        }
                    }
                } else if (z == 6) { // LD r, (HL)
                    switch (machineCycleIndex) {
                        case 0 -> {
                            setZ(systemBus.getBus().readByte(getHL()));
                            machineCycleIndex = 1;
                        } case 1 -> {
                            setR(y, getZ());
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                } else if (y == 6) { // LD (HL), r
                    switch (machineCycleIndex) {
                        case 0 -> {
                            systemBus.getBus().writeByte(getHL(), getR(z));
                            machineCycleIndex = 1;
                        }
                        case 1 -> {
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                } else { // LD r[y], r[z]
                    setR(y, getR(z));
                    machineCycleIndex = TERMINATE_INSTRUCTION;
                }
            }
            case 2 -> { // alu[y] r[z]
                switch (y) {
                    case 0 -> {
                        if (z == 6) { // ADD (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setA(add(getA(), getZ()));
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // ADD A, r[z]
                            setA(add(getA(), getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 1 -> {
                        if (z == 6) { // ADC (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setA(adc(getA(), getZ()));
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // ADC A, r[z]
                            setA(adc(getA(), getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 2 -> {
                        if (z == 6) { // SUB (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setA(sub(getA(), getZ()));
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // SUB r[z]
                            setA(sub(getA(), getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 3 -> {
                        if (z == 6) { // SBC (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setA(sbc(getA(), getZ()));
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // SBC A, r[z]
                            setA(sbc(getA(), getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 4 -> {
                        if (z == 6) { // AND (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setA(and(getA(), getZ()));
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // AND r[z]
                            setA(and(getA(), getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 5 -> {
                        if (z == 6) { // XOR (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setA(xor(getA(), getZ()));
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // XOR r[z]
                            setA(xor(getA(), getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 6 -> {
                        if (z == 6) { // OR (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    setA(or(getA(), getZ()));
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // OR r[z]
                            setA(or(getA(), getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 7 -> {
                        if (z == 6) {
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(this.systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    sub(getA(), getZ());
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // CP r[z]
                            sub(getA(), getR(z));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                }
            }
            case 3 -> {
                switch (z) {
                    case 0 -> {
                        switch (y) {
                            case 0, 1, 2, 3 -> { // RET cc[y]
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        if (getCC(y)) {
                                            machineCycleIndex = 1;
                                        } else {
                                            machineCycleIndex = 4;
                                        }
                                    }
                                    case 1 -> {
                                        setZ(systemBus.getBus().readByte(getSP()));
                                        setSP(getSP() + 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        setW(systemBus.getBus().readByte(getSP()));
                                        setSP(getSP() + 1);
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        setPC(getWZ());
                                        machineCycleIndex = 4;
                                    }
                                    case 4 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 4 -> { // LD (0xFF00 + n), A
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        systemBus.getBus().writeByte(0xFF00 | getZ(), getA());
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 5 -> { // ADD SP, d
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        int left = (getSP() & 0xFF);
                                        int Z = getZ();
                                        int result = left + Z;
                                        setZ(result);
                                        setFZ(false);
                                        setFN(false);
                                        setFH((left & 0xF) + (Z & 0xF) > 0xF);
                                        setFC(result > 0xFF);

                                        // Temporarily store the sign extension on the W register
                                        setW((Z & 0x80) != 0 ? 0xFF : 0x00);

                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        int result = ((getSP() & 0xFF00) >>> 8) + getW() + (getFC() ? 1 : 0);
                                        setW(result);
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        setSP(getWZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 6 -> { // LD A, (0xFF00 + n)
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setZ(systemBus.getBus().readByte(0xFF00 | getZ()));
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        setA(getZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 7 -> { // LD HL, SP + d
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        int spLow = (getSP() & 0xFF);
                                        int result = spLow + getZ();
                                        setL(result);
                                        setFZ(false);
                                        setFN(false);
                                        setFH((spLow & 0xF) + (getZ() & 0xF) > 0xF);
                                        setFC(result > 0xFF);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        int adj = (getZ() & 0x80) != 0 ? 0xFF : 0x00;
                                        int result = ((getSP() & 0xFF00) >>> 8) + adj + (getFC() ? 1 : 0);
                                        setH(result);
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                        }
                    }
                    case 1 -> {
                        switch (q) {
                            case 0 -> { // POP rp2[p]
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getSP()));
                                        setSP(getSP() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setW(systemBus.getBus().readByte(getSP()));
                                        setSP(getSP() + 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        setRP2(p, getWZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 1 -> {
                                switch (p) {
                                    case 0 -> { // RET
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                setZ(systemBus.getBus().readByte(getSP()));
                                                setSP(getSP() + 1);
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                setW(systemBus.getBus().readByte(getSP()));
                                                setSP(getSP() + 1);
                                                machineCycleIndex = 2;
                                            }
                                            case 2 -> {
                                                setPC(getWZ());
                                                machineCycleIndex = 3;
                                            }
                                            case 3 -> {
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 1 -> { // RETI
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                setZ(systemBus.getBus().readByte(getSP()));
                                                setSP(getSP() + 1);
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                setW(systemBus.getBus().readByte(getSP()));
                                                setSP(getSP() + 1);
                                                machineCycleIndex = 2;
                                            }
                                            case 2 -> {
                                                setPC(getWZ());
                                                setIME(true);
                                                machineCycleIndex = 3;
                                            }
                                            case 3 -> {
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                    case 2 -> { // JP HL
                                        setPC(getHL());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                    case 3 -> { // LD SP, HL
                                        switch (machineCycleIndex) {
                                            case 0 -> {
                                                setSP(getHL());
                                                machineCycleIndex = 1;
                                            }
                                            case 1 -> {
                                                machineCycleIndex = TERMINATE_INSTRUCTION;
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 2 -> {
                        switch (y) {
                            case 0, 1, 2, 3 -> { // JP cc[y], nn
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setW(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        if (getCC(y)) {
                                            machineCycleIndex = 2;
                                        } else {
                                            machineCycleIndex = 3;
                                        }
                                    }
                                    case 2 -> {
                                        setPC(getWZ());
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 4 -> { // LD (0xFF00 + C), A
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        systemBus.getBus().writeByte(0xFF00 | getC(), getA());
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 5 -> { // LD (nn), A
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setW(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        systemBus.getBus().writeByte(getWZ(), getA());
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 6 -> { // LD A, (0xFF00 + C)
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(0xFF00 | getC()));
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(getZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 7 -> { // LD A, (nn)
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setW(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        setZ(systemBus.getBus().readByte(getWZ()));
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        setA(getZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                        }
                    }
                    case 3 -> {
                        switch (y) {
                            case 0 -> { // JP nn
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 ->  {
                                        setW(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        setPC(getWZ());
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 6 -> { // DI
                                setEI(false);
                                setIME(false);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                            case 7 -> { // EI
                                setEI(true);
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                        }
                    }
                    case 4 -> {
                        switch (y) {
                            case 0, 1, 2, 3 -> { // CALL cc[y], nn
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setW(systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        if (getCC(y)) {
                                            machineCycleIndex = 2;
                                        } else {
                                            machineCycleIndex = 5;
                                        }
                                    }
                                    case 2 -> {
                                        setSP(getSP() - 1);
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        systemBus.getBus().writeByte(getSP(), (getPC() & 0xFF00) >>> 8);
                                        setSP(getSP() - 1);
                                        machineCycleIndex = 4;
                                    }
                                    case 4 -> {
                                        systemBus.getBus().writeByte(getSP(), (getPC() & 0xFF));
                                        setPC(getWZ());
                                        machineCycleIndex = 5;
                                    }
                                    case 5 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                        }
                    }
                    case 5 -> {
                        switch (q) {
                            case 0 -> { // PUSH rp2[p]
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        systemBus.onIDUWrite(getSP());
                                        setSP(getSP() - 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        systemBus.getBus().writeByte(getSP(), (getRP2(p) & 0xFF00) >>> 8);
                                        setSP(getSP() - 1);
                                        machineCycleIndex = 2;
                                    }
                                    case 2 -> {
                                        systemBus.getBus().writeByte(getSP(), getRP2(p) & 0xFF);
                                        machineCycleIndex = 3;
                                    }
                                    case 3 -> {
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 1 -> {
                                if (p == 0) { // CALL nn
                                    switch (machineCycleIndex) {
                                        case 0 -> {
                                            setZ(systemBus.getBus().readByte(getPC()));
                                            setPC(getPC() + 1);
                                            machineCycleIndex = 1;
                                        }
                                        case 1 -> {
                                            setW(systemBus.getBus().readByte(getPC()));
                                            setPC(getPC() + 1);
                                            machineCycleIndex = 2;
                                        }
                                        case 2 -> {
                                            setSP(getSP() - 1);
                                            machineCycleIndex = 3;
                                        }
                                        case 3 -> {
                                            systemBus.getBus().writeByte(getSP(), (getPC() & 0xFF00) >>> 8);
                                            setSP(getSP() - 1);
                                            machineCycleIndex = 4;
                                        }
                                        case 4 -> {
                                            systemBus.getBus().writeByte(getSP(), (getPC() & 0xFF));
                                            setPC(getWZ());
                                            machineCycleIndex = 5;
                                        }
                                        case 5 -> {
                                            machineCycleIndex = TERMINATE_INSTRUCTION;
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 6 -> { // alu[y] n
                        switch (y) {
                            case 0 -> { // ADD A, n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(add(getA(), getZ()));
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 1 -> { // ADC A, n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(adc(getA(), getZ()));
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 2 -> { // SUB A, n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(sub(getA(), getZ()));
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 3 -> { // SBC A, n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(sbc(getA(), getZ()));
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 4 -> { // AND n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(and(getA(), getZ()));
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 5 -> { // XOR n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(xor(getA(), getZ()));
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 6 -> { // OR n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        setA(or(getA(), getZ()));
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                            case 7 -> { // // CP n
                                switch (machineCycleIndex) {
                                    case 0 -> {
                                        setZ(this.systemBus.getBus().readByte(getPC()));
                                        setPC(getPC() + 1);
                                        machineCycleIndex = 1;
                                    }
                                    case 1 -> {
                                        sub(getA(), getZ());
                                        machineCycleIndex = TERMINATE_INSTRUCTION;
                                    }
                                }
                            }
                        }
                    }
                    case 7 -> { // RST y*8
                        switch (machineCycleIndex) {
                            case 0 -> {
                                setSP(getSP() - 1);
                                machineCycleIndex = 1;
                            }
                            case 1 -> {
                                systemBus.getBus().writeByte(getSP(), (getPC() & 0xFF00) >>> 8);
                                setSP(getSP() - 1);
                                machineCycleIndex = 2;
                            }
                            case 2 -> {
                                systemBus.getBus().writeByte(getSP(), getPC() & 0xFF);
                                setPC(y * 8);
                                machineCycleIndex = 3;
                            }
                            case 3 -> {
                                machineCycleIndex = TERMINATE_INSTRUCTION;
                            }
                        }
                    }
                }
            }
        }

    }

    private void executePrefixed() {
        switch (x) {
            case 0 -> {
                switch (y) { // rot[y] r[z]
                    case 0 -> {
                        if (z == 6) { // RLC (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), rlc(getZ()));
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // RLC r[z]
                            setR(z, rlc(getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 1 -> {
                        if (z == 6) { // RRC (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), rrc(getZ()));
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // RRC r[z]
                            setR(z, rrc(getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 2 -> {
                        if (z == 6) { // RL (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), rl(getZ()));
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // RL r[z]
                            setR(z, rl(getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 3 -> {
                        if (z == 6) { // RR (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), rr(getZ()));
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // RR r[z]
                            setR(z, rr(getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 4 -> {
                        if (z == 6) { // SLA (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), sla(getZ()));
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // SLA r[z]
                            setR(z, sla(getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 5 -> {
                        if (z == 6) { // SRA (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    int operand = getZ();
                                    boolean shiftedOut = (operand & 1) != 0;
                                    boolean bit = (operand & 0x80) != 0;
                                    int result = (bit ? 0x80 : 0x00) | (operand >>> 1);
                                    systemBus.getBus().writeByte(getHL(), result);
                                    setFZ((result & 0xFF) == 0);
                                    setFN(false);
                                    setFH(false);
                                    setFC(shiftedOut);
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // SRA r[z]
                            int operand = getR(z);
                            boolean shiftedOut = (operand & 1) != 0;
                            boolean bit = (operand & 0x80) != 0;
                            int result = (bit ? 0x80 : 0x00) | (operand >>> 1);
                            setR(z, result);
                            setFZ((result & 0xFF) == 0);
                            setFN(false);
                            setFH(false);
                            setFC(shiftedOut);
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 6 -> {
                        if (z == 6) { // SWAP (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), swap(getZ()));
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // SWAP r[z]
                            setR(z, swap(getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                    case 7 -> {
                        if (z == 6) { // SRL (HL)
                            switch (machineCycleIndex) {
                                case 0 -> {
                                    setZ(systemBus.getBus().readByte(getHL()));
                                    machineCycleIndex = 1;
                                }
                                case 1 -> {
                                    systemBus.getBus().writeByte(getHL(), srl(getZ()));
                                    machineCycleIndex = 2;
                                }
                                case 2 -> {
                                    machineCycleIndex = TERMINATE_INSTRUCTION;
                                }
                            }
                        } else { // SRL r[z]
                            setR(z, srl(getR(z)));
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                }
            }
            case 1 -> {
                if (z == 6) { // BIT y, (HL)
                    switch (machineCycleIndex) {
                        case 0 -> {
                            setZ(systemBus.getBus().readByte(getHL()));
                            machineCycleIndex = 1;
                        }
                        case 1 -> {
                            bit(y, getZ());
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                } else { // BIT y, r[z]
                    bit(y, getR(z));
                    machineCycleIndex = TERMINATE_INSTRUCTION;
                }
            }
            case 2 -> {
                if (z == 6) { // RES y, (HL)
                    switch (machineCycleIndex) {
                        case 0 -> {
                            setZ(systemBus.getBus().readByte(getHL()));
                            machineCycleIndex = 1;
                        }
                        case 1 -> {
                            systemBus.getBus().writeByte(getHL(), getZ() & (~(1 << y)));
                            machineCycleIndex = 2;
                        }
                        case 2 -> {
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                } else { // RES y, r[z]
                    setR(z, getR(z) & (~(1 << y)));
                    machineCycleIndex = TERMINATE_INSTRUCTION;
                }
            }
            case 3 -> {
                if (z == 6) { // SET y, (HL)
                    switch (machineCycleIndex) {
                        case 0 -> {
                            setZ(systemBus.getBus().readByte(getHL()));
                            machineCycleIndex = 1;
                        }
                        case 1 -> {
                            systemBus.getBus().writeByte(getHL(), getZ() | (1 << y));
                            machineCycleIndex = 2;
                        }
                        case 2 -> {
                            machineCycleIndex = TERMINATE_INSTRUCTION;
                        }
                    }
                } else { // SET y, r[z]
                    setR(z, getR(z) | (1 << y));
                    machineCycleIndex = TERMINATE_INSTRUCTION;
                }
            }
        }
    }

    private boolean getCC(int index) {
        return switch (index) {
            case 0 -> !getFZ();
            case 1 -> getFZ();
            case 2 -> !getFC();
            case 3 -> getFC();
            default -> throw new EmulatorException("Illegal condition index " + index + " for SM83 core!");
        };
    }

    private void setR(int index, int value) {
        switch (index) {
            case 0 -> setB(value);
            case 1 -> setC(value);
            case 2 -> setD(value);
            case 3 -> setE(value);
            case 4 -> setH(value);
            case 5 -> setL(value);
            case 6 -> throw new EmulatorException("Index 6 for \"r\" must be handled separately!");
            case 7 -> setA(value);
            default -> throw new EmulatorException("Illegal index " + index + " for \"r\" table!");
        }
    }

    private int getR(int index) {
        return switch (index) {
            case 0 -> getB();
            case 1 -> getC();
            case 2 -> getD();
            case 3 -> getE();
            case 4 -> getH();
            case 5 -> getL();
            case 6 -> throw new EmulatorException("Index 6 for \"r\" must be handled separately!");
            case 7 -> getA();
            default -> throw new EmulatorException("Illegal index " + index + " for \"r\" table!");
        };
    }

    private void setRP(int index, int value) {
        switch (index) {
            case 0 -> setBC(value);
            case 1 -> setDE(value);
            case 2 -> setHL(value);
            case 3 -> setSP(value);
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp\" table!");
        }
    }

    private int getRP(int index) {
        return switch (index) {
            case 0 -> getBC();
            case 1 -> getDE();
            case 2 -> getHL();
            case 3 -> getSP();
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp\" table!");
        };
    }

    private void setRP2(int index, int value) {
        switch (index) {
            case 0 -> setBC(value);
            case 1 -> setDE(value);
            case 2 -> setHL(value);
            case 3 -> setAF(value);
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp2\" table!");
        }
    }

    private int getRP2(int index) {
        return switch (index) {
            case 0 -> getBC();
            case 1 -> getDE();
            case 2 -> getHL();
            case 3 -> getAF();
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp2\" table!");
        };
    }

    private int add(int left, int right) {
        int result = left + right;
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH((left & 0xF) + (right & 0xF) > 0xF);
        setFC(result > 0xFF);
        return result;
    }

    private int adc(int left, int right) {
        int result = left + right + (getFC() ? 1 : 0);
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH((left & 0xF) + (right & 0xF) + (getFC() ? 1 : 0) > 0xF);
        setFC(result > 0xFF);
        return result;
    }

    private int sub(int left, int right) {
        int result = left - right;
        setFZ((result & 0xFF) == 0);
        setFN(true);
        setFH((left & 0xF) < (right & 0xF));
        setFC(left < right);
        return result;
    }


    private int sbc(int left, int right) {
        int result = left - right - (getFC() ? 1 : 0);
        setFZ((result & 0xFF) == 0);
        setFN(true);
        setFH((left & 0xF) < (((right & 0xF) + ((getFC() ? 1 : 0) & 0xF)) & 0xFF));
        setFC(left < ((right + (getFC() ? 1 : 0))));
        return result;
    }

    private int and(int left, int right) {
        int result = left & right;
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(true);
        setFC(false);
        return result;
    }

    private int or(int left, int right) {
        int result = left | right;
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(false);
        return result;
    }

    private int xor(int left, int right) {
        int result = left ^ right;
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(false);
        return result;
    }

    private int rlc(int operand) {
        boolean shiftedOut = (operand & 0x80) != 0;
        int result = (operand << 1) | (shiftedOut ? 1 : 0);
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(shiftedOut);
        return result;
    }

    private int rrc(int operand) {
        boolean shiftedOut = (operand & 1) != 0;
        int result = (shiftedOut ? 0x80 : 0x00) | (operand >>> 1);
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(shiftedOut);
        return result;
    }

    private int rl(int operand) {
        boolean shiftedOut = (operand & 0x80) != 0;
        int result = (operand << 1) | (getFC() ? 1 : 0);
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(shiftedOut);
        return result;
    }

    private int rr(int operand) {
        boolean shiftedOut = (operand & 1) != 0;
        int result = (getFC() ? 0x80 : 0x00) | (operand >>> 1);
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(shiftedOut);
        return result;
    }

    private int sla(int operand) {
        boolean shiftedOut = (operand & 0x80) != 0;
        int result = operand << 1;
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(shiftedOut);
        return result;
    }

    private int swap(int operand) {
        int lsb = operand & 0xF;
        int msb = (operand & 0xF0) >>> 4;
        int result = (lsb << 4) | msb;
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(false);
        return result;
    }

    private int srl(int operand) {
        boolean shiftedOut = (operand & 1) != 0;
        int result = operand >>> 1;
        setFZ((result & 0xFF) == 0);
        setFN(false);
        setFH(false);
        setFC(shiftedOut);
        return result;
    }

    private void bit(int index, int operand) {
        setFZ((operand & (1 << index)) == 0);
        setFN(false);
        setFH(true);
    }

    private static int getX(int opcode) {
        return (opcode & 0b11000000) >>> 6;
    }

    private static int getY(int opcode) {
        return (opcode & 0b00111000) >>> 3;
    }

    private static int getZ(int opcode) {
        return opcode & 0b00000111;
    }

    private static int getP(int opcode) {
        return (opcode & 0b00110000) >>> 4;
    }

    private static int getQ(int opcode) {
        return (opcode & 0b00001000) >>> 3;
    }

    protected enum MachineCycleHalf {
        EXECUTE,
        NEXT_STATE;

        private MachineCycleHalf getOpposite() {
            return switch (this) {
                case EXECUTE -> NEXT_STATE;
                case NEXT_STATE -> EXECUTE;
            };
        }

    }

    public interface SystemBus extends io.github.arkosammy12.jemu.core.common.SystemBus {

        int getIE();

        int getIF();

        void setIF(int value);

        boolean isButtonHeld();

        void onStopInstruction(boolean resetDiv);

        void onIDURead(int originalValue);

        void onIDUWrite(int originalValue);

    }

    public enum Mode {
        EXECUTING,
        STOPPED,
        HALTED
    }


}
