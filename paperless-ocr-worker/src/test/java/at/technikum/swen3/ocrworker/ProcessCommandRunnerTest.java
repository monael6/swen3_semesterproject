package at.technikum.swen3.ocrworker;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProcessCommandRunnerTest {
    private final ProcessCommandRunner runner = new ProcessCommandRunner();

    @Test
    void returnsOutputOfProgram() {
        assertEquals("hello\n", runner.run(List.of("sh", "-c", "echo hello")));
    }

    @Test
    void failsWithErrorOutputWhenProgramFails() {
        OcrException exception = assertThrows(OcrException.class,
                () -> runner.run(List.of("sh", "-c", "echo broken >&2; exit 3")));
        assertTrue(exception.getMessage().contains("exit code 3"));
        assertTrue(exception.getMessage().contains("broken"));
    }

    @Test
    void failsWhenProgramDoesNotExist() {
        assertThrows(OcrException.class, () -> runner.run(List.of("this-program-does-not-exist")));
    }
}
