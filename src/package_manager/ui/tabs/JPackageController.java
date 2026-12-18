package package_manager.ui.tabs;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.File;
import java.io.IOException;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReference;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;
import package_manager.model.JPackageConfig;
import package_manager.services.JdkService;
import package_manager.services.ProcessRunner;
import package_manager.ui.UiChooserHelper;

public class JPackageController implements Initializable {

    @FXML private ComboBox<String> packageTypeCombo;
    @FXML private CheckBox verboseCheck;
    @FXML private CheckBox winConsoleCheck;
    @FXML private CheckBox winShortcutCheck;
    @FXML private CheckBox winMenuCheck;
    @FXML private CheckBox winDirChooserCheck;
    @FXML private TextField inputDir;
    @FXML private TextField outputDir;
    @FXML private TextField nameApp;
    @FXML private ComboBox<String> mainJarCombo;
    @FXML private TextField mainClassJpackage;
    @FXML private TextField modulePath;
    @FXML private TextField addModules;
    @FXML private TextField setIco;
    @FXML private TextField javaOptions;
    @FXML private Button detectBtn;

    private UiChooserHelper chooserHelper;
    private Supplier<String> jdkHomeSupplier;
    private JdkService jdkService;
    private ProcessRunner processRunner;
    private Runnable onChange = () -> {};
    private boolean isUpdating = false;
    
    public void init(
            UiChooserHelper chooserHelper,
            Supplier<String> jdkHomeSupplier,
            JdkService jdkService,
            ProcessRunner processRunner,
            Runnable onChange) {
        this.chooserHelper = chooserHelper;
        this.jdkHomeSupplier = jdkHomeSupplier;
        this.jdkService = jdkService;
        this.processRunner = processRunner;
        this.onChange = onChange;
    }
    

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (JdkService.IS_WINDOWS) {
            packageTypeCombo.getItems().addAll("app-image", "exe", "msi");
        } else if (JdkService.IS_MAC) {
            packageTypeCombo.getItems().addAll("app-image", "dmg", "pkg");
        } else {
            packageTypeCombo.getItems().addAll("app-image", "deb", "rpm");
        }
        packageTypeCombo.setValue("app-image");

        if (!JdkService.IS_WINDOWS) {
            winConsoleCheck.setDisable(true);
            winShortcutCheck.setDisable(true);
            winMenuCheck.setDisable(true);
            winDirChooserCheck.setDisable(true);
        }

        packageTypeCombo.valueProperty().addListener((o, a, b) -> notifyChange());
        verboseCheck.selectedProperty().addListener((o, a, b) -> notifyChange());
        winConsoleCheck.selectedProperty().addListener((o, a, b) -> notifyChange());
        winShortcutCheck.selectedProperty().addListener((o, a, b) -> notifyChange());
        winMenuCheck.selectedProperty().addListener((o, a, b) -> notifyChange());
        winDirChooserCheck.selectedProperty().addListener((o, a, b) -> notifyChange());

