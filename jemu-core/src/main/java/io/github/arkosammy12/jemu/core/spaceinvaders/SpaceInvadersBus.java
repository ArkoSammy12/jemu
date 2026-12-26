package io.github.arkosammy12.jemu.core.spaceinvaders;

import io.github.arkosammy12.jemu.core.common.Bus;
import io.github.arkosammy12.jemu.core.exceptions.MissingROMException;
import io.github.arkosammy12.jemu.core.exceptions.ROMInitializationException;
import io.github.arkosammy12.jemu.core.hardware.Intel8080;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;

import static io.github.arkosammy12.jemu.core.util.ByteSizes.KB_1;
import static io.github.arkosammy12.jemu.core.util.ByteSizes.KB_8;

public class SpaceInvadersBus implements Bus {

    private static final int IN_INP0 = 0;
    private static final int IN_INP1 = 1;
    private static final int IN_INP2 = 2;
    private static final int IN_SHFT_IN = 3;

    private static final int OUT_SHFTAMNT = 2;
    private static final int OUT_SOUND1 = 3;
    private static final int OUT_SHFT_DATA = 4;
    private static final int OUT_SOUND2 = 5;
    private static final int OUT_WATCHDOG = 6;

    private final SpaceInvadersEmulator emulator;

    private final byte[] rom = new byte[KB_8];
    private final byte[] ram = new byte[KB_8];

    private int shiftRegister = 0x00;
    private int shiftAmount;

    public SpaceInvadersBus(SpaceInvadersEmulator emulator) {
        this.emulator = emulator;
        this.tryLoadROM(emulator.getHost().getROMHPath().orElse(null), 0x0000, "ROM H");
        this.tryLoadROM(emulator.getHost().getROMGPath().orElse(null), 0x0800, "ROM G");
        this.tryLoadROM(emulator.getHost().getROMFPath().orElse(null), 0x1000, "ROM F");
        this.tryLoadROM(emulator.getHost().getROMEPath().orElse(null), 0x1800, "ROM E");
    }

    private void tryLoadROM(@Nullable Path romPath, int offset, String romName) {
        if (romPath == null) {
            throw new MissingROMException("Missing Space Invaders %s image!".formatted(romName));
        }

        byte[] bytes;
        try {
            bytes = Files.readAllBytes(romPath);
        } catch (Exception e) {
            throw new ROMInitializationException("Failed to read Missing Space Invaders %s image!".formatted(romName), e);
        }

        if (bytes.length != 0x800) {
            throw new ROMInitializationException("Expected Space Invaders %s image to be %d bytes long, but was %d bytes instead!".formatted(romName, 0x800, bytes.length));
        }

        System.arraycopy(bytes, 0, this.rom, offset, bytes.length);
    }

    @Override
    public int readByte(int address) {
        Intel8080.MStatus mStatus = this.emulator.getCPU().getMStatus();
        if (mStatus.getINTA()) {
            return this.emulator.getVideoGenerator().getInterruptOpcode();
        } else if (mStatus.getINP()) {
            return switch (address & 0b111) {
                case IN_INP0 -> 0b00001110;
                case IN_INP1 -> this.emulator.getSystemController().readINP1() | 0b00001000;
                case IN_INP2 -> this.emulator.getSystemController().readINP2();
                case IN_SHFT_IN -> (this.shiftRegister >>> (8 - this.shiftAmount)) & 0xFF;
                default -> 0x00; // TODO: Maybe a proper open bus value?
            };
        } else {
            if (address >= 0x0000 && address <= 0x1FFF) {
                return (int) this.rom[address] & 0xFF;
            } else {
                return this.ram[address & 0x1FFF] & 0xFF;
            }
        }
    }

    @Override
    public void writeByte(int address, int value) {
        Intel8080.MStatus mStatus = this.emulator.getCPU().getMStatus();
        if (mStatus.getOUT()) {
            switch (address & 0b111) {
                case OUT_SHFTAMNT -> this.shiftAmount = value & 0b111;
                case OUT_SOUND1 -> this.emulator.getAudioGenerator().writeSound1(value);
                case OUT_SHFT_DATA -> this.shiftRegister = ((value & 0xFF) << 8) | ((this.shiftRegister >>> 8) & 0xFF);
                case OUT_SOUND2 -> this.emulator.getAudioGenerator().writeSound2(value);
                case OUT_WATCHDOG -> {}
            }
        } else {
            if (address >= 0x0000 && address <= 0x1FFF) {

            } else {
                this.writeRAM(address, value);
            }
        }
    }

    private void writeRAM(int address, int value) {
        this.ram[address & 0x1FFF] = (byte) value;
    }

    public int readVRAM(int offset) {
        return this.ram[KB_1 + offset];
    }

}