package io.github.arkosammy12.jemu.core.hardware;

import io.github.arkosammy12.jemu.core.common.Processor;
import io.github.arkosammy12.jemu.core.exceptions.EmulatorException;

public class Intel8080 implements Processor {

    private static final int CY_MASK = 1; // Carry flag
    private static final int V_MASK = 1 << 1; // Undocumented signed overflow flag. Always 1
    private static final int P_MASK = 1 << 2; // Parity flag
    private static final int U_MASK = 1 << 3; // No flag. Always 0
    private static final int AC_MASK = 1 << 4; // Auxiliary carry flag
    private static final int K_MASK = 1 << 5; // Undocumented signed underflow indicator. Always 0
    private static final int Z_MASK = 1 << 6; // Zero flag
    private static final int S_MASK = 1 << 7; // Sign flag

    private final SystemBus systemBus;

    protected int programCounter; // PC, 16 bits
    protected int stackPointer; // SP, 16 bits
    protected int instructionRegister; // IR, 8 bits
    protected int x;
    protected int y;
    protected int z;
    protected int p;
    protected int q;

    protected int BC; // 16 bits
    protected int DE;
    protected int HL;
    protected int WZ;

    protected int accumulator; // A, 8 bits
    protected int temporaryAccumulator; // ACT, 8 bits
    protected int temporaryRegister; // TMP, 8 bits
    protected int alu;

    protected int flagRegister; // 8 bits (5 used)

    protected boolean interruptFlipFlop; // Internal INT F/F
    protected boolean interruptEnableFlipFlop; // Internal INTE F/F

    protected TState tState = TState.T1;
    protected MCycle mCycle = MCycle.M1;
    protected int addressLatch = 0x0000;
    protected MStatus mStatus = MStatus.INSTRUCTION_FETCH;
    protected boolean conditionMet = false;
    protected boolean eiPending = false;
    protected boolean halted = false;
    protected boolean exitingHalt = false;

    protected boolean sync = false;
    protected boolean dbIn = false;
    protected boolean wr = false;

