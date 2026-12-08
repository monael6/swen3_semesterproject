package at.technikum.swen3.ocrworker;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class ProcessCommandRunner implements CommandRunner {
    private static final long TIMEOUT_MINUTES = 5;

    @Override
    public String run(List<String> command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(false).start();
            // Read the output first, otherwise a full output buffer can block the process.
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String errors = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new OcrException(command.getFirst() + " did not finish in time", null);
            }
            if (process.exitValue() != 0) {
                throw new OcrException(command.getFirst() + " failed with exit code "
                        + process.exitValue() + ": " + errors.strip(), null);
            }
            return output;
        } catch (IOException exception) {
            throw new OcrException("Could not start " + command.getFirst(), exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new OcrException(command.getFirst() + " was interrupted", exception);
        }
    }
}
