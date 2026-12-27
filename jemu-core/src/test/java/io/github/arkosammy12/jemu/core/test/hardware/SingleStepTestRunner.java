package io.github.arkosammy12.jemu.core.test.hardware;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.github.arkosammy12.jemu.core.common.SystemBus;
import org.junit.jupiter.api.DynamicTest;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.abort;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

public abstract class SingleStepTestRunner<T extends SingleStepTestCase, P extends TestProcessor<T>, B extends TestBus<T>> implements SystemBus {

    private final Gson gson = new Gson();
    private final Class<T> testClaseClass;

    protected final P testProcessor;
    protected final B testBus;

    public SingleStepTestRunner() {
        this.testClaseClass = this.getTestCaseClass();
        this.testProcessor = this.createTestProcessor();
        this.testBus = this.createTestBus();
    }

    @Override
    public B getBus() {
        return this.testBus;
    }

    protected abstract Class<T> getTestCaseClass();

    protected abstract P createTestProcessor();

    protected abstract B createTestBus();

    protected void reset() {
        this.testProcessor.reset();
        this.testBus.reset();
    }

    protected void loadTestCase(T testCase) {
        this.testProcessor.loadTestCase(testCase);
        this.testBus.loadTestCase(testCase);
    }

    protected String getJsonString(Path testFilePath) throws IOException {
        return Files.readString(testFilePath);
    }

    public final void runTestCases(Path testFilePath) throws IOException {
        List<T> testCases = this.gson.fromJson(this.getJsonString(testFilePath), TypeToken.getParameterized(List.class, this.testClaseClass).getType());
        for (T testCase : testCases) {
            this.reset();
            this.loadTestCase(testCase);
            this.runTestCase(testCase, this.testProcessor, this.testBus);
            this.compareProcessorState(testCase, this.testProcessor);
            this.compareRAMState(testCase, this.testBus);
        }
    }

    protected abstract void runTestCase(T testCase, P testProcessor, B testBus);

    protected abstract void compareProcessorState(T testCase, P testProcessor);

    protected void compareRAMState(T testCase, B testBus) {
        for (SingleStepTestCase.State.RAM.Element element : testCase.getFinalState().getRAM().getElements()) {
            int address = element.address();
            int value = element.value();
            assertEquals(value, testBus.getByte(address), this.getMessageSupplier(testCase, "RAM address $%04X (%d)".formatted(address, address)));
        }
    }

    protected String getTestName(T testCase) {
        return testCase.getName();
    }

    protected Supplier<String> getMessageSupplier(T testCase, String fieldString) {
        return () -> "Test name: %s. Field: %s".formatted(this.getTestName(testCase), fieldString);
    }

    public static Stream<DynamicTest> runSingleStepTests(String processorName, String singleStepTestDirectoryPathString, Supplier<SingleStepTestRunner<?, ?, ?>> testRunnerSupplier) {
        return runSingleStepTests(processorName, singleStepTestDirectoryPathString, testRunnerSupplier, path -> path.toString().endsWith(".json"));
    }

    @SuppressWarnings("resource")
    public static Stream<DynamicTest> runSingleStepTests(String processorName, String singleStepTestDirectoryPathString, Supplier<SingleStepTestRunner<?, ?, ?>> testRunnerSupplier, Predicate<Path> pathPredicate) {
        URL singleStepTestDirectoryUrl = SingleStepTestRunner.class.getClassLoader().getResource(singleStepTestDirectoryPathString);
        assumeFalse(singleStepTestDirectoryUrl == null, () -> "The SST directory for CPU '%s' could not be found!");

        try {
            SingleStepTestRunner<?, ?, ?> testRunner = testRunnerSupplier.get();
            return Files.list(Paths.get(singleStepTestDirectoryUrl.toURI()))
                    .filter(pathPredicate)
                    .map(testPath -> DynamicTest.dynamicTest("Processor '%s' SST file '%s'".formatted(processorName, testPath.getFileName()), () -> {
                        testRunner.runTestCases(testPath);
                    }));
        } catch (Exception e) {
            abort(() -> "Failed to run SSTs for processor '%s': ".formatted(processorName) + e);
        }

        return Stream.empty();
    }

}