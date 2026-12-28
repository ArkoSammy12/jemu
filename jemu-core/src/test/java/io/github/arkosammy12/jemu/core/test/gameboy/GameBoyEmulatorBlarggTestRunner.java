package io.github.arkosammy12.jemu.core.test.gameboy;

import io.github.arkosammy12.jemu.core.gameboy.DMGBus;
import io.github.arkosammy12.jemu.core.gameboy.GameBoyEmulator;
import io.github.arkosammy12.jemu.core.gameboy.GameBoyHost;
import io.github.arkosammy12.jemu.core.gameboy.cartridge.GameBoyCartridge;
import io.github.arkosammy12.jemu.core.gameboycolor.CGBBus;
import io.github.arkosammy12.jemu.core.gameboycolor.GameBoyColorEmulator;

import java.io.IOException;
import java.nio.file.Path;

import static io.github.arkosammy12.jemu.core.gameboy.DMGSerialController.SB_ADDR;
import static io.github.arkosammy12.jemu.core.gameboy.DMGSerialController.SC_ADDR;

public class GameBoyEmulatorBlarggTestRunner extends GameBoyEmulatorTestRunner {

    private final StringBuilder consoleOutput = new StringBuilder();

    public GameBoyEmulatorBlarggTestRunner(Path testROMPath, GameBoyHost.Model model) throws IOException {
        super(testROMPath, model);
    }

    private void onWrite(int address, int value) {
        switch (address) {
            case SB_ADDR -> this.consoleOutput.append((char) value);
            case SC_ADDR -> {
                if (value == 0x81) {
                    this.checkOutput(this.consoleOutput.toString());
                }
            }
            case 0xA000, 0xA001, 0xA002, 0xA003 -> {
                GameBoyCartridge cartridge = this.emulator.getCartridge();
                int exitCode = cartridge.readByte(0xA000);
                if (exitCode != 0x80 && cartridge.readByte(0xA001) == 0xDE && cartridge.readByte(0xA002) == 0xB0 && cartridge.readByte(0xA003) == 0x61) {
                    this.setTestResult(exitCode == 0x00 ? TestResult.PASSED : TestResult.FAILED);
                }
            }
        }
    }

    private void checkOutput(String output) {
        if (output.contains("Passed")) {
            this.setTestResult(TestResult.PASSED);
        } else if (output.contains("Failed")) {
            this.setTestResult(TestResult.FAILED);
        }
    }

    @Override
    protected GameBoyEmulator createDMGEmulator() {
        return new GameBoyEmulator(this) {

            @Override
            protected DMGBus<?> createBus() {
                return new DMGBus<>(this) {

                    @Override
                    public void writeByte(int address, int value) {
                        super.writeByte(address, value);
                        onWrite(address, value);
                    }

                };
            }

        };
    }

    @Override
    protected GameBoyColorEmulator createCGBEmulator() {
        return new GameBoyColorEmulator(this) {

            @Override
            protected CGBBus<?> createBus() {
                this.bus = new CGBBus<>(this) {

                    @Override
                    public void writeByte(int address, int value) {
                        super.writeByte(address, value);
                        onWrite(address, value);
                    }

                };
                return this.bus;
            }

        };
    }

}