    protected boolean holdFlipFlop; // Internal HOLD F/F
    protected boolean holdAcknowledge = false;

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
        return this.wr;
    }

    public boolean getDBIN() {
        return this.dbIn;
    }

    protected void setINTE(boolean value) {
        this.interruptEnableFlipFlop = value;
    }

    public boolean getINTE() {
        return this.interruptEnableFlipFlop;
    }

    public boolean getHLDA() {
        return this.holdAcknowledge;
    }

    public boolean getWAIT() {
        return this.tState == TState.TW;
    }

    public boolean getSYNC() {
        return this.sync;
    }

    protected void setPC(int value) {
        this.programCounter = value & 0xFFFF;
    }

    public int getPC() {
        return this.programCounter;
    }

    private int getPCH() {
        return (getPC() >>> 8) & 0xFF;
    }

    private int getPCL() {
        return getPC() & 0xFF;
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

    protected void setFCY(boolean value) {
        setFlags(value ? getFlags() | CY_MASK : getFlags() & ~CY_MASK);
    }

    public boolean getFCY() {
        return (getFlags() & CY_MASK) != 0;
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

    private boolean getConditionMet() {
        return this.conditionMet;
    }

    private void setConditionMet(boolean value) {
        this.conditionMet = value;
    }

    protected void setEIPending(boolean value) {
        this.eiPending = value;
    }

    public boolean getEIPending() {
        return this.eiPending;
    }

    protected void setHalted(boolean value) {
        this.halted = value;
    }

    public boolean isHalted() {
        return this.halted;
    }

    private boolean isDAD() {
        return this.x == 0b00 && (this.instructionRegister & 0xF) == 0b1001;
    }

    private boolean isHLT() {
        return this.instructionRegister == 0x76;
    }

    @Override
    public int cycle() {
        if (this.holdAcknowledge) {
            switch (this.tState) {
                case T4, T5 -> this.execute();
            }
            if (!this.systemBus.getHOLD()) {
                this.setHOLDFF(false);
                this.holdAcknowledge = false;
            }
        } else {
            switch (this.tState) {
                case T1 -> {
                    if (!this.isDAD() || this.mCycle == MCycle.M1) {
                        this.sync = true;
                    }
                    if (this.getEIPending()) {
                        this.setEIPending(false);
                        this.setINTE(true);
                    }
                    if (this.getINTFF()) {
                        this.setINTE(false);
                    }
                }
                case T2 -> {
                    this.sync = false;
                    if (this.isHLT() && !this.exitingHalt) {
                        this.setHalted(true);
                        this.tState = TState.TW;
                    } else {
                        switch (this.mStatus) {
                            case INSTRUCTION_FETCH, MEMORY_READ, STACK_READ, INTERRUPT_ACKNOWLEDGE -> this.dbIn = true;
                            case MEMORY_WRITE, STACK_WRITE, OUTPUT_WRITE -> this.wr = true;
                        }
                    }
                }
            }

            if (this.getHOLDFF()) {
                if (this.tState == TState.T3) {
                    switch (this.mStatus) {
                        case INSTRUCTION_FETCH, MEMORY_READ, STACK_READ, INTERRUPT_ACKNOWLEDGE, INPUT_READ -> this.holdAcknowledge = true;
                    }
                } else {
                    this.holdAcknowledge = true;
                }
            }

            if (this.holdAcknowledge) {
                switch (this.tState) {
                    case T3, T4, T5 -> this.execute();
                }
            } else {
                this.execute();
            }

            switch (this.tState) {
                case TW -> {
                    if (this.isHalted()) {
                        if (!this.pollRESET()) {
                            if (this.systemBus.getHOLD()) {
                                this.setHOLDFF(true);
                            } else {
                                this.pollInterrupts();
                                if (this.getINTFF()) {
                                    this.setCycle(MCycle.M1);
                                    this.setHalted(false);
                                    this.exitingHalt = true;
                                }
                            }
                        }
                    } else {
                        this.setCycle(TState.T3);
                    }
                }
                case T3 -> {
                    if (this.systemBus.getREADY()) {
                        this.tState = TState.TW;
                    }
                }
            }

            if (this.tState != TState.TW) {
                this.pollRESET();
            }
        }

        return 0;
    }

    private void pollInterrupts() {
        if (this.getINTE() && this.systemBus.getINT()) {
            this.setINTFF(true);
        }
    }

    private boolean pollRESET() {
        if (this.systemBus.getRESET()) {
            setPC(0x0000);
            setIR(0x00);
            this.sync = false;
            this.dbIn = false;
            this.wr = false;
            this.setHalted(false);
            this.setHOLDFF(false);
            this.setINTFF(false);
            this.mStatus = MStatus.INSTRUCTION_FETCH;
            this.setCycle(MCycle.M1);
            return true;
        } else {
            return false;
        }
    }

    private void setCycle(MCycle mCycle, TState tState) {
        switch (this.tState) {
            case T2 -> {
                if (!this.getINTE()) {
                    this.setINTFF(false);
                }
            }
            case T3 -> {
                this.dbIn = false;
                this.wr = false;
            }
        }

        this.mCycle = mCycle;
        this.tState = tState;

        switch (this.tState) {
            case T1 -> {
                if (this.mCycle == MCycle.M1) {
                    this.pollInterrupts();
                }
            }
            case T3 -> {
                if (this.systemBus.getREADY()) {
                    this.tState = TState.TW;
                } else if (this.systemBus.getHOLD()) {
                    this.setHOLDFF(true);
                }
            }
        }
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

    private void executeFetchPC() {
        executeFetch(false);
    }

    private void executeFetchWZ() {
        executeFetch(true);
    }

    private void executeFetch(boolean useWZ) {
        switch (this.tState) {
            case T1 -> {
                setAddressLatch(useWZ ? getWZ() : getPC());
                if (this.isHLT() && !this.exitingHalt) {
                    setMStatus(MStatus.HALT_ACKNOWLEDGE);
                } else if (this.getINTFF()) {
                    if (this.exitingHalt) {
                        setMStatus(MStatus.INTERRUPT_ACKNOWLEDGE_WHILE_HALT);
                    } else {
                        setMStatus(MStatus.INTERRUPT_ACKNOWLEDGE);
                    }
                } else {
                    setMStatus(MStatus.INSTRUCTION_FETCH);
                }
                setCycle(TState.T2);
            }
            case T2 -> {
                setPC((useWZ ? getWZ() : getPC()) + (getINTFF() ? 0 : 1));
                setCycle(TState.T3);
            }
            case T3 -> {
                int opcode = readAddressLatch();
                setIR(opcode);
                setTMP(opcode);
                setCycle(TState.T4);
                this.exitingHalt = false;
            }
        }
    }

    private void execute() {
        switch (x) {
            case 0 -> {
                switch (z) {
                    case 0 -> {
                        switch (y) {
                            case 0,
                                1, 2, 3, 4, 5, 6, 7 /* (illegal) */ -> { // NOP
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
                                        case T4 -> finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 1 -> {
                        switch (q) {
                            case 0 -> { // LXI rp, data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setRPL(p, readAddressLatch());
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
                                                setRPH(p, readAddressLatch());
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
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setFCY(getACT() + getTMP() > 0xFF);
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
                                                setALU(getACT() + getTMP() + (getFCY() ? 1 : 0));
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setH(getALU());
                                                setFCY(getACT() + getTMP() + (getFCY() ? 1 : 0) > 0xFF);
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
                                                    case T1, T2, T3 -> executeFetchPC();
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
                                                        writeAddressLatch(getA());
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
                                                   case T1, T2, T3 -> executeFetchPC();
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
                                                        setA(readAddressLatch());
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
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setZ(readAddressLatch());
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
                                                setW(readAddressLatch());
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
                                                writeAddressLatch(getL());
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
                                                writeAddressLatch(getH());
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
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setZ(readAddressLatch());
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
                                                setW(readAddressLatch());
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
                                                setL(readAddressLatch());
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
                                                setH(readAddressLatch());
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
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setZ(readAddressLatch());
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
                                                setW(readAddressLatch());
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
                                                writeAddressLatch(getA());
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
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setZ(readAddressLatch());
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
                                                setW(readAddressLatch());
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
                                                setA(readAddressLatch());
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
                                        case T1, T2, T3 -> executeFetchPC();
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
                                        case T1, T2, T3 -> executeFetchPC();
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
                                        case T1, T2, T3 -> executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            setALU(getTMP() + 1);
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
                                            writeAddressLatch(getALU());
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
                                    case T1, T2, T3 -> executeFetchPC();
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
                                        case T1, T2, T3 -> executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            setALU(getTMP() - 1);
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
                                            writeAddressLatch(getALU());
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
                                    case T1, T2, T3 -> executeFetchPC();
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
                                        case T1, T2, T3 -> executeFetchPC();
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
                                            setTMP(readAddressLatch());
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
                                            writeAddressLatch(getTMP());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // MVI ddd, data
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                       case T1, T2, T3 -> executeFetchPC();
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
                                            setR(y, readAddressLatch());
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
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            boolean shiftedOut = (getA() & 0x80) != 0;
                                            setA(getALU());
                                            setFCY(shiftedOut);
                                            executeFetchPC();
                                        }
                                        case T4 -> {
                                            setALU(getA());
                                            setALU((getALU() << 1) | ((getA() & 0x80) != 0 ? 1 : 0));
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 1 -> { // RRC
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            boolean shiftedOut = (getA() & 1) != 0;
                                            setA(getALU());
                                            setFCY(shiftedOut);
                                            executeFetchPC();
                                        }
                                        case T4 -> {
                                            setALU(getA());
                                            setALU(((getA() & 1) != 0 ? 0x80 : 0x00) | (getALU() >>> 1));
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 2 -> { // RAL
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            boolean shiftedOut = (getA() & 0x80) != 0;
                                            setA(getALU());
                                            setFCY(shiftedOut);
                                            executeFetchPC();
                                        }
                                        case T4 -> {
                                            setALU(getA());
                                            setALU((getALU() << 1) | (getFCY() ? 1 : 0));
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 3 -> { // RAR
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            boolean shiftedOut = (getA() & 1) != 0;
                                            setA(getALU());
                                            setFCY(shiftedOut);
                                            executeFetchPC();
                                        }
                                        case T4 -> {
                                            setALU(getA());
                                            setALU((getFCY() ? 0x80 : 0x00) | (getALU() >>> 1));
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 4 -> { // DAA
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
                                        case T4 -> {
                                            int correction = 0;
                                            if (getFAC() || (getA() & 0x0F) > 0x09) {
                                                correction |= 0x06;
                                            }
                                            if (getFCY() || (getA() & 0xFF) > 0x99) {
                                                correction |= 0x60;
                                                setFCY(true);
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
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
                                        case T4 -> {
                                            setA(~getA());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 6 -> { // STC
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
                                        case T4 -> {
                                            setFCY(true);
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 7 -> { // CMC
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
                                        case T4 -> {
                                            setFCY(!getFCY());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            case 1 -> {
                if (y == 6 && z == 6) { // HLT
                    if (mCycle == MCycle.M1) {
                        switch (tState) {
                            case T1, T2, T3 -> executeFetchPC();
                            case T4 -> {
                                finishInstruction();
                            }
                        }
                    }
                } else if (z == 6) { // MOV ddd, M
                    switch (mCycle) {
                        case M1 -> {
                            switch (tState) {
                                case T1, T2, T3 -> executeFetchPC();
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
                                    setR(y, readAddressLatch());
                                    finishInstruction();
                                }
                            }
                        }
                    }
                } else if (y == 6) { // MOV M, sss
                    switch (mCycle) {
                        case M1 -> {
                            switch (tState) {
                                case T1, T2, T3 -> executeFetchPC();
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
                                    writeAddressLatch(getTMP());
                                    finishInstruction();
                                }
                            }
                        }
                    }
                } else { // MOV ddd, sss
                    if (mCycle == MCycle.M1) {
                        switch (tState) {
                            case T1, T2, T3 -> executeFetchPC();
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
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            add();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // ADD sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        add();
                                        executeFetchPC();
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
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            adc();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // ADC sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        adc();
                                        executeFetchPC();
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
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            sub();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // SUB sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        sub();
                                        executeFetchPC();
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
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            sbc();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // SBB sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        sbc();
                                        executeFetchPC();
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
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            and();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // ANA sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        and();
                                        executeFetchPC();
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
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            xor();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // XRA sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        xor();
                                        executeFetchPC();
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
                    case 6 -> {
                        if (z == 6) { // ORA M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            or();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // ORA sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        or();
                                        executeFetchPC();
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
                    case 7 -> {
                        if (z == 6) { // CMP M
                            switch (mCycle) {
                                case M1 -> {
                                    switch (tState) {
                                        case T1, T3 -> executeFetchPC();
                                        case T2 -> {
                                            cmp();
                                            executeFetchPC();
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
                                            setTMP(readAddressLatch());
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        } else { // CMP sss
                            if (mCycle == MCycle.M1) {
                                switch (tState) {
                                    case T1, T3 -> executeFetchPC();
                                    case T2 -> {
                                        cmp();
                                        executeFetchPC();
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
                }
            }
            case 3 -> {
                switch (z) {
                    case 0 -> { // R cc (RET conditional)
                        switch (mCycle) {
                            case M1 -> {
                                switch (tState) {
                                    case T1, T2, T3 -> executeFetch(getConditionMet());
                                    case T4 -> {
                                        setCycle(TState.T5);
                                    }
                                    case T5 -> {
                                        if (getCC(y)) {
                                            setConditionMet(true);
                                            setCycle(MCycle.M2);
                                        } else {
                                            setConditionMet(false);
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case M2 -> {
                                switch (tState) {
                                    case T1 -> {
                                        setAddressLatch(getSP());
                                        setMStatus(MStatus.STACK_READ);
                                        setCycle(TState.T2);
                                    }
                                    case T2 -> {
                                        setSP(getSP() + 1);
                                        setCycle(TState.T3);
                                    }
                                    case T3 -> {
                                        setZ(readAddressLatch());
                                        setCycle(MCycle.M3);
                                    }
                                }
                            }
                            case M3 -> {
                                switch (tState) {
                                    case T1 -> {
                                        setAddressLatch(getSP());
                                        setMStatus(MStatus.STACK_READ);
                                        setCycle(TState.T2);
                                    }
                                    case T2 -> {
                                        setSP(getSP() + 1);
                                        setCycle(TState.T3);
                                    }
                                    case T3 -> {
                                        setW(readAddressLatch());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 1 -> {
                        switch (q) {
                            case 0 -> { // POP rp
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetchPC();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setSP(getSP() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                int low = readAddressLatch();
                                                if (p == 3) {
                                                    setFlags(low);
                                                } else {
                                                    setRPL(p, low);
                                                }
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setSP(getSP() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                int high = readAddressLatch();
                                                if (p == 3) {
                                                    setA(high);
                                                } else {
                                                    setRPH(p, high);
                                                }
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 1 -> {
                                switch (p) {
                                    case 0,
                                         1 /* (illegal) */ -> { // RET
                                        switch (mCycle) {
                                            case M1 -> {
                                                switch (tState) {
                                                    case T1, T2, T3 -> executeFetchWZ();
                                                    case T4 -> {
                                                        setCycle(MCycle.M2);
                                                    }
                                                }
                                            }
                                            case M2 -> {
                                                switch (tState) {
                                                    case T1 -> {
                                                        setAddressLatch(getSP());
                                                        setMStatus(MStatus.STACK_READ);
                                                        setCycle(TState.T2);
                                                    }
                                                    case T2 -> {
                                                        setSP(getSP() + 1);
                                                        setCycle(TState.T3);
                                                    }
                                                    case T3 -> {
                                                        setZ(readAddressLatch());
                                                        setCycle(MCycle.M3);
                                                    }
                                                }
                                            }
                                            case M3 -> {
                                                switch (tState) {
                                                    case T1 -> {
                                                        setAddressLatch(getSP());
                                                        setMStatus(MStatus.STACK_READ);
                                                        setCycle(TState.T2);
                                                    }
                                                    case T2 -> {
                                                        setSP(getSP() + 1);
                                                        setCycle(TState.T3);
                                                    }
                                                    case T3 -> {
                                                        setW(readAddressLatch());
                                                        finishInstruction();
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    case 2 -> { // PCHL
                                        if (mCycle == MCycle.M1) {
                                            switch (tState)  {
                                                case T1, T2, T3 -> executeFetchPC();
                                                case T4 -> {
                                                    setCycle(TState.T5);
                                                }
                                                case T5 -> {
                                                    setPC(getHL());
                                                    finishInstruction();
                                                }
                                            }
                                        }
                                    }
                                    case 3 -> { // SPHL
                                        if (mCycle == MCycle.M1) {
                                            switch (tState)  {
                                                case T1, T2, T3 -> executeFetchPC();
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
                        switch (mCycle) {
                            case M1 -> {
                                switch (tState) {
                                    case T1, T2, T3 -> executeFetch(getConditionMet());
                                    case T4 -> {
                                        setConditionMet(getCC(y));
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
                                        setZ(readAddressLatch());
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
                                        setW(readAddressLatch());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 3 -> {
                        switch (y) {
                            case 0,
                                 1 /* (illegal) */ -> { // JMP addr
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetchWZ();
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
                                                setZ(readAddressLatch());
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
                                                setW(readAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 2 -> { // OUT port
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setWZ(readAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch((getWZ() << 8) | getWZ());
                                                setMStatus(MStatus.OUTPUT_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                writeAddressLatch(getA());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 3 -> { // IN port
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetchPC();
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
                                                setWZ(readAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch((getWZ() << 8) | getWZ());
                                                setMStatus(MStatus.INPUT_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setA(readAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 4 -> { // XTHL
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetchPC();
                                            case T4 -> {
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setSP(getSP() + 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setZ(readAddressLatch());
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_READ);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                setW(readAddressLatch());
                                                setCycle(MCycle.M4);
                                            }
                                        }
                                    }
                                    case M4 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setSP(getSP() - 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                writeAddressLatch(getH());
                                                setCycle(MCycle.M5);
                                            }
                                        }
                                    }
                                    case M5 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                writeAddressLatch(getL());
                                                setCycle(TState.T4);
                                            }
                                            case T4 -> {
                                                setCycle(TState.T5);
                                            }
                                            case T5 -> {
                                                setHL(getWZ());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 5 -> { // XCHG
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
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
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
                                        case T4 -> {
                                            setINTE(false);
                                            setEIPending(false);
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case 7 -> { // EI
                                if (mCycle == MCycle.M1) {
                                    switch (tState) {
                                        case T1, T2, T3 -> executeFetchPC();
                                        case T4 -> {
                                            setEIPending(true);
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 4 -> { // C cc addr (CALL conditional)
                        switch (mCycle) {
                            case M1 -> {
                                switch (tState) {
                                    case T1, T2, T3 -> executeFetch(getConditionMet());
                                    case T4 -> {
                                        setCycle(TState.T5);
                                    }
                                    case T5 -> {
                                        if (getCC(y)) {
                                            setSP(getSP() - 1);
                                            setConditionMet(true);
                                        } else {
                                            setConditionMet(false);
                                        }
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
                                        setZ(readAddressLatch());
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
                                        setW(readAddressLatch());
                                        if (getConditionMet()) {
                                            setCycle(MCycle.M4);
                                        } else {
                                            finishInstruction();
                                        }
                                    }
                                }
                            }
                            case M4 -> {
                                switch (tState) {
                                    case T1 -> {
                                        setAddressLatch(getSP());
                                        setMStatus(MStatus.STACK_WRITE);
                                        setCycle(TState.T2);
                                    }
                                    case T2 -> {
                                        setSP(getSP() - 1);
                                        setCycle(TState.T3);
                                    }
                                    case T3 -> {
                                        writeAddressLatch(getPCH());
                                        setCycle(MCycle.M5);
                                    }
                                }
                            }
                            case M5 -> {
                                switch (tState) {
                                    case T1 -> {
                                        setAddressLatch(getSP());
                                        setMStatus(MStatus.STACK_WRITE);
                                        setCycle(TState.T2);
                                    }
                                    case T2 -> {
                                        setCycle(TState.T3);
                                    }
                                    case T3 -> {
                                        writeAddressLatch(getPCL());
                                        finishInstruction();
                                    }
                                }
                            }
                        }
                    }
                    case 5 -> {
                        switch (q) {
                            case 0 -> { // PUSH rp
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T2, T3 -> executeFetchPC();
                                            case T4 -> {
                                                setCycle(TState.T5);
                                            }
                                            case T5 -> {
                                                setSP(getSP() - 1);
                                                setCycle(MCycle.M2);
                                            }
                                        }
                                    }
                                    case M2 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setSP(getSP() - 1);
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                int high = p == 3 ? getA() : getRPH(p);
                                                writeAddressLatch(high);
                                                setCycle(MCycle.M3);
                                            }
                                        }
                                    }
                                    case M3 -> {
                                        switch (tState) {
                                            case T1 -> {
                                                setAddressLatch(getSP());
                                                setMStatus(MStatus.STACK_WRITE);
                                                setCycle(TState.T2);
                                            }
                                            case T2 -> {
                                                setCycle(TState.T3);
                                            }
                                            case T3 -> {
                                                int low = p == 3 ? getFlags() : getRPL(p);
                                                writeAddressLatch(low);
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 1 -> {
                                switch (p) {
                                    case 0,
                                         1, 2, 3 /* (illegal) */ -> { // CALL addr
                                        switch (mCycle) {
                                            case M1 -> {
                                                switch (tState) {
                                                    case T1, T2, T3 -> executeFetchWZ();
                                                    case T4 -> {
                                                        setCycle(TState.T5);
                                                    }
                                                    case T5 -> {
                                                        setSP(getSP() - 1);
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
                                                        setZ(readAddressLatch());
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
                                                        setW(readAddressLatch());
                                                        setCycle(MCycle.M4);
                                                    }
                                                }
                                            }
                                            case M4 -> {
                                                switch (tState) {
                                                    case T1 -> {
                                                        setAddressLatch(getSP());
                                                        setMStatus(MStatus.STACK_WRITE);
                                                        setCycle(TState.T2);
                                                    }
                                                    case T2 -> {
                                                        setSP(getSP() - 1);
                                                        setCycle(TState.T3);
                                                    }
                                                    case T3 -> {
                                                        writeAddressLatch(getPCH());
                                                        setCycle(MCycle.M5);
                                                    }
                                                }
                                            }
                                            case M5 -> {
                                                switch (tState) {
                                                    case T1 -> {
                                                        setAddressLatch(getSP());
                                                        setMStatus(MStatus.STACK_WRITE);
                                                        setCycle(TState.T2);
                                                    }
                                                    case T2 -> {
                                                        setCycle(TState.T3);
                                                    }
                                                    case T3 -> {
                                                        writeAddressLatch(getPCL());
                                                        finishInstruction();
                                                    }
                                                }
                                            }
                                        }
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
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                add();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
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
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                adc();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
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
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                sub();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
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
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                sbc();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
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
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                and();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 5 -> { // XRI data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                xor();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 6 -> { // ORI data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                or();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                            case 7 -> { // CPI data
                                switch (mCycle) {
                                    case M1 -> {
                                        switch (tState) {
                                            case T1, T3 -> executeFetchPC();
                                            case T2 -> {
                                                cmp();
                                                executeFetchPC();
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
                                                setTMP(readAddressLatch());
                                                finishInstruction();
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    case 7 -> { // RST n
                         switch (mCycle) {
                             case M1 -> {
                                 switch (tState) {
                                     case T1, T2, T3 -> executeFetchWZ();
                                     case T4 -> {
                                         setCycle(TState.T5);
                                     }
                                     case T5 -> {
                                         setSP(getSP() - 1);
                                         setCycle(MCycle.M2);
                                     }

                                 }
                             }
                             case M2 -> {
                                 switch (tState) {
                                     case T1 -> {
                                         setAddressLatch(getSP());
                                         setMStatus(MStatus.STACK_WRITE);
                                         setCycle(TState.T2);
                                     }
                                     case T2 -> {
                                         setSP(getSP() - 1);
                                         setCycle(TState.T3);
                                     }
                                     case T3 -> {
                                         writeAddressLatch(getPCH());
                                         setCycle(MCycle.M3);
                                     }
                                 }
                             }
                             case M3 -> {
                                 switch (tState) {
                                     case T1 -> {
                                         setAddressLatch(getSP());
                                         setMStatus(MStatus.STACK_WRITE);
                                         setCycle(TState.T2);
                                     }
                                     case T2 -> {
                                         setCycle(TState.T3);
                                     }
                                     case T3 -> {
                                         writeAddressLatch(getPCL());
                                         setWZ(y * 8);
                                         finishInstruction();
                                     }
                                 }
                             }
                         }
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
        setFCY(result > 0xFF);
        setFAC((getACT() & 0xF) + (getTMP() & 0xF) > 0xF);
    }

    private void adc() {
        int result = getACT() + getTMP() + (getFCY() ? 1 : 0);
        setA(result);
        setFZSP(result);
        setFAC((getACT() & 0xF) + (getTMP() & 0xF) + (getFCY() ? 1 : 0) > 0xF);
        setFCY(result > 0xFF);
    }

    private void sub() {
        setTMP(~getTMP());
        setFCY(true);
        adc();
        setFCY(!getFCY());
    }

    private void sbc() {
        setTMP(~getTMP());
        setFCY(!getFCY());
        adc();
        setFCY(!getFCY());
    }

    private void and() {
        int result = getACT() & getTMP();
        setA(result);
        setFZSP(result);
        setFCY(false);
        setFAC(((getACT() | getTMP()) & 0x8) != 0);
    }

    private void xor() {
        int result = getACT() ^ getTMP();
        setA(result);
        setFZSP(result);
        setFCY(false);
        setFAC(false);
    }

    private void or() {
        int result = getACT() | getTMP();
        setA(result);
        setFZSP(result);
        setFCY(false);
        setFAC(false);
    }

    private void cmp() {
        setTMP(~getTMP());
        int result = getACT() + getTMP() + 1;
        setFZSP(result);
        setFAC((getACT() & 0xF) + (getTMP() & 0xF) + 1 > 0xF);
        setFCY(result <= 0xFF);
    }

    private boolean getCC(int index) {
        return switch (index) {
            case 0 -> !getFZ();
            case 1 -> getFZ();
            case 2 -> !getFCY();
            case 3 -> getFCY();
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

    private int readAddressLatch() {
        return systemBus.getBus().readByte(getAddressLatch());
    }

    private void writeAddressLatch(int value) {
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
        INSTRUCTION_FETCH(true, false, true, false, false, false, false, false),
        MEMORY_READ(true, false, false, false, false, false, false, false),
        MEMORY_WRITE(false, false, false, false, false, false, true, false),
        STACK_READ(true, false, false, false, false, true, false, false),
        STACK_WRITE(false, false, false, false, false, true, true, false),
        INPUT_READ(false, true, false, false, false, false, false, false),
        OUTPUT_WRITE(false, false, false, true, false, false, true, false),
        INTERRUPT_ACKNOWLEDGE(false, false, true, false, false, false, false, true),
        HALT_ACKNOWLEDGE(true, false, false, false, true, false, false, false),
        INTERRUPT_ACKNOWLEDGE_WHILE_HALT(false, false, true, false, true, false, false, true);

        private final boolean inta;
        private final boolean wo;
        private final boolean stack;
        private final boolean hlta;
        private final boolean out;
        private final boolean m1;
        private final boolean inp;
        private final boolean memr;

        MStatus(boolean memr, boolean inp, boolean m1, boolean out, boolean hlta, boolean stack, boolean wo, boolean inta) {
            this.memr = memr;
            this.inp = inp;
            this.m1 = m1;
            this.out = out;
            this.hlta = hlta;
            this.stack = stack;
            this.wo = wo;
            this.inta = inta;
        }

        public boolean getINTA() {
            return this.inta;
        }

        public boolean getWO() {
            return this.wo;
        }

        public boolean getSTACK() {
            return this.stack;
        }

        public boolean getHLTA() {
            return this.hlta;
        }

        public boolean getOUT() {
            return this.out;
        }

        public boolean getM1() {
            return this.m1;
        }

        public boolean getINP() {
            return this.inp;
        }

        public boolean getMEMR() {
            return this.memr;
        }

    }

    protected enum TState {
        T1,
        T2,
        TW,
        T3,
        T4,
        T5
    }

    protected enum MCycle {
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