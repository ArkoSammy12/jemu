package io.github.arkosammy12.jemu.core.hardware;

import io.github.arkosammy12.jemu.core.common.Processor;

public class Intel8080 implements Processor {

    private static final int C_MASK = 1; // Carry flag
    private static final int V_MASK = 1 << 1; // Undocumented signed overflow flag. Always 1
    private static final int P_MASK = 1 << 2; // Parity flag
    private static final int U_MASK = 1 << 3; // No flag. Always 0
    private static final int AC_MASK = 1 << 4; // Auxiliary carry flag
    private static final int K_MASK = 1 << 5; // Undocumented signed underflow indicator. Always 0
    private static final int Z_MASK = 1 << 6; // Zero flag
    private static final int S_MASK = 1 << 7; // Sign flag

    private final SystemBus systemBus;

    private int programCounter; // PC, 16 bits
    private int stackPointer; // SP, 16 bits
    private int instructionRegister; // IR, 8 bits
    private int x;
    private int y;
    private int z;
    private int p;
    private int q;

    private int BC; // 16 bits
    private int DE;
    private int HL;
    private int WZ;

    private int accumulator; // A, 8 bits
    private int temporaryAccumulator; // ACT, 8 bits
    private int temporaryRegister; // TMP, 8 bits

    private int flagRegister; // 8 bits (5 used)

    private boolean interruptFlipFlop; // Internal INT F/F
    private boolean interruptEnableFlipFlop; // Internal INTE F/F
    private boolean holdFlipFlop; // Internal HOLD F/F

    private TState tState = TState.T1;
    private MCycle mCycle = MCycle.M0;

    public Intel8080(SystemBus systemBus) {
        this.systemBus = systemBus;
    }

    public boolean getWR() {
        return false;
    }

    public boolean getDBIN() {
        return false;
    }

    private void setINTE(boolean value) {
        this.interruptEnableFlipFlop = value;
    }

    public boolean getINTE() {
        return this.interruptEnableFlipFlop;
    }

    public boolean getHLDE() {
        return false;
    }

    public boolean getWAIT() {
        return false;
    }

