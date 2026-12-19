package io.github.arkosammy12.jemu.core.hardware;

import io.github.arkosammy12.jemu.core.common.Emulator;
import io.github.arkosammy12.jemu.core.common.Processor;

import static io.github.arkosammy12.jemu.core.hardware.CDP1802.State.*;

public class CDP1802 implements Processor {

    private final SystemBus systemBus;

    private int accumulator; // D
    private boolean dataFlagRegister; // DF
    private int auxiliaryHoldingRegister; // B
    private final int[] registers = new int[16]; // R(N | X | P)
    private int programCounterIndex; // P
    private int dataPointerIndex; // X
    private int lowOrderInstructionDigit; // N
    private int highOrderInstructionDigit; // I
    private int temporaryRegister; // T
    private boolean interruptEnable; // IE
    private boolean outputFlipFlop; // Q

    private MachineCycleHalf machineCycleHalf = MachineCycleHalf.EXECUTE;
    private Mode currentMode;
    private State currentState = State.S0_FETCH;
    private boolean s1ExecuteSecondCycle = false;
    private boolean idling = false;
    private boolean dmaInOnLoadCycle = false;

    public CDP1802(SystemBus systemBus) {
        this.systemBus = systemBus;

        // Trigger initial resetting of the CPU
        this.currentMode = Mode.RESET;
    }

    public boolean getSC0() {
        if (systemBus.getCLEAR()) {
            return S1_EXECUTE.getSC0();
        } else {
            return this.currentState.getSC0();
        }
    }

    public boolean getSC1() {
        if (systemBus.getCLEAR()) {
            return S1_EXECUTE.getSC1();
        } else {
            return this.currentState.getSC1();
        }
    }

    protected void setD(int value) {
        this.accumulator = value & 0xFF;
    }

    protected void setDF(boolean value) {
        this.dataFlagRegister = value;
    }

    protected void setB(int value) {
        this.auxiliaryHoldingRegister = value & 0xFF;
    }

    protected void setR(int index, int value) {
        this.registers[index] = value & 0xFFFF;
    }

    protected void setR0(int index, int value) {
        this.registers[index] = (this.getR1(index) << 8) | (value & 0xFF);
    }

    protected void setR1(int index, int value) {
        this.registers[index] = ((value & 0xFF) << 8) | this.getR0(index);
    }

    protected void setP(int value) {
        this.programCounterIndex = value & 0xF;
    }

    protected void setX(int value) {
        this.dataPointerIndex = value & 0xF;
    }

    protected void setN(int value) {
        this.lowOrderInstructionDigit = value & 0xF;
    }

    protected void setI(int value) {
        this.highOrderInstructionDigit = value & 0xF;
    }

    protected void setT(int value) {
        this.temporaryRegister = value & 0xFF;
    }

    protected void setIE(boolean value) {
        this.interruptEnable = value;
    }

    protected void setQ(boolean value) {
        this.outputFlipFlop = value;
    }

    public int getD() {
        return this.accumulator;
    }

    public boolean getDF() {
        return this.dataFlagRegister;
    }

    public int getB() {
        return this.auxiliaryHoldingRegister;
    }

    public int getR(int index) {
        return this.registers[index];
    }

    public int getR0(int index) {
        return this.registers[index] & 0xFF;
    }

    public int getR1(int index) {
        return (this.registers[index] & 0xFF00) >>> 8;
    }

    public int getP() {
        return this.programCounterIndex;
    }

    public int getX() {
        return this.dataPointerIndex;
    }

    public int getN() {
        return this.lowOrderInstructionDigit;
    }

    public int getI() {
        return this.highOrderInstructionDigit;
    }

    public int getT() {
        return this.temporaryRegister;
    }

    public boolean getIE() {
        return this.interruptEnable;
    }

    public boolean getQ() {
        return this.outputFlipFlop;
    }

