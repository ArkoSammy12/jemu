package io.github.arkosammy12.jemu.core.hardware;

import io.github.arkosammy12.jemu.core.common.Processor;
import io.github.arkosammy12.jemu.core.exceptions.EmulatorException;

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
    private int alu;

    private int flagRegister; // 8 bits (5 used)

    private boolean interruptFlipFlop; // Internal INT F/F
    private boolean interruptEnableFlipFlop; // Internal INTE F/F
    private boolean holdFlipFlop; // Internal HOLD F/F

    private TState tState = TState.T1;
    private MCycle mCycle = MCycle.M1;
    private int addressLatch = 0x0000;
    private MStatus mStatus = MStatus.INSTRUCTION_FETCH;
    private boolean suppressPCIncrement = false;

    public Intel8080(SystemBus systemBus) {
        this.systemBus = systemBus;
    }

    private void setAddressLatch(int value) {
        this.addressLatch = value & 0xFFFF;
    }

    public int getAddressLatch() {
        return this.addressLatch;
    }

    private void setMStatus(MStatus mStatus) {
        this.mStatus = mStatus;
    }

    public MStatus getMStatus() {
        return this.mStatus;
    }

    public boolean getWR() {
        return false;
    }

    public boolean getDBIN() {
        return false;
    }

    protected void setINTE(boolean value) {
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

    protected void setALU(int value) {
        this.alu = value & 0xFF;
    }

    public int getALU() {
        return this.alu;
    }

    protected void setFlags(int value) {
        this.flagRegister = value & ~(V_MASK | U_MASK | K_MASK) & 0xFF;
    }

    public int getFlags() {
        return this.flagRegister | V_MASK;
    }

    protected void setFC(boolean value) {
        setFlags(value ? getFlags() | C_MASK : getFlags() & ~C_MASK);
    }

    public boolean getFC() {
        return (getFlags() & C_MASK) != 0;
    }

    protected void setFP(boolean value) {
        setFlags(value ? getFlags() | P_MASK : getFlags() & ~P_MASK);
    }

    public boolean getFP() {
        return (getFlags() & P_MASK) != 0;
    }

    protected void setFAC(boolean value) {
        setFlags(value ? getFlags() | AC_MASK : getFlags() & ~AC_MASK);
    }

    public boolean getFAC() {
        return (getFlags() & AC_MASK) != 0;
    }

    protected void setFZ(boolean value) {
        setFlags(value ? getFlags() | Z_MASK : getFlags() & ~Z_MASK);
    }

    public boolean getFZ() {
        return (getFlags() & Z_MASK) != 0;
    }

    protected void setFS(boolean value) {
        setFlags(value ? getFlags() | S_MASK : getFlags() & ~S_MASK);
    }

    public boolean getFS() {
        return (getFlags() & S_MASK) != 0;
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

        this.execute();

        return 0;
    }

    private void setCycle(MCycle mCycle, TState tState) {
        this.mCycle = mCycle;
        this.tState = tState;
    }

    private void setCycle(TState tState) {
        setCycle(this.mCycle, tState);
    }

    private void setCycle(MCycle mCycle) {
        setCycle(mCycle, TState.T1);
    }

    private void finishInstruction() {
        setCycle(MCycle.M1);
    }

    private void executeFetch() {
        switch (this.tState) {
            case T1 -> {
                setAddressLatch(getPC());
                setMStatus(MStatus.INSTRUCTION_FETCH);
                setCycle(TState.T2);
            }
            case T2 -> {
                if (!this.suppressPCIncrement) {
                    setPC(getPC() + 1);
                }
                setCycle(TState.T3);
            }
            case T3 -> {
                int opcode = readFromAddressLatch();
                setIR(opcode);
                setTMP(opcode);
                setCycle(TState.T4);
            }
        }
    }

    private void execute() {
        switch (x) {
            case 0 -> {
                switch (z) {
                    case 0 -> {
                        switch (y) {
                            case 0 -> { // NOP
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> finishInstruction();
                                    }
                                }
                            }
                            case 1, 2, 3, 4, 5, 6, 7 -> { // NOP (illegal)

                            }
                        }
                    }
                    case 1 -> {
                        switch (q) {
                            case 0 -> { // LXI rp, data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetch();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setRPL(p, readFromAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setRPH(p, readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 1 -> { // DAD rp
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetch();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setACT(getRPL(p));
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setTMP(getL());
                                                setALU(getACT() + getTMP());
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setL(getALU());
                                                setFC(getACT() + getTMP() > 0xFF);
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setACT(getRPH(p));
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setTMP(getH());
                                                setALU(getACT() + getTMP() + (getFC() ? 1 : 0));
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setH(getALU());
                                                setFC(getACT() + getTMP() + (getFC() ? 1 : 0) > 0xFF);
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 2 -> {
                        switch (y) {
                            case 0, 1, 2, 3 -> {
                                switch (q) {
                                    case 0 -> { // STAX rp
                                        switch (mCycle) {
                                            case M1 -> {
                                                switch (tState) {
                                                    case T1, T2, T3 -> executeFetch();
                                                    case T4 -> {
                                                        setCycle(MCycle.M2);
                                                    }
                                                }
                                            }
                                            case M2 -> {
                                                switch (tState) {
                                                    case T1 -> {
                                                        setAddressLatch(getRP(p));
                                                        setMStatus(MStatus.MEMORY_WRITE);
                                                        setCycle(TState.T2);
                                                    }
                                                    case T2 -> {
                                                        setCycle(TState.T3);
                                                    }
                                                    case T3 -> {
                                                        writeToAddressLatch(getA());
                                                        finishInstruction();
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    case 1 -> { // LDAX rp
                                        switch (mCycle) {
                                            case M1 -> {
                                                switch (tState) {
                                                   case T1, T2, T3 -> executeFetch();
                                                   case T4 -> {
                                                       setCycle(MCycle.M2);
                                                   }
                                                }
                                            }
                                            case M2 -> {
                                                switch (tState) {
                                                    case T1 -> {
                                                        setAddressLatch(getRP(p));
                                                        setMStatus(MStatus.MEMORY_READ);
                                                        setCycle(TState.T2);
                                                    }
                                                    case T2 -> {
                                                        setCycle(TState.T3);
                                                    }
                                                    case T3 -> {
                                                        setA(readFromAddressLatch());
                                                        finishInstruction();
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            case 4 -> { // SHLD addr
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetch();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setZ(readFromAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setW(readFromAddressLatch());
                                                setCycle(MCycle.M4);
                                            }
                                        }
                                    }
                                    case M4 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getWZ());
                                                setMStatus(MStatus.MEMORY_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setWZ(getWZ() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                writeToAddressLatch(getL());
                                                setCycle(MCycle.M5);
                                            }
                                        }
                                    }
                                    case M5 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getWZ());
                                                setMStatus(MStatus.MEMORY_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                writeToAddressLatch(getH());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 5 -> { // LHLD addr
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetch();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setZ(readFromAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setW(readFromAddressLatch());
                                                setCycle(MCycle.M4);
                                            }
                                        }
                                    }
                                    case M4 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getWZ());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setWZ(getWZ() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setL(readFromAddressLatch());
                                                setCycle(MCycle.M5);
                                            }
                                        }
                                    }
                                    case M5 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getWZ());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setH(readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 6 -> { // STA addr
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetch();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setZ(readFromAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setW(readFromAddressLatch());
                                                setCycle(MCycle.M4);
                                            }
                                        }
                                    }
                                    case M4 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getWZ());
                                                setMStatus(MStatus.MEMORY_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                writeToAddressLatch(getA());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 7 -> { // LDA addr
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetch();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setZ(readFromAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setW(readFromAddressLatch());
                                                setCycle(MCycle.M4);
                                            }
                                        }
                                    }
                                    case M4 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getWZ());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setA(readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 3 -> {
                        switch (q) {
                            case 0 -> { // INX rp
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> {
                                            setCycle(TState.T5);
                                        }
                                        case T5 -> {
                                            setRP(p, getRP(p) + 1);
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 1 -> { // DCX rp
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> {
                                            setCycle(TState.T5);
                                        }
                                        case T5 -> {
                                            setRP(p, getRP(p) - 1);
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 4 -> {
                        if (y == 6) { // INR M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> {
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            setALU(getTMP() + 1);
                                        }
                                    }
                                }
                                case M3 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_WRITE);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            writeToAddressLatch(getALU());
                                            setFZSP(getALU());
                                            setFAC((getTMP() & 0xF) + 1 > 0xF);
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // INR ddd
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T2, T3 -> executeFetch();
                                    case T4 -> {
                                        setTMP(getR(y));
                                        setALU(getTMP() + 1);
                                        setCycle(TState.T5);
                                    }
                                    case T5 -> {
                                        setR(y, getALU());
                                        setFZSP(getALU());
                                        setFAC((getTMP() & 0xF) + 1 > 0xF);
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 5 -> {
                        if (y == 6) { // DCR M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> {
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            setALU(getTMP() - 1);
                                        }
                                    }
                                }
                                case M3 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_WRITE);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            writeToAddressLatch(getALU());
                                            setFZSP(getALU());
                                            setFAC(!((getALU() & 0xF) == 0xF));
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // DCR ddd
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T2, T3 -> executeFetch();
                                    case T4 -> {
                                        setTMP(getR(y));
                                        setALU(getTMP() - 1);
                                        setCycle(TState.T5);
                                    }
                                    case T5 -> {
                                        setR(y, getALU());
                                        setFZSP(getALU());
                                        setFAC(!((getALU() & 0xF) == 0xF));
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 6 -> {
                        if (y == 6) { // MVI M, data
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> {
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getPC());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setPC(getPC() + 1);
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            setCycle(MCycle.M3);
                                        }
                                    }
                                }
                                case M3 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_WRITE);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            writeToAddressLatch(getTMP());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // MVI ddd, data
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                       case T1, T2, T3 -> executeFetch();
                                       case T4 -> {
                                           setCycle(MCycle.M2);
                                       }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getPC());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setPC(getPC() + 1);
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setR(y, readFromAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        }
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
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> {
                                            int correction = 0;
                                            if (getFAC() || (getA() & 0x0F) > 0x09) {
                                                correction |= 0x06;
                                            }
                                            if (getFC() || (getA() & 0xFF) > 0x99) {
                                                correction |= 0x60;
                                                setFC(true);
                                            }
                                            int result = getA() + correction;
                                            setFAC((getA() & 0xF) + (correction & 0xF) > 0xF);
                                            setA(result);
                                            setFZSP(result);
                                            finishInstruction();
                                        }
                                    }
                                }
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

                } else if (z == 6) { // MOV ddd, M
                    switch (mCycle) {
                        case M1 -> {
                            switch (tState) {
                                case T1, T2, T3 -> executeFetch();
                                case T4 -> {
                                    setCycle(MCycle.M2);
                                }
                            }
                        }
                        case M2 -> {
                            switch (tState) {
                                case T1 -> {
                                    setAddressLatch(getHL());
                                    setMStatus(MStatus.MEMORY_READ);
                                    setCycle(TState.T2);
                                }
                                case T2 -> {
                                    setCycle(TState.T3);
                                }
                                case T3 -> {
                                    setR(y, readFromAddressLatch());
                                    finishInstruction();
                                }
                            }
                        }
                    }
                } else if (y == 6) { // MOV M, sss
                    switch (mCycle) {
                        case M1 -> {
                            switch (tState) {
                                case T1, T2, T3 -> executeFetch();
                                case T4 -> {
                                    setTMP(getR(z));
                                    setCycle(MCycle.M2);
                                }
                            }
                        }
                        case M2 -> {
                            switch (tState) {
                                case T1 -> {
                                    setAddressLatch(getHL());
                                    setMStatus(MStatus.MEMORY_WRITE);
                                    setCycle(TState.T2);
                                }
                                case T2 -> {
                                    setCycle(TState.T3);
                                }
                                case T3 -> {
                                    writeToAddressLatch(getTMP());
                                    finishInstruction();
                                }
                            }
                        }
                    }
                } else { // MOV ddd, sss
                    if (mCycle == MCycle.M1) {
                        switch (tState) {
                            case T1, T2, T3 -> executeFetch();
                            case T4 -> {
                                setTMP(getR(z));
                                setCycle(TState.T5);
                            }
                            case T5 -> {
                                setR(y, getTMP());
                                finishInstruction();
                            }
                        }
                    }
                }
            }
            case 2 -> {
                switch (y) {
                    case 0 -> {
                        if (z == 6) { // ADD M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetch();
                                        case T2 -> {
                                            add();
                                            executeFetch();
                                        }
                                        case T4 -> {
                                            setACT(getA());
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // ADD sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetch();
                                    case T2 -> {
                                        add();
                                        executeFetch();
                                    }
                                    case T4 -> {
                                        setTMP(getR(z));
                                        setACT(getA());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 1 -> {
                        if (z == 6) { // ADC M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetch();
                                        case T2 -> {
                                            adc();
                                            executeFetch();
                                        }
                                        case T4 -> {
                                            setACT(getA());
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // ADC sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetch();
                                    case T2 -> {
                                        adc();
                                        executeFetch();
                                    }
                                    case T4 -> {
                                        setTMP(getR(z));
                                        setACT(getA());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 2 -> {
                        if (z == 6) { // SUB M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetch();
                                        case T2 -> {
                                            sub();
                                            executeFetch();
                                        }
                                        case T4 -> {
                                            setACT(getA());
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // SUB sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetch();
                                    case T2 -> {
                                        sub();
                                        executeFetch();
                                    }
                                    case T4 -> {
                                        setTMP(getR(z));
                                        setACT(getA());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 3 -> {
                        if (z == 6) { // SBB M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetch();
                                        case T2 -> {
                                            sbc();
                                            executeFetch();
                                        }
                                        case T4 -> {
                                            setACT(getA());
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // SBB sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetch();
                                    case T2 -> {
                                        sbc();
                                        executeFetch();
                                    }
                                    case T4 -> {
                                        setTMP(getR(z));
                                        setACT(getA());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 4 -> {
                        if (z == 6) { // ANA M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetch();
                                        case T2 -> {
                                            and();
                                            executeFetch();
                                        }
                                        case T4 -> {
                                            setACT(getA());
                                            setCycle(MCycle.M2);
                                        }
                                    }
                                }
                                case M2 -> {
                                    switch (tState) {
                                        case T1 -> {
                                            setAddressLatch(getHL());
                                            setMStatus(MStatus.MEMORY_READ);
                                            setCycle(TState.T2);
                                        }
                                        case T2 -> {
                                            setCycle(TState.T3);
                                        }
                                        case T3 -> {
                                            setTMP(readFromAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // ANA sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetch();
                                    case T2 -> {
                                        and();
                                        executeFetch();
                                    }
                                    case T4 -> {
                                        setTMP(getR(z));
                                        setACT(getA());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 5 -> {
                        if (z == 6) { // XRA M

                        } else { // XRA sss

                        }
                    }
                    case 6 -> {
                        if (z == 6) { // ORA M

                        } else { // ORA sss

                        }
                    }
                    case 7 -> {
                        if (z == 6) { // CMP M

                        } else { // CMP sss

                        }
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
                                        if (mCycle == MCycle.M1) {
                                            switch (tState)  {
                                                case T1, T2, T3 -> executeFetch();
                                                case T4 -> {
                                                    setCycle(TState.T5);
                                                }
                                                case T5 -> {
                                                    setSP(getHL());
                                                    finishInstruction();
                                                }
                                            }
                                        }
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
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetch();
                                        case T4 -> {
                                            int DE = getDE();
                                            setDE(getHL());
                                            setHL(DE);
                                            finishInstruction();
                                        }
                                    }
                                }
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
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetch();
                                            case T2 -> {
                                                add();
                                                executeFetch();
                                            }
                                            case T4 -> {
                                                setACT(getA());
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setTMP(readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 1 -> { // ACI data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetch();
                                            case T2 -> {
                                                adc();
                                                executeFetch();
                                            }
                                            case T4 -> {
                                                setACT(getA());
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setTMP(readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 2 -> { // SUI data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetch();
                                            case T2 -> {
                                                sub();
                                                executeFetch();
                                            }
                                            case T4 -> {
                                                setACT(getA());
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setTMP(readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 3 -> { // SBI data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetch();
                                            case T2 -> {
                                                sbc();
                                                executeFetch();
                                            }
                                            case T4 -> {
                                                setACT(getA());
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setTMP(readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 4 -> { // ANI data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetch();
                                            case T2 -> {
                                                and();
                                                executeFetch();
                                            }
                                            case T4 -> {
                                                setACT(getA());
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getPC());
                                                setMStatus(MStatus.MEMORY_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setPC(getPC() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setTMP(readFromAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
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

    private void setFZ(int value) {
        setFZ((value & 0xFF) == 0x00);
    }

    private void setFS(int value) {
        setFS((value & 0x80) != 0);
    }

    private void setFP(int value) {
        setFP((Integer.bitCount(value & 0xFF) & 1) == 0);
    }

    private void setFZSP(int value) {
        setFZ(value);
        setFS(value);
        setFP(value);
    }

    private void add() {
        int result = getACT() + getTMP();
        setA(result);
        setFZSP(result);
        setFC(result > 0xFF);
        setFAC((getACT() & 0xF) + (getTMP() & 0xF) > 0xF);
    }

    private void adc() {
        int result = getACT() + getTMP() + (getFC() ? 1 : 0);
        setA(result);
        setFZSP(result);
        setFC(result > 0xFF);
        setFAC((getACT() & 0xF) + (getTMP() & 0xF) + (getFC() ? 1 : 0) > 0xF);
    }

    private void sub() {
        int result = getACT() - getTMP();
        setA(result);
        setFZSP(result);
        setFC(getACT() < getTMP());
        setFAC((getACT() & 0xF) < (getTMP() & 0xF));
    }

    private void sbc() {
        int result = getACT() - getTMP() - (getFC() ? 1 : 0);
        setA(result);
        setFZSP(result);
        setFC(getACT() < (getTMP() + (getFC() ? 1 : 0)));
        setFAC((getACT() & 0xF) < (((getTMP() & 0xF) + ((getFC() ? 1 : 0) & 0xF)) & 0xFF));
    }

    private void and() {
        int result = getACT() & getTMP();
        setA(result);
        setFZSP(result);
        setFC(false);
        setFAC(((getACT() | getTMP()) & 0x8) != 0);
    }

    private boolean getCC(int index) {
        return switch (index) {
            case 0 -> !getFZ();
            case 1 -> getFZ();
            case 2 -> !getFC();
            case 3 -> getFC();
            case 4 -> !getFP();
            case 5 -> getFP();
            case 6 -> !getFS();
            case 7 -> getFS();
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
    private void setRPL(int index, int value) {
        switch (index) {
            case 0 -> setC(value);
            case 1 -> setE(value);
            case 2 -> setL(value);
            case 3 -> setSP((getSP() & 0xFF00) | (value & 0xFF));
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp\" table!");
        }
    }

    private int getRPL(int index) {
        return switch (index) {
            case 0 -> getC();
            case 1 -> getE();
            case 2 -> getL();
            case 3 -> getSP() & 0xFF;
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp\" table!");
        };
    }

    private void setRPH(int index, int value) {
        switch (index) {
            case 0 -> setB(value);
            case 1 -> setD(value);
            case 2 -> setH(value);
            case 3 -> setSP(((value & 0xFF) << 8) | (getSP() & 0xFF));
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp\" table!");
        }
    }

    private int getRPH(int index) {
        return switch (index) {
            case 0 -> getB();
            case 1 -> getD();
            case 2 -> getH();
            case 3 -> (getSP() >>> 8) & 0xFF;
            default -> throw new EmulatorException("Illegal index " + index + " for \"rp\" table!");
        };
    }

    private int readFromAddressLatch() {
        return systemBus.getBus().readByte(getAddressLatch());
    }

    private void writeToAddressLatch(int value) {
        systemBus.getBus().writeByte(getAddressLatch(), value);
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

    public enum MStatus {
        INSTRUCTION_FETCH,
        MEMORY_READ,
        MEMORY_WRITE,
        STACK_READ,
        STACK_WRITE,
        INPUT_READ,
        OUTPUT_WRITE,
        INTERRUPT_ACKNOWLEDGE,
        HALT_ACKNOWLEDGE,
        INTERRUPT_ACKNOWLEDGE_WHILE_HALT;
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