    public boolean getSYNC() {
        return false;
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

    protected void setWZ(int value) {
        this.WZ = value & 0xFFFF;
    }

    public int getWZ() {
        return this.WZ;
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

    protected void setA(int value) {
        this.accumulator = value & 0xFF;
    }

    public int getA() {
        return this.accumulator;
    }

    protected void setACT(int value) {
        this.temporaryAccumulator = value & 0xFF;
    }

    public int getACT() {
        return this.temporaryAccumulator;
    }

    protected void setTMP(int value) {
        this.temporaryRegister = value & 0xFF;
    }

    public int getTMP() {
        return this.temporaryRegister;
    }

    protected void setF(int value) {
        this.flagRegister = value & ~(V_MASK | U_MASK | K_MASK) & 0xFF;
    }

    public int getF() {
        return this.flagRegister | V_MASK;
    }

    protected void setFC(boolean value) {
        setF(value ? getF() | C_MASK : getF() & ~C_MASK);
    }

    public boolean getFC() {
        return (getF() & C_MASK) != 0;
    }

    protected void setFP(boolean value) {
        setF(value ? getF() | P_MASK : getF() & ~P_MASK);
    }

    public boolean getFP() {
        return (getF() & P_MASK) != 0;
    }

    protected void setFAC(boolean value) {
        setF(value ? getF() | AC_MASK : getF() & ~AC_MASK);
    }

    public boolean getFAC() {
        return (getF() & AC_MASK) != 0;
    }

    protected void setFZ(boolean value) {
        setF(value ? getF() | Z_MASK : getF() & ~Z_MASK);
    }

    public boolean getFZ() {
        return (getF() & Z_MASK) != 0;
    }

    protected void setFS(boolean value) {
        setF(value ? getF() | S_MASK : getF() & ~S_MASK);
    }

    public boolean getFS() {
        return (getF() & S_MASK) != 0;
    }

    private void setINTFF(boolean value) {
        this.interruptFlipFlop = value;
    }

    private boolean getINTFF() {
        return this.interruptFlipFlop;
    }

    private void setHOLDFF(boolean value) {
        this.holdFlipFlop = value;
    }

    private boolean getHOLDFF() {
        return this.holdFlipFlop;
    }

    @Override
    public int cycle() {
        return 0;
    }

    private void execute() {
        switch (x) {
            case 0 -> {
                switch (z) {
                    case 0 -> {
                        switch (y) {
                            case 0 -> { // NOP

                            }
                            case 1, 2, 3, 4, 5, 6, 7 -> { // NOP (illegal)

                            }
                        }
                    }
                    case 1 -> {
                        switch (q) {
                            case 0 -> { // LXI rp, data

                            }
                            case 1 -> { // DAD rp

                            }
                        }
                    }
                    case 2 -> {
                        switch (y) {
                            case 0, 1, 2, 3 -> {
                                switch (q) {
                                    case 0 -> { // STAX rp

                                    }
                                    case 1 -> { // LDAX rp

                                    }
                                }
                            }
                            case 4 -> { // SHLD addr

                            }
                            case 5 -> { // LHLD addr

                            }
                            case 6 -> { // STA addr

                            }
                            case 7 -> { // LDA addr

                            }
                        }
                    }
                    case 3 -> {
                        switch (q) {
                            case 0 -> { // INX rp

                            }
                            case 1 -> { // DCX rp

                            }
                        }
                    }
                    case 4 -> { // INR ddd

                    }
                    case 5 -> { // DCR ddd

                    }
                    case 6 -> { // MVI ddd, data

                    }
                    case 7 -> {
                        switch (y) {
                            case 0 -> { // RLC

                            }
                            case 1 -> { // RRC

                            }
                            case 2 -> { // RAL

                            }
                            case 3 -> { // RAR

                            }
                            case 4 -> { // DAA

                            }
                            case 5 -> { // CMA

                            }
                            case 6 -> { // STC

                            }
                            case 7 -> { // CMC

                            }
                        }
                    }
                }
            }
            case 1 -> {
                if (y == 6 && z == 6) { // HLT

                } else { // MOV ddd, sss

                }
            }
            case 2 -> {
                switch (y) {
                    case 0 -> { // ADD sss

                    }
                    case 1 -> { // ADC sss

                    }
                    case 2 -> { // SUB sss

                    }
                    case 3 -> { // SBB sss

                    }
                    case 4 -> { // ANA sss

                    }
                    case 5 -> { // XRA sss

                    }
                    case 6 -> { // ORA sss

                    }
                    case 7 -> { // CMP sss

                    }
                }
            }
            case 3 -> {
                switch (z) {
                    case 0 -> { // R cc (RET conditional)

                    }
                    case 1 -> {
                        switch (q) {
                            case 0 -> { // POP rp

                            }
                            case 1 -> {
                                switch (p) {
                                    case 0 -> { // RET

                                    }
                                    case 1 -> { // RET (illegal)

                                    }
                                    case 2 -> { // PCHL

                                    }
                                    case 3 -> { // SPHL

                                    }
                                }
                            }
                        }
                    }
                    case 2 -> { // J cc addr (JMP conditional)

                    }
                    case 3 -> {
                        switch (y) {
                            case 0 -> { // JMP addr

                            }
                            case 1 -> { // JMP addr (illegal)

                            }
                            case 2 -> { // OUT port

                            }
                            case 3 -> { // IN port

                            }
                            case 4 -> { // XTHL TODO: POSSIBLY ILLEGAL?

                            }
                            case 5 -> { // XCHG

                            }
                            case 6 -> { // DI

                            }
                            case 7 -> { // EI

                            }
                        }
                    }
                    case 4 -> { // C cc addr (CALL conditional)

                    }
                    case 5 -> {
                        switch (q) {
                            case 0 -> { // PUSH rp

                            }
                            case 1 -> {
                                switch (p) {
                                    case 0 -> { // CALL addr

                                    }
                                    case 1, 2, 3 -> { // CALL addr (illegal)

                                    }
                                }
                            }
                        }
                    }
                    case 6 -> {
                        switch (y) {
                            case 0 -> { // ADI data

                            }
                            case 1 -> { // ACI data

                            }
                            case 2 -> { // SUI data

                            }
                            case 3 -> { // SBI data

                            }
                            case 4 -> { // ANI data

                            }
                            case 5 -> { // XRI data

                            }
                            case 6 -> { // ORI data

                            }
                            case 7 -> { // CPI data

                            }
                        }
                    }
                    case 7 -> { // RST n

                    }
                }
            }
        }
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

    private enum TState {
        T1,
        T2,
        TW,
        T3,
        T4,
        T5
    }

    private enum MCycle {
        M0,
        M1,
        M2,
        M3,
        M4,
        M5,

    }

    public interface SystemBus extends io.github.arkosammy12.jemu.core.common.SystemBus {

        boolean getINT();

        boolean getHOLD();

        boolean getREADY();

        boolean getRESET();

    }

}