    @Override
    public int cycle() {
        switch (this.machineCycleHalf) {
            case EXECUTE -> {
                switch (this.currentMode) {
                    case RESET -> onReset();
                    case INIT -> onInit();
                    case LOAD -> {
                        if (this.dmaInOnLoadCycle) {
                            onDmaIn();
                        }
                        onReset();
                    }
                    case RUN -> {
                        switch (currentState) {
                            case S0_FETCH -> onFetch();
                            case S1_EXECUTE -> onExecute();
                            case S2_DMA_IN -> onDmaIn();
                            case S2_DMA_OUT -> onDmaOut();
                            case S3_INTERRUPT -> onInterrupt();
                        }
                    }
                }
            }
            case NEXT_STATE -> {
                switch (this.currentMode) {
                    case RESET -> onResetNextState();
                    case LOAD -> {
                        onResetNextState();
                        if (systemBus.getDMAIN()) {
                            this.dmaInOnLoadCycle = true;
                        }
                    }
                    case RUN -> this.currentState = switch (currentState) {
                        case S3_INTERRUPT -> {
                            if (systemBus.getDMAOUT()) {
                                yield S2_DMA_OUT;
                            } else if (systemBus.getDMAIN()) {
                                yield S2_DMA_IN;
                            } else {
                                yield S0_FETCH;
                            }
                        }
                        case S0_FETCH -> S1_EXECUTE;
                        case S1_EXECUTE -> {
                            if (this.s1ExecuteSecondCycle) {
                                yield S1_EXECUTE;
                            } else {
                                if (systemBus.getDMAOUT()) {
                                    this.idling = false;
                                    yield S2_DMA_OUT;
                                } else if (systemBus.getDMAIN()) {
                                    this.idling = false;
                                    yield S2_DMA_IN;
                                } else {
                                    if (this.systemBus.getINT() && getIE()) {
                                        this.idling = false;
                                        yield S3_INTERRUPT;
                                    } else if (this.idling) {
                                        yield S1_EXECUTE;
                                    } else {
                                        yield S0_FETCH;
                                    }
                                }
                            }
                        }
                        case S2_DMA_IN, S2_DMA_OUT -> {
                            if (systemBus.getDMAOUT()) {
                                yield S2_DMA_OUT;
                            } else if (systemBus.getDMAIN()) {
                                yield S2_DMA_IN;
                            } else if (this.systemBus.getINT() && getIE()) {
                                yield S3_INTERRUPT;
                            } else {
                                yield S0_FETCH;
                            }
                        }
                    };
                }

                Mode polledMode = Mode.getModeForControlLines(systemBus.getCLEAR(), systemBus.getWAIT());
                if (this.currentMode == Mode.RESET && polledMode != Mode.RESET) {
                    this.currentMode = Mode.INIT;
                } else {
                    this.currentMode = polledMode;
                }
            }
        }
        this.machineCycleHalf = this.machineCycleHalf.getOpposite();
        return 0;
    }

    private void onReset() {
        setI(0);
        setN(0);
        setQ(false);
        setIE(true);
        this.dmaInOnLoadCycle = false;
    }

    private void onResetNextState() {
        this.idling = false;
        this.s1ExecuteSecondCycle = false;
        this.currentState = S0_FETCH;
    }

    private void onInit() {
        setX(0);
        setP(0);
        setR(0, 0);
        this.dmaInOnLoadCycle = false;
    }

    private void onFetch() {
        int pc = getR(getP());
        int opcode = this.systemBus.getBus().readByte(pc);
        setR(getP(), pc + 1);
        setI((opcode & 0xF0) >>> 4);
        setN(opcode & 0x0F);
    }

    private void onDmaIn() {
        this.systemBus.getBus().writeByte(getR(0), this.systemBus.readDMAIN(getR(0)));
        setR(0, getR(0) + 1);
    }

    private void onDmaOut() {
        this.systemBus.writeDMAOUT(getR(0), this.systemBus.getBus().readByte(getR(0)));
        setR(0, getR(0) + 1);
    }

    private void onInterrupt() {
        setT(getX() << 4 | getP());
        setIE(false);
        setP(1);
        setX(2);
    }

