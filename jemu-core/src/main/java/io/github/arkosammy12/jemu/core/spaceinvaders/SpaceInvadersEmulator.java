package io.github.arkosammy12.jemu.core.spaceinvaders;

import io.github.arkosammy12.jemu.core.common.*;
import io.github.arkosammy12.jemu.core.hardware.Intel8080;

import java.io.IOException;

public class SpaceInvadersEmulator implements Emulator, Intel8080.SystemBus {

    private static final int MASTER_CLOCK_HZ = 19_968_000;
    private static final int PIXEL_CLOCK_DIVIDER = 4;
    private static final int CPU_CLOCK_DIVIDER = 10;

    private static final int MASTER_CLOCKS_PER_FRAME = (SpaceInvadersVideoGenerator.DOTS_PER_SCANLINE * SpaceInvadersVideoGenerator.SCANLINES_PER_FRAME) * PIXEL_CLOCK_DIVIDER;
    public static final double VIDEO_FRAMERATE = (double) MASTER_CLOCK_HZ / (double) MASTER_CLOCKS_PER_FRAME;

    private final SpaceInvadersHost host;

    private final Intel8080 cpu;
    private final SpaceInvadersBus bus;
    private final SpaceInvadersVideoGenerator videoGenerator;
    private final SpaceInvadersAudioGenerator audioGenerator;
    private final SpaceInvadersController controller;

    private int cpuDividerCounter = CPU_CLOCK_DIVIDER;
    private int pixelDividerCounter = PIXEL_CLOCK_DIVIDER;

    public SpaceInvadersEmulator(SpaceInvadersHost host) {
        this.host = host;
        this.cpu = new Intel8080(this);
        this.bus = new SpaceInvadersBus(this);
        this.videoGenerator = new SpaceInvadersVideoGenerator(this);
        this.audioGenerator = new SpaceInvadersAudioGenerator(this);
        this.controller = new SpaceInvadersController(this);
    }

    @Override
    public SpaceInvadersHost getHost() {
        return this.host;
    }

    public Intel8080 getCPU() {
        return this.cpu;
    }

    @Override
    public SpaceInvadersBus getBus() {
        return this.bus;
    }

    @Override
    public SpaceInvadersVideoGenerator getVideoGenerator() {
        return this.videoGenerator;
    }

    @Override
    public SpaceInvadersAudioGenerator getAudioGenerator() {
        return this.audioGenerator;
    }

    @Override
    public SpaceInvadersController getSystemController() {
        return this.controller;
    }

    @Override
    public void executeFrame() {
        for (int i = 0; i < MASTER_CLOCKS_PER_FRAME; i++) {
            this.executeCycle();
        }
    }

    @Override
    public void executeCycle() {
        this.cpuDividerCounter--;
        if (this.cpuDividerCounter <= 0) {
            this.cpu.cycle();
            this.cpuDividerCounter = CPU_CLOCK_DIVIDER;
        }

        this.pixelDividerCounter--;
        if (this.pixelDividerCounter <= 0) {
            this.videoGenerator.cycle();
            this.pixelDividerCounter = PIXEL_CLOCK_DIVIDER;
        }
    }

    @Override
    public double getFramerate() {
        return VIDEO_FRAMERATE;
    }

    @Override
    public boolean getINT() {
        return this.videoGenerator.getINT();
    }

    @Override
    public boolean getHOLD() {
        return false;
    }

    @Override
    public boolean getREADY() {
        return false;
    }

    @Override
    public boolean getRESET() {
        return false;
    }

    @Override
    public void close() throws IOException {

    }

}