package io.github.arkosammy12.jemu.core.test.tests;

import io.github.arkosammy12.jemu.core.test.ssts.intel8080.Intel8080TestBench;
import org.junit.jupiter.api.Test;
import org.tinylog.Logger;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

public class Intel8080Test {

    @Test
    public void intel8080_ssts() {
        URL url = SM83Test.class.getClassLoader().getResource("submodules/tests/8080/v1/full/core");
        if (url == null) {
            Logger.warn("SST files for Intel 8080 CPU not found!");
            return;
        }
        try (Stream<Path> testFilePaths = Files.list(Paths.get(url.toURI()))) {
            Logger.info("Running SSTs for Intel 8080 CPU");
            testFilePaths.forEach(path -> {
                if (!path.toString().endsWith(".gz")) {
                    return;
                }
                try {
                    Intel8080TestBench testBench = new Intel8080TestBench(path);
                    testBench.runTest();
                } catch (IOException e) {
                    Logger.error("Exception running Intel 8080 SSTs: {}", e);
                }
            });
        } catch (IOException | URISyntaxException e) {
            Logger.error("Exception running Intel 8080 SSTs: {}", e);
        }
    }

}
