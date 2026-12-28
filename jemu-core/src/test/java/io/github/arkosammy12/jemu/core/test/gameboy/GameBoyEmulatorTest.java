package io.github.arkosammy12.jemu.core.test.gameboy;

import io.github.arkosammy12.jemu.core.gameboy.GameBoyHost;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;

public class GameBoyEmulatorTest {

    public static final String EXPECTED_FAILURES_DIRECTORY = "gameboy";

    @TestFactory
    public Stream<DynamicTest> blarggTestROMs() {
        return GameBoyEmulatorTestRunner.runTestRoms("Blargg", "submodules/tests/gb-test-roms", "blargg-expected-failures.txt", GameBoyEmulatorBlarggTestRunner::new, path -> {
            String pathString = path.toString();
            if (pathString.contains("cgb_sound")) {
                return Set.of(GameBoyHost.Model.CGB);
            }
            if (pathString.contains("dmg_sound")) {
                return Set.of(GameBoyHost.Model.DMG);
            }
            return Set.of(GameBoyHost.Model.DMG, GameBoyHost.Model.CGB);
        });
    }

    @TestFactory
    public Stream<DynamicTest> mooneyeTestROMs() {
        return GameBoyEmulatorTestRunner.runTestRoms("Mooneye", "gameboy/mts-20260714-0944-31510e1/acceptance", "mooneye-expected-failures.txt", GameBoyEmulatorMooneyeTestRunner::new, path -> {
            String fileName = path.getFileName().toString();
            fileName = fileName.substring(0, fileName.length() - ".gb".length());
            int dashIndex = fileName.indexOf('-');
            if (dashIndex < 0) {
                return EnumSet.allOf(GameBoyHost.Model.class);
            }

            String suffix = fileName.substring(dashIndex + 1);
            Set<GameBoyHost.Model> models = EnumSet.noneOf(GameBoyHost.Model.class);
            if (suffix.chars().allMatch(Character::isUpperCase)) {
                if (suffix.indexOf('G') >= 0) {
                    models.add(GameBoyHost.Model.DMG);
                }
                if (suffix.indexOf('C') >= 0) {
                    models.add(GameBoyHost.Model.CGB);
                }
            } else if (suffix.startsWith("dmg") && !suffix.equals("dmg0")) {
                models.add(GameBoyHost.Model.DMG);
            } else if (suffix.startsWith("cgb") && !suffix.equals("cgb0")) {
                models.add(GameBoyHost.Model.CGB);
            }

            return Set.copyOf(models);
        });
    }

}