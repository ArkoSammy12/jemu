package io.github.arkosammy12.jemu.core.spaceinvaders;

import io.github.arkosammy12.jemu.core.common.VideoGenerator;
import io.github.arkosammy12.jemu.core.util.ShiftRegister;

public class SpaceInvadersVideoGenerator implements VideoGenerator {

    public static final int DOTS_PER_SCANLINE = 320;
    public static final int SCANLINES_PER_FRAME = 262;

    private static final int HBLANK_BEGIN = 256;
    private static final int VBLANK_BEGIN = 224;
    private static final int MIDSCREEN_BEGIN = 96;

    private final SpaceInvadersEmulator emulator;
    private final int[] frameBuffer;

    private int scanlineNumber;
    private int dotNumber;
    private InterruptType interruptType = InterruptType.MID_SCREEN;
    private boolean interrupt;

    private final ShiftRegister shiftRegister = new ShiftRegister(8, 1);

    public SpaceInvadersVideoGenerator(SpaceInvadersEmulator emulator) {
        this.emulator = emulator;
        this.frameBuffer = new int[this.getImageWidth() * this.getImageHeight()];
    }

    @Override
    public int getImageWidth() {
        return HBLANK_BEGIN;
    }

    @Override
    public int getImageHeight() {
        return VBLANK_BEGIN;
    }

    @Override
    public DisplayOrientation getDisplayOrientation() {
        return DisplayOrientation.DEG_270;
    }

    @Override
    public int mapToRGB8(int frameBufferValue) {
        return frameBufferValue != 0 ? 0xFFFFFF : 0x000000;
    }

    public boolean getINT() {
        return this.interrupt;
    }

    public int getInterruptOpcode() {
        int opcode = this.interruptType.getOpcode();
        this.interrupt = false;
        return opcode;
    }

    public void cycle() {
        if (this.scanlineNumber < VBLANK_BEGIN && this.dotNumber < HBLANK_BEGIN) {
            if ((this.dotNumber % 8) == 0) {
                // Derive VRAM offset from dot and scanline number
                int horizontalOffset = (this.dotNumber >>> 3) & 0x1F; // Extract upper 5 bits
                int vramByte = this.emulator.getBus().readVRAM((this.scanlineNumber * 32) + horizontalOffset);
                for (int i = 7; i >= 0; i--) {
                    this.shiftRegister.set(i, (vramByte >>> i) & 1);
                }
            }

            int pixel = this.shiftRegister.shiftHead(0);
            this.frameBuffer[(this.scanlineNumber * this.getImageWidth()) + this.dotNumber] = pixel;
        }

        this.dotNumber++;
        if (this.dotNumber >= DOTS_PER_SCANLINE) {
            this.dotNumber = 0;
            this.scanlineNumber++;
            if (this.scanlineNumber >= SCANLINES_PER_FRAME) {
                this.scanlineNumber = 0;
            } else {
                switch (this.scanlineNumber) {
                    case MIDSCREEN_BEGIN -> {
                        this.interruptType = InterruptType.MID_SCREEN;
                        this.interrupt = true;
                    }
                    case VBLANK_BEGIN -> {
                        this.interruptType = InterruptType.VBLANK;
                        this.interrupt = true;
                        this.emulator.getHost().getVideoDriver().ifPresent(videoDriver -> videoDriver.outputFrame(this.frameBuffer));
                    }
                }
            }
        }
    }

    private enum InterruptType {
        MID_SCREEN(0xCF), // RST 8
        VBLANK(0xD7); // RST 10

        private final int opcode;

        InterruptType(int opcode) {
            this.opcode = opcode & 0xFF;
        }

        private int getOpcode() {
            return this.opcode;
        }

    }

}