    private void onExecute() {
        switch (getI()) {
            case 0x0 -> {
                if (getN() != 0) { // 0N: LDN | M(R(N)) → D; FOR N not 0
                    setD(this.systemBus.getBus().readByte(getR(getN())));
                } else { // 00: IDL | IDLE.
                    this.idling = true;
                    this.systemBus.getBus().readByte(getR(0)); // Dummy read for accurate bus activity
                }
            }
            case 0x1 -> { // 1N: INC | R(N) + 1 → R(N)
                setR(getN(), getR(getN()) + 1);
            }
            case 0x2 -> { // 2N: DEC | R(N) - 1 → R(N)
                setR(getN(), getR(getN()) - 1);
            }
            case 0x3 -> {
                switch (getN()) {
                    case 0x0 -> { // 30: BR | M(R(P)) -> R(P).0
                        setR0(getP(), this.systemBus.getBus().readByte(getR(getP())));
                    }
                    case 0x1 -> { // 31: BQ | IF Q = 1, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (getQ()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x2 -> { // 32: BZ | IF D = 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (getD() == 0) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x3 -> { // 33: BDF | IF DF = 1, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (getDF()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x4 -> { // 34: B1 | IF EF1 = 1, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (systemBus.getEF1()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x5 -> { // 35: B2 | IF EF2 = 1, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (systemBus.getEF2()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x6 -> { // 36: B3 | IF EF3 = 1, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (systemBus.getEF3()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x7 -> { // 37: B4 | IF EF4 = 1, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (systemBus.getEF4()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x8 -> { // 38: NBR | R(P) + 1 → R(P)
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0x9 -> { // 39: BNQ | IF Q = 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (!getQ()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xA -> { // 3A: BNZ | IF D NOT 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (getD() != 0) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xB -> { // 3B: BNF | IF DF = 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (!getDF()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xC -> { // 3C: BN1 | IF EF1 = 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (!systemBus.getEF1()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xD -> { // 3D: BN2 | IF EF2 = 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (!systemBus.getEF2()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xE -> { // 3E: BN3 | IF EF3 = 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (!systemBus.getEF3()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xF -> { // 3F: BN4 | IF EF4 = 0, M(R(P)) → R(P).0, ELSE R(P) + 1 → R(P)
                        int value = this.systemBus.getBus().readByte(getR(getP()));
                        if (!systemBus.getEF4()) {
                            setR0(getP(), value);
                        } else {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                }
            }
            case 0x4 -> { // 4N: LDA | M(R(N)) → D; R(N) + 1 → R(N)
                setD(this.systemBus.getBus().readByte(getR(getN())));
                setR(getN(), getR(getN()) + 1);
            }
            case 0x5 -> { // 5N: STR | D → M(R(N))
                this.systemBus.getBus().writeByte(getR(getN()), getD());
            }
            case 0x6 -> {
                int N = getN();
                if (N == 0x0) { // 60: IRX | R(X) + 1 → R(X)
                    this.systemBus.getBus().readByte(getR(getX())); // Dummy read for accurate bus activity
                    setR(getX(), getR(getX()) + 1);
                } else if (N >= 0x1 && N <= 0x7) { // 6N: OUT | M(R(X)) → BUS; R(X) + 1 → R(X)
                    int NX = N & 7;
                    this.systemBus.writeIO(NX, this.systemBus.getBus().readByte(getR(getX())));
                    setR(getX(), getR(getX()) + 1);
                } else if (N >= 0x9 && N <= 0xF) { // 6N: INP | BUS → M(R(X)), D
                    int NX = N & 7;
                    int input = this.systemBus.readIO(NX);
                    this.systemBus.getBus().writeByte(getR(getX()), input);
                    setD(input);
                } else if (N == 0x8) { // 68: Undefined. Return 0xFF from pull up data bus
                    this.systemBus.getBus().writeByte(getR(getX()), 0xFF);
                    setD(0xFF);
                }
            }
            case 0x7 -> {
                switch (getN()) {
                    case 0x0 -> { // 70: RET | M(R(X)) → (X, P); R(X) + 1 → R(X), 1 → IE
                        int value = this.systemBus.getBus().readByte(getR(getX()));
                        setR(getX(), getR(getX()) + 1);
                        setX((value & 0xF0) >>> 4);
                        setP(value & 0x0F);
                        setIE(true);
                    }
                    case 0x1 -> { // 71: DIS | M(R(X)) → (X, P); R(X) + 1 → R(X), 0 → IE
                        int value = this.systemBus.getBus().readByte(getR(getX()));
                        setR(getX(), getR(getX()) + 1);
                        setX((value & 0xF0) >>> 4);
                        setP(value & 0x0F);
                        setIE(false);
                    }
                    case 0x2 -> { // 72: LDXA | M(R(X)) → D; R(X) + 1 → R(X)
                        setD(this.systemBus.getBus().readByte(getR(getX())));
                        setR(getX(), getR(getX()) + 1);
                    }
                    case 0x3 -> { // 73: STXD | D → M(R(X)); R(X) - 1 → R(X)
                        this.systemBus.getBus().writeByte(getR(getX()), getD());
                        setR(getX(), getR(getX()) - 1);
                    }
                    case 0x4 -> { // 74: ADC | M(R(X)) + D + DF → DF, D
                        int result = this.systemBus.getBus().readByte(getR(getX())) + getD() + (getDF() ? 1 : 0);
                        setD(result);
                        setDF(result > 0xFF);
                    }
                    case 0x5 -> { // 75: SBD | M(R(X)) - D - (NOT DF) → DF, D
                        int result = this.systemBus.getBus().readByte(getR(getX())) - getD() - (getDF() ? 0 : 1);
                        setD(result);
                        setDF(result >= 0);
                    }
                    case 0x6 -> { // 76: SHRC | SHIFT D RIGHT, LSB(D) → DF, DF → MSB(D)
                        boolean DF = getDF();
                        boolean shiftedOut = (getD() & 1) != 0;
                        setD((DF ? 0x80 : 0x00) | (getD() >>> 1));
                        setDF(shiftedOut);
                    }
                    case 0x7 -> { // 77: SMB | D - M(R(X)) - (NOT DF) → DF, D
                        int result = getD() - this.systemBus.getBus().readByte(getR(getX())) - (getDF() ? 0 : 1);
                        setD(result);
                        setDF(result >= 0);
                    }
                    case 0x8 -> { // 78: SAV | T → M(R(X))
                        this.systemBus.getBus().writeByte(getR(getX()), getT());
                    }
                    case 0x9 -> { // 79: MARK | (X, P) → T; (X, P) → M(R(2)), THEN P → X; R(2) - 1 → R(2)
                        int value = (getX() << 4) | getP();
                        setT(value);
                        this.systemBus.getBus().writeByte(getR(2), value);
                        setX(getP());
                        setR(2, getR(2) - 1);
                    }
                    case 0xA -> { // 7A: REQ | 0 → Q
                        setQ(false);
                    }
                    case 0xB -> { // 7B: SEQ | 1 → Q
                        setQ(true);
                    }
                    case 0xC -> { // 7C: ADCI | M(R(P)) + D + DF → DF, D; R(P) + 1 → R(P)
                        int result = this.systemBus.getBus().readByte(getR(getP())) + getD() + (getDF() ? 1 : 0);
                        setD(result);
                        setDF(result > 0xFF);
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0xD -> { // 7D: SBDI | M(R(P)) - D - (Not DF) → DF, D; R(P) + 1 → R(P)
                        int result = this.systemBus.getBus().readByte(getR(getP())) - getD() - (getDF() ? 0 : 1);
                        setD(result);
                        setDF(result >= 0);
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0xE -> { // 7E: SHLC | SHIFT D LEFT, MSB(D) → DF, DF → LSB(D)
                        boolean DF = getDF();
                        boolean shiftedOut = (getD() & 0x80) != 0;
                        setD((getD() << 1) | (DF ? 1 : 0));
                        setDF(shiftedOut);
                    }
                    case 0xF -> { // 7F: SMBI | D - M(R(P)) - (NOT DF) → DF, D; R(P) + 1 → R(P)
                        int result = getD() - this.systemBus.getBus().readByte(getR(getP())) - (getDF() ? 0 : 1);
                        setD(result);
                        setDF(result >= 0);
                        setR(getP(), getR(getP()) + 1);
                    }
                }
            }
            case 0x8 -> { // 8N: GLO | R(N).0 → D
                // TODO: Place RN.0 on data bus
                setD(getR0(getN()));
            }
            case 0x9 -> { // 9N: GHI | R(N).1 → D
                // TODO: Place RN.1 on data bus
                setD(getR1(getN()));
            }
            case 0xA -> { // AN: PLO | D → R(N).0
                // TODO: Place D on data bus
                setR0(getN(), getD());
            }
            case 0xB -> { // BN: PHI | D → R(N).1
                // TODO: Place D on data bus
                setR1(getN(), getD());
            }
            case 0xC -> {
                switch (getN()) {
                    case 0x0 -> { // C0: LBR | M(R(P)) → R(P). 1, M(R(P) + 1) → R(P).0
                        if (!this.s1ExecuteSecondCycle) {
                            this.s1ExecuteSecondCycle = true;
                            setB(this.systemBus.getBus().readByte(getR(getP())));
                            setR(getP(), getR(getP()) + 1);
                        } else {
                            this.s1ExecuteSecondCycle = false;
                            int lowByte = this.systemBus.getBus().readByte(getR(getP()));
                            setR1(getP(), getB());
                            setR0(getP(), lowByte);
                        }
                    }
                    case 0x1 -> { // C1: LBQ | IF Q = 1, M(R(P)) → R(P).1, M(R(P) + 1) → R(P).0, ELSE R(P) + 2 → R(P)
                        if (!this.s1ExecuteSecondCycle) {
                            this.s1ExecuteSecondCycle = true;
                            setB(this.systemBus.getBus().readByte(getR(getP())));
                            setR(getP(), getR(getP()) + 1);
                        } else {
                            this.s1ExecuteSecondCycle = false;
                            int lowByte = this.systemBus.getBus().readByte(getR(getP()));
                            if (getQ()) {
                                setR1(getP(), getB());
                                setR0(getP(), lowByte);
                            } else {
                                setR(getP(), getR(getP()) + 1);
                            }
                        }
                    }
                    case 0x2 -> { // C2: LBZ | IF D = 0, M(R(P)) → R(P).1, M(R(P) + 1) → R(P).0, ELSE R(P) + 2 → R(P)
                        if (!this.s1ExecuteSecondCycle) {
                            this.s1ExecuteSecondCycle = true;
                            setB(this.systemBus.getBus().readByte(getR(getP())));
                            setR(getP(), getR(getP()) + 1);
                        } else {
                            this.s1ExecuteSecondCycle = false;
                            int lowByte = this.systemBus.getBus().readByte(getR(getP()));
                            if (getD() == 0) {
                                setR1(getP(), getB());
                                setR0(getP(), lowByte);
                            } else {
                                setR(getP(), getR(getP()) + 1);
                            }
                        }
                    }
                    case 0x3 -> { // C3: LBDF | IF DF = 1, M(R(P)) → R(P).1, M(R(P) + 1) → R(P).0, ELSE R(P) + 2 → R(P)
                        if (!this.s1ExecuteSecondCycle) {
                            this.s1ExecuteSecondCycle = true;
                            setB(this.systemBus.getBus().readByte(getR(getP())));
                            setR(getP(), getR(getP()) + 1);
                        } else {
                            this.s1ExecuteSecondCycle = false;
                            int lowByte = this.systemBus.getBus().readByte(getR(getP()));
                            if (getDF()) {
                                setR1(getP(), getB());
                                setR0(getP(), lowByte);
                            } else {
                                setR(getP(), getR(getP()) + 1);
                            }
                        }
                    }
                    case 0x4 -> { // C4: NOP | NO OPERATION
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                    }
                    case 0x5 -> { // C5: LSNQ | IF Q = 0, R(P) + 2 → R(P), ELSE CONTINUE
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        if (!getQ()) {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x6 -> { // LSNZ | IF D Not 0, R(P) + 2 → R(P), ELSE CONTINUE
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        if (getD() != 0) {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x7 -> { // C7: LSNF | IF DF = 0, R(P) + 2 → R(P), ELSE CONTINUE
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        if (!getDF()) {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0x8 -> { // C8: NLBR | R(P) + 2 → R(P)
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0x9 -> { // C9: LBNQ | IF Q = 0, M(R(P)) → R(P).1, M(R(P) + 1) → R(P).0, ELSE R(P) + 2 → R(P)
                        if (!this.s1ExecuteSecondCycle) {
                            this.s1ExecuteSecondCycle = true;
                            setB(this.systemBus.getBus().readByte(getR(getP())));
                            setR(getP(), getR(getP()) + 1);
                        } else {
                            this.s1ExecuteSecondCycle = false;
                            int lowByte = this.systemBus.getBus().readByte(getR(getP()));
                            if (!getQ()) {
                                setR1(getP(), getB());
                                setR0(getP(), lowByte);
                            } else {
                                setR(getP(), getR(getP()) + 1);
                            }
                        }
                    }
                    case 0xA -> { // CA: LBNZ | IF D Not 0, M(R(P)) → R(P).1, M(R(P) + 1) → R(P).0, ELSE R(P) + 2 → R(P)
                        if (!this.s1ExecuteSecondCycle) {
                            this.s1ExecuteSecondCycle = true;
                            setB(this.systemBus.getBus().readByte(getR(getP())));
                            setR(getP(), getR(getP()) + 1);
                        } else {
                            this.s1ExecuteSecondCycle = false;
                            int lowByte = this.systemBus.getBus().readByte(getR(getP()));
                            if (getD() != 0) {
                                setR1(getP(), getB());
                                setR0(getP(), lowByte);
                            } else {
                                setR(getP(), getR(getP()) + 1);
                            }
                        }
                    }
                    case 0xB -> { // CB: LBNF | IF DF = 0, M(R(P)) → R(P).1, M(R(P) + 1) → R(P).0, ELSE
                        if (!this.s1ExecuteSecondCycle) {
                            this.s1ExecuteSecondCycle = true;
                            setB(this.systemBus.getBus().readByte(getR(getP())));
                            setR(getP(), getR(getP()) + 1);
                        } else {
                            this.s1ExecuteSecondCycle = false;
                            int lowByte = this.systemBus.getBus().readByte(getR(getP()));
                            if (!getDF()) {
                                setR1(getP(), getB());
                                setR0(getP(), lowByte);
                            } else {
                                setR(getP(), getR(getP()) + 1);
                            }
                        }
                    }
                    case 0xC -> { // CC: LSIE | IF IE = 1, R(P) + 2 → R(P), ELSE CONTINUE
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        if (getIE()) {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xD -> { // CD: LSQ | IF Q = 1, R(P) + 2 → R(P), ELSE CONTINUE
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        if (getQ()) {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xE -> { // CE: LSZ | IF D = 0, R(P) + 2 → R(P), ELSE CONTINUE
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        if (getD() == 0) {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                    case 0xF -> { // CF: LSDF | IF DF = 1, R(P) + 2 → R(P), ELSE CONTINUE
                        this.s1ExecuteSecondCycle = !this.s1ExecuteSecondCycle;
                        this.systemBus.getBus().readByte(getR(getP())); // Dummy read for accurate bus activity
                        if (getDF()) {
                            setR(getP(), getR(getP()) + 1);
                        }
                    }
                }
            }
            case 0xD -> { // DN: SEP | N → P
                // TODO: Place NN on the data bus
                setP(getN());
            }
            case 0xE -> { // EN: SEX | N → X
                // TODO: Place NN on the data bus
                setX(getN());
            }
            case 0xF -> {
                switch (getN()) {
                    case 0x0 -> { // F0: LDX | M(R(X)) → D
                        setD(this.systemBus.getBus().readByte(getR(getX())));
                    }
                    case 0x1 -> { // F1: OR | M(R(X)) OR D → D
                        setD(this.systemBus.getBus().readByte(getR(getX())) | getD());
                    }
                    case 0x2 -> { // F2: AND | M(R(X)) AND D → D
                        setD(this.systemBus.getBus().readByte(getR(getX())) & getD());
                    }
                    case 0x3 -> { // F3: XOR | M(R(X)) XOR D → D
                        setD(this.systemBus.getBus().readByte(getR(getX())) ^ getD());
                    }
                    case 0x4 -> { // F4: ADD | M(R(X)) + D → DF, D
                        int result = this.systemBus.getBus().readByte(getR(getX())) + getD();
                        setD(result);
                        setDF(result > 0xFF);
                    }
                    case 0x5 -> { // F5: SD | M(R(X)) - D → DF, D
                        int result = this.systemBus.getBus().readByte(getR(getX())) - getD();
                        setD(result);
                        setDF(result >= 0);
                    }
                    case 0x6 -> { // F6: SHR | SHIFT D RIGHT, LSB(D) → DF, 0 → MSB(D)
                        boolean shiftedOut = (getD() & 1) != 0;
                        setD(getD() >>> 1);
                        setDF(shiftedOut);
                    }
                    case 0x7 -> { // F7: SM | D - M(R(X)) → DF, D
                        int result = getD() - this.systemBus.getBus().readByte(getR(getX()));
                        setD(result);
                        setDF(result >= 0);
                    }
                    case 0x8 -> { // F8: LDI | M(R(P)) → D; R(P) + 1 → R(P)
                        setD(this.systemBus.getBus().readByte(getR(getP())));
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0x9 -> { // F9: ORI | M(R(P)) OR D → D; R(P) + 1 → R(P)
                        setD(this.systemBus.getBus().readByte(getR(getP())) | getD());
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0xA -> { // FA: ANI | M(R(P)) AND D → D; R(P) + 1 → R(P)
                        setD(this.systemBus.getBus().readByte(getR(getP())) & getD());
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0xB -> { // FB: XRI | M(R(P)) XOR D → D; R(P) + 1 → R(P)
                        setD(this.systemBus.getBus().readByte(getR(getP())) ^ getD());
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0xC -> { // FC: ADI | M(R(P)) + D → DF, D; R(P) + 1 → R(P)
                        int result = this.systemBus.getBus().readByte(getR(getP())) + getD();
                        setD(result);
                        setDF(result > 0xFF);
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0xD -> { // FD: SDI | M(R(P)) - D → DF, D; R(P) + 1 → R(P)
                        int result = this.systemBus.getBus().readByte(getR(getP())) - getD();
                        setD(result);
                        setDF(result >= 0);
                        setR(getP(), getR(getP()) + 1);
                    }
                    case 0xE -> { // FE: SHL | SHIFT D LEFT, MSB(D) → DF, 0 → LSB(D)
                        boolean shiftedOut = (getD() & 0x80) != 0;
                        setD(getD() << 1);
                        setDF(shiftedOut);
                    }
                    case 0xF -> { // FF: SMI | D - M(R(P)) → DF, D; R(P) + 1 → R(P)
                        int result = getD() - this.systemBus.getBus().readByte(getR(getP()));
                        setD(result);
                        setDF(result >= 0);
                        setR(getP(), getR(getP()) + 1);
                    }
                }
            }
        }
    }

    private enum MachineCycleHalf {
        EXECUTE,
        NEXT_STATE;

        private MachineCycleHalf getOpposite() {
            return switch (this) {
                case EXECUTE -> NEXT_STATE;
                case NEXT_STATE -> EXECUTE;
            };
        }

    }

    private enum Mode {
        INIT,
        LOAD,
        RESET,
        PAUSE,
        RUN,;

        private static Mode getModeForControlLines(boolean clear, boolean wait) {
            if (clear) {
                if (wait) {
                    return LOAD;
                } else {
                    return RESET;
                }
            } else {
                if (wait) {
                    return PAUSE;
                } else {
                    return RUN;
                }
            }
        }

    }

    public enum State {
        S0_FETCH,
        S1_EXECUTE,
        S2_DMA_IN,
        S2_DMA_OUT,
        S3_INTERRUPT;

        public boolean getSC0() {
            return switch (this) {
                case S0_FETCH, S2_DMA_IN, S2_DMA_OUT -> false;
                case S1_EXECUTE, S3_INTERRUPT -> true;
            };
        }

        public boolean getSC1() {
            return switch (this) {
                case S0_FETCH, S1_EXECUTE -> false;
                case S2_DMA_IN, S2_DMA_OUT, S3_INTERRUPT -> true;
            };
        }

    }

    public interface System extends Emulator {

        CDP1802 getCPU();

    }

    public interface SystemBus extends io.github.arkosammy12.jemu.core.common.SystemBus {

        boolean getCLEAR();

        boolean getWAIT();

        boolean getDMAIN();

        boolean getDMAOUT();

        boolean getINT();

        boolean getEF1();

        boolean getEF2();

        boolean getEF3();

        boolean getEF4();

        int readDMAIN(int address);

        void writeDMAOUT(int address, int value);

        int readIO(int port);

        void writeIO(int port, int value);

    }

}
