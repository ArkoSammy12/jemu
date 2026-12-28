package io.github.arkosammy12.jemu.core.test.gameboy;

import io.github.arkosammy12.jemu.core.drivers.AudioDriver;
import io.github.arkosammy12.jemu.core.drivers.VideoDriver;
import io.github.arkosammy12.jemu.core.gameboy.GameBoyEmulator;
import io.github.arkosammy12.jemu.core.gameboy.GameBoyHost;
import io.github.arkosammy12.jemu.core.gameboycolor.GameBoyColorEmulator;
import org.junit.jupiter.api.DynamicTest;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.abort;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

public abstract class GameBoyEmulatorTestRunner implements GameBoyHost {

    private final Path testROMPath;
    private final byte[] rom;
    private final GameBoyHost.Model model;
    protected final GameBoyEmulator emulator;

    private TestResult testResult;

    public GameBoyEmulatorTestRunner(Path testROMPath, GameBoyHost.Model model) throws IOException {
        this.testROMPath = testROMPath;
        this.rom = Files.readAllBytes(testROMPath);
        this.model = model;

        this.emulator = switch (model) {
            case DMG -> this.createDMGEmulator();
            case CGB -> this.createCGBEmulator();
        };

    }

    @Override
    public boolean useBuiltInBootROM() {
        return true;
    }

    @Override
    public int getRGB8ForDMGPaletteIndex(int paletteIndex) {
        return 0;
    }

    @Override
    public Optional<Path> getBootROMPath() {
        return Optional.empty();
    }

    @Override
    public Optional<Path> getSaveDataDirectory() {
        return Optional.empty();
    }

    @Override
    public Optional<byte[]> getROM() {
        return Optional.of(this.rom);
    }

    @Override
    public Optional<Path> getROMPath() {
        return Optional.of(this.testROMPath);
    }

    @Override
    public String getSystemName() {
        return switch (this.model) {
            case DMG -> "GameBoy";
            case CGB -> "GameBoy Color";
        };
    }

    @Override
    public Optional<String> getProgramTitle() {
        return Optional.of(this.testROMPath.getFileName().toString());
    }

    @Override
    public Optional<? extends VideoDriver> getVideoDriver() {
        return Optional.empty();
    }

    @Override
    public Optional<? extends AudioDriver> getAudioDriver() {
        return Optional.empty();
    }

    protected GameBoyEmulator createDMGEmulator() {
        return new GameBoyEmulator(this);
    }

    protected GameBoyColorEmulator createCGBEmulator() {
        return new GameBoyColorEmulator(this);
    }

    protected void setTestResult(TestResult testResult) {
        if (this.testResult == null && testResult != null) {
            this.testResult = testResult;
        }
    }

    public TestResult runTest(int timeoutFrames) {
        if (timeoutFrames < 1) {
            throw new IllegalArgumentException("Timeout frames cannot be less than 1!");
        }

        for (int frame = 0; frame < timeoutFrames; frame++) {
            for (int mCycle = 0; mCycle < GameBoyEmulator.M_CYCLES_PER_FRAME; mCycle++) {
                this.emulator.executeCycle();
                this.onCycle();
                if (this.testResult != null) {
                    return this.testResult;
                }
            }
            this.onFrame();
            if (this.testResult != null) {
                return this.testResult;
            }
        }

        return TestResult.TIMED_OUT;


    }

    protected void onCycle() {

    }

    protected void onFrame() {

    }

    public enum TestResult {
        PASSED,
        FAILED,
        TIMED_OUT
    }

    public static Stream<DynamicTest> runTestRoms(String testSuiteName, String testSuiteDirectoryPathString, String expectedFailuresPathString, Supplier testRunnerSupplier) {
        return runTestRoms(testSuiteName, testSuiteDirectoryPathString, expectedFailuresPathString, testRunnerSupplier, path -> {
            if (path.toString().endsWith(".gb")) {
                return Set.of(Model.DMG, Model.CGB);
            } else {
                return Set.of();
            }
        });
    }

    @SuppressWarnings("resource")
    public static Stream<DynamicTest> runTestRoms(String testSuiteName, String testSuiteDirectoryPathString, String expectedFailuresName, Supplier testRunnerSupplier, Function<Path, Set<GameBoyHost.Model>> pathPredicate) {
        ClassLoader classLoader = GameBoyEmulatorTestRunner.class.getClassLoader();
        URL testSuiteDirectoryUrl = classLoader.getResource(testSuiteDirectoryPathString);
        assumeFalse(testSuiteDirectoryUrl == null, () -> "The '%s' GameBoy test suite directory could not be found!".formatted(testSuiteName));

        URL expectedFailuresDirectoryUrl = classLoader.getResource(GameBoyEmulatorTest.EXPECTED_FAILURES_DIRECTORY);
        assumeFalse(expectedFailuresDirectoryUrl == null, () -> "The '%s' Gameboy test suite expected failures directory could not be found!".formatted(testSuiteName));

        try {
            Set<String> expectedFailures = Files.readAllLines(Paths.get(expectedFailuresDirectoryUrl.toURI()).resolve(expectedFailuresName))
                    .stream()
                    .map(String::trim)
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .collect(Collectors.toUnmodifiableSet());

            return Files.walk(Paths.get(testSuiteDirectoryUrl.toURI())).filter(path -> path.toString().endsWith(".gb")).map(path -> DynamicTest.dynamicTest("GameBoy test suite '%s' test '%s".formatted(testSuiteName, path.getFileName().toString()), () -> {
                for (GameBoyHost.Model model : pathPredicate.apply(path)) {
                    GameBoyEmulatorTestRunner testRunner = testRunnerSupplier.get(path, model);
                    TestResult testResult = testRunner.runTest(60 * 60);
                    boolean expectedToFail = expectedFailures.contains(path.getFileName().toString());
                    switch (testResult) {
                        case PASSED -> {
                            if (expectedToFail) {
                                fail("Passed test '%s', but it was expected to fail! Please remove from '%s'".formatted(path.getFileName().toString(), expectedFailuresName));
                            }
                        }
                        case FAILED -> {
                            if (!expectedToFail) {
                                fail("Failed test '%s'!".formatted(path.getFileName().toString()));
                            }
                        }
                        case TIMED_OUT -> {
                            if (!expectedToFail) {
                                fail("Test '%s' timed out!".formatted(path.getFileName().toString()));
                            }
                        }
                    }
                }
            }));
        } catch (Exception e) {
            abort(() -> "Failed to run GameBoy test suite '%s': ".formatted(testSuiteName) + e);
        }

        return Stream.empty();

    }

    public interface Supplier {

        GameBoyEmulatorTestRunner get(Path path, GameBoyHost.Model model) throws Exception;

    }

}