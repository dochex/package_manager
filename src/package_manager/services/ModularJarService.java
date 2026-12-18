package package_manager.services;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import javafx.application.Platform;
import package_manager.model.ModularJarConfig;

public class ModularJarService {

    private final JdkService jdkService;
    private final ProcessRunner processRunner;

    private Path workDir;
    private Path moduleInfoPath;
    private String moduleName;

    public ModularJarService(JdkService jdkService, ProcessRunner processRunner) {
        this.jdkService = jdkService;
        this.processRunner = processRunner;
    }

    public boolean hasGeneratedModuleInfo() {
        return moduleInfoPath != null && moduleName != null && !moduleName.isBlank();
    }

    public boolean hasCompiledModuleInfo() {
        return moduleInfoPath != null && Files.exists(moduleInfoPath.getParent().resolve("module-info.class"));
    }

    public String getModuleName() {
        return moduleName;
    }

    public Path getModuleInfoPath() {
        return moduleInfoPath;
    }

    public Optional<Path> backupJar(Path source, Consumer<String> onLog) {
        String fileName = source.getFileName().toString();
        String backupName = fileName.replaceFirst("(?i)\\.jar$", "_copy.jar");
        Path target = source.resolveSibling(backupName);
        try {
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return Optional.of(target);
        } catch (IOException e) {
            if (onLog != null) {
                Platform.runLater(() -> onLog.accept("Erreur lors de la copie : " + e.getMessage()));
            }
            return Optional.empty();
        }
    }

    public String generateModuleInfo(String jdkHome, ModularJarConfig cfg, Consumer<String> onLog)
            throws IOException, InterruptedException {

        inspectTargetJar(Paths.get(cfg.getJarPath()), onLog);
        cleanup();
        workDir = Files.createTempDirectory("pkgmgr_mod_");

        Path jdeps = jdkService.resolveTool(jdkHome, "jdeps");
        List<String> cmd = new ArrayList<>();
        cmd.add(jdeps != null ? jdeps.toString() : "jdeps");
        cmd.add("--ignore-missing-deps");

        if (cfg.getMultiRelease() != null && !cfg.getMultiRelease().isBlank()) {
            cmd.add("--multi-release");
            cmd.add(cfg.getMultiRelease().trim());
        }
        if (cfg.getModulePath() != null && !cfg.getModulePath().isBlank()) {
            cmd.add("--module-path");
            cmd.add(cfg.getModulePath().trim());
        }
        cmd.add("--generate-module-info");
        cmd.add(workDir.toString());
        cmd.add(cfg.getJarPath());

        int exitCode = processRunner.runSync(cmd, onLog);
        if (exitCode != 0) {
            throw new IOException("jdeps a échoué (code " + exitCode + ")");
        }

        try (Stream<Path> walk = Files.walk(workDir, 3)) {
            moduleInfoPath = walk
                    .filter(p -> p.getFileName().toString().equals("module-info.java"))
                    .findFirst()
                    .orElseThrow(() -> new IOException("module-info.java non généré par jdeps."));
        }
        moduleName = moduleInfoPath.getParent().getFileName().toString();
        return Files.readString(moduleInfoPath, StandardCharsets.UTF_8);
    }

    public void saveModuleInfo(String content) throws IOException {
        if (moduleInfoPath == null) {
            throw new IOException("Aucun module-info.java généré.");
        }
        Files.writeString(moduleInfoPath, content, StandardCharsets.UTF_8);
    }

    public List<String> buildJavacArgs(String jdkHome, ModularJarConfig cfg) {
        Path javac = jdkService.resolveTool(jdkHome, "javac");
        List<String> cmd = new ArrayList<>();
        cmd.add(javac != null ? javac.toString() : "javac");
        if (cfg.getModulePath() != null && !cfg.getModulePath().isBlank()) {
            cmd.add("--module-path");
            cmd.add(cfg.getModulePath().trim());
        }
        cmd.add("--patch-module");
        cmd.add(moduleName + "=" + cfg.getJarPath());
        cmd.add("-d");
        cmd.add(moduleInfoPath.getParent().toString());
        cmd.add(moduleInfoPath.toString());
        return cmd;
    }

    public List<String> buildJarUpdateArgs(String jdkHome, ModularJarConfig cfg) {
        Path jar = jdkService.resolveTool(jdkHome, "jar");
        return List.of(
                jar != null ? jar.toString() : "jar",
                "uf", cfg.getJarPath(),
                "-C", moduleInfoPath.getParent().toString(),
                "module-info.class"
        );
    }

    private void inspectTargetJar(Path jarFilePath, Consumer<String> onLog) throws IOException {
        try (JarFile jf = new JarFile(jarFilePath.toFile())) {
            boolean alreadyModular = jf.stream().anyMatch(e ->
                    e.getName().equals("module-info.class")
                    || (e.getName().startsWith("META-INF/versions/") && e.getName().endsWith("/module-info.class")));
            if (alreadyModular) {
                throw new IOException("Ce JAR contient déjà un module-info.class (il est déjà modulaire).");
            }
            boolean isSigned = jf.stream().anyMatch(e ->
                    e.getName().startsWith("META-INF/")
                    && (e.getName().endsWith(".SF") || e.getName().endsWith(".RSA") || e.getName().endsWith(".DSA")));
            if (isSigned && onLog != null) {
                Platform.runLater(() -> onLog.accept(
                        "⚠ ATTENTION : Ce JAR est signé numériquement. Y injecter module-info.class invalidera sa signature."));
            }
        }
    }

    public void cleanup() {
        ProcessRunner.deleteDirectoryRecursively(workDir);
    }
}
