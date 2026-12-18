package package_manager.services;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.function.Consumer;

import javafx.application.Platform;
import javafx.concurrent.Task;

public class ProcessRunner {

    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Exception;
    }

    public void runCommandAsync(
            List<String> command,
            ThrowingRunnable preAction,
            Consumer<String> onLog,
            Consumer<Integer> onSuccess,
            Consumer<Throwable> onError) {

        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                if (preAction != null) {
                    preAction.run();
                }
                return runSync(command, onLog);
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        startDaemon(task);
    }

    public void runWorkflowAsync(
            ThrowingRunnable workflow,
            Runnable onSuccess,
            Consumer<Throwable> onError) {

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                workflow.run();
                return null;
            }
        };
        task.setOnSucceeded(e -> onSuccess.run());
        task.setOnFailed(e -> onError.accept(task.getException()));
        startDaemon(task);
    }

    public int runSync(List<String> command, Consumer<String> onLog) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(process.getInputStream(), Charset.defaultCharset()))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (onLog != null) {
                    String current = line;
                    Platform.runLater(() -> onLog.accept(current));
                }
            }
        }
        return process.waitFor();
    }

    public static void deleteDirectoryRecursively(Path dirToDelete) {
        if (dirToDelete == null || !Files.exists(dirToDelete)) {
            return;
        }
        try {
            Files.walkFileTree(dirToDelete, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
        }
    }
    
    public int runSyncAndCapture(List<String> command, List<String> capturedLines)
            throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(process.getInputStream(), Charset.defaultCharset()))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (capturedLines != null) {
                    capturedLines.add(line);
                }
            }
        }
        return process.waitFor();
    }

    private void startDaemon(Runnable task) {
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }
}