package io.github.arkosammy12.jemu.core.test.hardware.intel8080;

import com.google.gson.annotations.SerializedName;
import io.github.arkosammy12.jemu.core.test.hardware.SingleStepTestCase;

import java.util.List;

public class Intel8080TestState implements SingleStepTestCase.State {

    @SerializedName("regs")
    private Registers registers;

    @SerializedName("control")
    private Control control;

    @SerializedName("ram")
    private List<List<Integer>> ram;

    public Registers getRegisters() {
        return this.registers;
    }

    public Control getControl() {
        return this.control;
    }

    @Override
    public RAM getRAM() {
        return new RAM(this.ram);
    }

    public static class Registers {

        @SerializedName("a")
        private int A;

        @SerializedName("b")
        private int B;

        @SerializedName("c")
        private int C;

        @SerializedName("d")
        private int D;

        @SerializedName("e")
        private int E;

        @SerializedName("h")
        private int H;

        @SerializedName("l")
        private int L;

        @SerializedName("flags")
        private int flags;

        @SerializedName("pc")
        private int programCounter;

        @SerializedName("sp")
        private int stackPointer;

        public int getA() {
            return this.A;
        }

        public int getB() {
            return this.B;
        }

        public int getC() {
            return this.C;
        }

        public int getD() {
            return this.D;
        }

        public int getE() {
            return this.E;
        }

        public int getH() {
            return this.H;
        }

        public int getL() {
            return this.L;
        }

        public int getFlags() {
            return this.flags;
        }

        public int getPC() {
            return this.programCounter;
        }

        public int getSP() {
            return this.stackPointer;
        }

    }

    public static class Control {

        @SerializedName("inte")
        private int inte;

        @SerializedName("ei_pending")
        private int eiPending;

        @SerializedName("halted")
        private int halted;

        public boolean getINTE() {
            return this.inte != 0;
        }

        public boolean getEIPending() {
            return this.eiPending != 0;
        }

        public boolean getHalted() {
            return this.halted != 0;
        }

    }

}