        inputDir.textProperty().addListener((o, a, newVal) -> {
            populateJarsFromInputDir(newVal);
            notifyChange();
        });
        outputDir.textProperty().addListener((o, a, b) -> notifyChange());
        nameApp.textProperty().addListener((o, a, b) -> notifyChange());
        mainJarCombo.valueProperty().addListener((o, a, b) -> notifyChange());
        mainJarCombo.getEditor().textProperty().addListener((o, a, b) -> notifyChange());
        mainClassJpackage.textProperty().addListener((o, a, b) -> notifyChange());
        modulePath.textProperty().addListener((o, a, b) -> notifyChange());
        addModules.textProperty().addListener((o, a, b) -> notifyChange());
        setIco.textProperty().addListener((o, a, b) -> notifyChange());
        javaOptions.textProperty().addListener((o, a, b) -> notifyChange());
    }

    public void init(UiChooserHelper chooserHelper, Runnable onChange) {
        this.chooserHelper = chooserHelper;
        this.onChange = onChange;
    }

    public JPackageConfig getConfig() {
        JPackageConfig cfg = new JPackageConfig();
        cfg.setType(packageTypeCombo.getValue());
        cfg.setVerbose(verboseCheck.isSelected());
        cfg.setWinConsole(winConsoleCheck.isSelected());
        cfg.setWinShortcut(winShortcutCheck.isSelected());
        cfg.setWinMenu(winMenuCheck.isSelected());
        cfg.setWinDirChooser(winDirChooserCheck.isSelected());
        cfg.setInputDir(inputDir.getText());
        cfg.setOutputDir(outputDir.getText());
        cfg.setAppName(nameApp.getText());

        String mainJar = mainJarCombo.getEditor().getText();
        if (mainJar == null || mainJar.isBlank()) {
            mainJar = mainJarCombo.getValue();
        }
        cfg.setMainJar(mainJar != null ? mainJar : "");
        cfg.setMainClass(mainClassJpackage.getText());
        cfg.setModulePath(modulePath.getText());
        cfg.setAddModules(addModules.getText());
        cfg.setIcon(setIco.getText());
        cfg.setJavaOptions(javaOptions.getText());
        return cfg;
    }

    public String setConfig(JPackageConfig cfg) {
        String warning = null;
        isUpdating = true;
        try {
            if (packageTypeCombo.getItems().contains(cfg.getType())) {
                packageTypeCombo.setValue(cfg.getType());
            } else {
                packageTypeCombo.setValue("app-image");
                warning = "Type '" + cfg.getType() + "' non supporté sur cet OS, remplacé par 'app-image'.";
            }
            verboseCheck.setSelected(cfg.isVerbose());
            if (JdkService.IS_WINDOWS) {
                winConsoleCheck.setSelected(cfg.isWinConsole());
                winShortcutCheck.setSelected(cfg.isWinShortcut());
                winMenuCheck.setSelected(cfg.isWinMenu());
                winDirChooserCheck.setSelected(cfg.isWinDirChooser());
            }
            inputDir.setText(cfg.getInputDir());
            outputDir.setText(cfg.getOutputDir());
            nameApp.setText(cfg.getAppName());
            mainJarCombo.setValue(cfg.getMainJar());
            mainJarCombo.getEditor().setText(cfg.getMainJar());
            mainClassJpackage.setText(cfg.getMainClass());
            modulePath.setText(cfg.getModulePath());
            addModules.setText(cfg.getAddModules());
            setIco.setText(cfg.getIcon());
            javaOptions.setText(cfg.getJavaOptions());
        } finally {
            isUpdating = false;
        }
        return warning;
    }

    public boolean validateRequired() {
        JPackageConfig cfg = getConfig();
        return !cfg.getInputDir().isBlank()
                && !cfg.getOutputDir().isBlank()
                && !cfg.getAppName().isBlank()
                && !cfg.getMainJar().isBlank();
    }
    
    @FXML
    public void detectModules() {
        JPackageConfig cfg = getConfig();
        if (cfg.getInputDir().isBlank() || cfg.getMainJar().isBlank()) {
            return;
        }

        Path jar = Paths.get(cfg.getInputDir().trim(), cfg.getMainJar().trim());
        Path jdeps = jdkService.resolveTool(jdkHomeSupplier.get(), "jdeps");

        List<String> cmd = List.of(
                jdeps != null ? jdeps.toString() : "jdeps",
                "-verbose:package",
                jar.toString()
        );

        String previousText = addModules.getText();
        detectBtn.setDisable(true);
        addModules.setEditable(false);

        // Animation "Wait... detecting" sans polluer la commande en bas (isUpdating = true)
        isUpdating = true;
        addModules.setText("Wait... detecting");
        final int[] dots = {0};
        Timeline waitAnim = new Timeline(new KeyFrame(Duration.millis(400), e -> {
            dots[0] = (dots[0] + 1) % 4;
            addModules.setText("Wait... detecting" + ".".repeat(dots[0]));
        }));
        waitAnim.setCycleCount(Animation.INDEFINITE);
        waitAnim.play();

        Set<String> detectedModules = new LinkedHashSet<>();

        processRunner.runWorkflowAsync(() -> {
            List<String> lines = new ArrayList<>();
            processRunner.runSyncAndCapture(cmd, lines);

            Set<String> missingPackages = new LinkedHashSet<>();
            for (String line : lines) {
                if (!line.contains(" -> ")) {
                    continue;
                }
                int arrowIdx = line.indexOf(" -> ");
                String left = line.substring(0, arrowIdx).trim();
                String right = line.substring(arrowIdx + 4).trim();

                if (!line.isEmpty() && !Character.isWhitespace(line.charAt(0))
                        && (left.endsWith(".jar") || left.endsWith(".class"))) {
                    if (!right.equals("not found") && !right.endsWith(".jar")) {
                        detectedModules.add(right);
                    }
                } else if (right.endsWith("not found")) {
                    String pkg = right.substring(0, right.length() - "not found".length()).trim();
                    if (!pkg.isEmpty() && !pkg.contains(" ")) {
                        missingPackages.add(pkg);
                    }
                }
            }

         // Résolution des packages JavaFX / externes via les .jmod et .jar de Module path
            if (!missingPackages.isEmpty() && !cfg.getModulePath().isBlank()) {
                Map<String, String> pkgToModule = indexModulesFromModulePath(cfg.getModulePath());
                for (String pkg : missingPackages) {
                    String mod = pkgToModule.get(pkg);
                    if (mod != null) {
                        detectedModules.add(mod);
                    }
                }
            }
        }, () -> {
            waitAnim.stop();
            detectBtn.setDisable(false);
            addModules.setEditable(true);
            isUpdating = false;
            if (!detectedModules.isEmpty()) {
                addModules.setText(String.join(",", detectedModules));
            } else {
                addModules.setText(previousText);
            }
        }, err -> {
            waitAnim.stop();
            detectBtn.setDisable(false);
            addModules.setEditable(true);
            isUpdating = false;
            addModules.setText(previousText);
        });
    }
    
    private Map<String, String> indexModulesFromModulePath(String modulePathValue) {
        Map<String, String> pkgToModule = new HashMap<>();
        String[] entries = modulePathValue.trim().split(Pattern.quote(File.pathSeparator));

        for (String raw : entries) {
            if (raw.isBlank()) continue;
            Path path = Paths.get(raw.trim());
            if (!Files.exists(path)) continue;

            // 1. Lecture des .jar modulaires / automatiques
            try {
                for (ModuleReference ref : ModuleFinder.of(path).findAll()) {
                    String modName = ref.descriptor().name();
                    for (String pkg : ref.descriptor().packages()) {
                        pkgToModule.putIfAbsent(pkg, modName);
                    }
                }
            } catch (Exception ignored) {
            }

            // 2. Lecture des fichiers .jmod (ignorés par ModuleFinder)
            if (Files.isRegularFile(path) && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jmod")) {
                readJmodPackages(path, pkgToModule);
            } else if (Files.isDirectory(path)) {
                try (Stream<Path> files = Files.list(path)) {
                    files.filter(Files::isRegularFile)
                         .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jmod"))
                         .forEach(p -> readJmodPackages(p, pkgToModule));
                } catch (IOException ignored) {
                }
            }
        }
        return pkgToModule;
    }

    private void readJmodPackages(Path jmodPath, Map<String, String> pkgToModule) {
        try (InputStream fis = new BufferedInputStream(Files.newInputStream(jmodPath))) {
            byte[] magic = fis.readNBytes(4); // En-tête JMOD : "JM\x01\x00"
            if (magic.length < 4 || magic[0] != 'J' || magic[1] != 'M') {
                return;
            }
            String modName = null;
            Set<String> pkgsFromDescriptor = Set.of();
            Set<String> pkgsFromClasses = new HashSet<>();

            try (ZipInputStream zis = new ZipInputStream(fis)) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (name.equals("classes/module-info.class")) {
                        byte[] bytes = zis.readAllBytes();
                        ModuleDescriptor desc = ModuleDescriptor.read(new ByteArrayInputStream(bytes));
                        modName = desc.name();
                        pkgsFromDescriptor = desc.packages();
                    } else if (name.startsWith("classes/") && name.endsWith(".class") && !entry.isDirectory()) {
                        String rel = name.substring("classes/".length());
                        int lastSlash = rel.lastIndexOf('/');
                        if (lastSlash > 0) {
                            pkgsFromClasses.add(rel.substring(0, lastSlash).replace('/', '.'));
                        }
                    }
                }
            }

            if (modName != null) {
                Set<String> allPkgs = !pkgsFromDescriptor.isEmpty() ? pkgsFromDescriptor : pkgsFromClasses;
                for (String pkg : allPkgs) {
                    pkgToModule.putIfAbsent(pkg, modName);
                }
            }
        } catch (IOException ignored) {
        }
    }

    @FXML
    public void searchInput() {
        chooserHelper.chooseDirectory(getWindow(), "Select Input Directory")
                .ifPresent(dir -> inputDir.setText(dir.getAbsolutePath()));
    }

    @FXML
    public void searchOutput() {
        chooserHelper.chooseDirectory(getWindow(), "Select Output Directory")
                .ifPresent(dir -> outputDir.setText(dir.getAbsolutePath()));
    }

    @FXML
    public void searchModulePath() {
        chooserHelper.chooseDirectory(getWindow(), "Select Module Path Directory")
                .ifPresent(dir -> modulePath.setText(dir.getAbsolutePath()));
    }

    @FXML
    public void addIco() {
        chooserHelper.chooseOpenFile(getWindow(), "Select Icon File",
                new FileChooser.ExtensionFilter("Icon Files (*.ico)", "*.ico"))
                .ifPresent(f -> setIco.setText(f.getAbsolutePath()));
    }

    private void populateJarsFromInputDir(String dirPath) {
        if (dirPath == null || dirPath.isBlank()) return;
        Path dir = Paths.get(dirPath.trim());
        if (!Files.isDirectory(dir)) return;

        String currentText = mainJarCombo.getEditor().getText();
        try (Stream<Path> files = Files.list(dir)) {
            List<String> jars = files
                    .filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".jar"))
                    .sorted()
                    .toList();
            mainJarCombo.getItems().setAll(jars);
            if (!jars.isEmpty() && (currentText == null || currentText.isBlank() || !jars.contains(currentText.trim()))) {
                mainJarCombo.setValue(jars.get(0));
                mainJarCombo.getEditor().setText(jars.get(0));
            }
        } catch (IOException ignored) {
        }
    }

    private void notifyChange() {
        if (!isUpdating) {
            onChange.run();
        }
    }

    private Window getWindow() {
        return inputDir.getScene() != null ? inputDir.getScene().getWindow() : null;
    }
}
