package package_manager.ui.tabs;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReference;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.function.Supplier;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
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
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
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
    @FXML private RadioButton nonModularRadio;
    @FXML private RadioButton modularRadio;
    @FXML private Button inputBrowseBtn;
    @FXML private TextField mainModuleField;
    @FXML private Label inputDirLabel;
    @FXML private Label mainJarLabel;
    @FXML private Label mainModuleLabel;
    @FXML private Label modulePathLabel;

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

        packageTypeCombo.valueProperty().addListener((o) -> notifyChange());
        verboseCheck.selectedProperty().addListener((o) -> notifyChange());
        winConsoleCheck.selectedProperty().addListener((o) -> notifyChange());
        winShortcutCheck.selectedProperty().addListener((o) -> notifyChange());
        winMenuCheck.selectedProperty().addListener((o) -> notifyChange());
        winDirChooserCheck.selectedProperty().addListener((o) -> notifyChange());

        inputDir.textProperty().addListener((o, a, newVal) -> {
            populateJarsFromInputDir(newVal);
            notifyChange();
        });
        outputDir.textProperty().addListener((o) -> notifyChange());
        nameApp.textProperty().addListener((o) -> notifyChange());
        mainJarCombo.valueProperty().addListener((o) -> notifyChange());
        mainJarCombo.getEditor().textProperty().addListener((o) -> notifyChange());
        mainClassJpackage.textProperty().addListener((o) -> notifyChange());
        modulePath.textProperty().addListener((o) -> notifyChange());
        addModules.textProperty().addListener((o) -> notifyChange());
        setIco.textProperty().addListener((o) -> notifyChange());
        javaOptions.textProperty().addListener((o) -> notifyChange());
        modularRadio.selectedProperty().addListener((o, a, isModular) -> {
            updateModeUi(isModular);
            notifyChange();
        });
        mainModuleField.textProperty().addListener((o, a, b) -> notifyChange());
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
        cfg.setModularMode(modularRadio.isSelected());
        cfg.setMainModule(mainModuleField.getText());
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
            modularRadio.setSelected(cfg.isModularMode());
            nonModularRadio.setSelected(!cfg.isModularMode());
            updateModeUi(cfg.isModularMode());
            mainModuleField.setText(cfg.getMainModule());
        } finally {
            isUpdating = false;
        }
        return warning;
    }
    
    private void updateModeUi(boolean isModular) {
        inputDir.setDisable(isModular);
        inputBrowseBtn.setDisable(isModular);
        mainJarCombo.setDisable(isModular);
        mainClassJpackage.setDisable(isModular);
        mainModuleField.setDisable(!isModular);

        inputDirLabel.setText(isModular ? "Input directory" : "Input directory *");
        mainJarLabel.setText(isModular ? "Main JAR" : "Main JAR *");
        mainModuleLabel.setText(isModular ? "Main module * (--module)" : "Main module (--module)");
        modulePathLabel.setText(isModular ? "Module path *" : "Module path");
    }
    
    public boolean validateRequired() {
        JPackageConfig cfg = getConfig();
        if (cfg.isModularMode()) {
            return !cfg.getOutputDir().isBlank()
                    && !cfg.getAppName().isBlank()
                    && !cfg.getModulePath().isBlank()
                    && !cfg.getMainModule().isBlank();
        }
        return !cfg.getInputDir().isBlank()
                && !cfg.getOutputDir().isBlank()
                && !cfg.getAppName().isBlank()
                && !cfg.getMainJar().isBlank();
    }
    
    @FXML
    public void detectModules() {
        JPackageConfig cfg = getConfig();

        // Cas 1 : Mode Modular (--module) -> lecture directe via ModuleFinder
        if (cfg.isModularMode()) {
            if (cfg.getMainModule().isBlank() || cfg.getModulePath().isBlank()) {
                return;
            }
            String modName = cfg.getMainModule().split("/")[0].trim();
            Optional<Set<String>> fromModulePath = readRequiresFromModulePath(modName, cfg.getModulePath());
            if (fromModulePath.isPresent()) {
                addModules.setText(String.join(",", fromModulePath.get()));
                return;
            }
        }

        // Cas 2 : Mode Non-modular -> vérifier d'abord si le JAR contient déjà un module-info.class
        if (cfg.getInputDir().isBlank() || cfg.getMainJar().isBlank()) {
            return;
        }
        Path jar = Paths.get(cfg.getInputDir().trim(), cfg.getMainJar().trim());
        Optional<Set<String>> fromJar = readRequiresFromJarModuleInfo(jar);
        if (fromJar.isPresent()) {
            addModules.setText(String.join(",", fromJar.get()));
            return;
        }

        // Cas 3 : JAR non modulaire -> repli sur jdeps + lecture des .jmod
        Path jdeps = jdkService.resolveTool(jdkHomeSupplier.get(), "jdeps");
        List<String> cmd = List.of(
                jdeps != null ? jdeps.toString() : "jdeps",
                "-verbose:package",
                jar.toString()
        );

        String previousText = addModules.getText();
        detectBtn.setDisable(true);
        addModules.setEditable(false);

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
                if (!line.contains(" -> ")) continue;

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
            addModules.setText(!detectedModules.isEmpty() ? String.join(",", detectedModules) : previousText);
        }, err -> {
            waitAnim.stop();
            detectBtn.setDisable(false);
            addModules.setEditable(true);
            isUpdating = false;
            addModules.setText(previousText);
        });
    }

    private Optional<Set<String>> readRequiresFromJarModuleInfo(Path jarPath) {
        if (!Files.isRegularFile(jarPath)) {
            return Optional.empty();
        }
        try (JarFile jf = new JarFile(jarPath.toFile())) {
            JarEntry entry = jf.getJarEntry("module-info.class");
            if (entry == null) {
                entry = jf.stream()
                        .filter(e -> e.getName().startsWith("META-INF/versions/")
                                  && e.getName().endsWith("/module-info.class"))
                        .findFirst()
                        .orElse(null);
            }
            if (entry == null) {
                return Optional.empty();
            }
            try (InputStream is = jf.getInputStream(entry)) {
                ModuleDescriptor desc = ModuleDescriptor.read(is);
                return Optional.of(extractRequires(desc));
            }
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private Optional<Set<String>> readRequiresFromModulePath(String moduleName, String modulePathValue) {
        String[] entries = modulePathValue.trim().split(Pattern.quote(File.pathSeparator));
        for (String raw : entries) {
            if (raw.isBlank()) continue;
            Path path = Paths.get(raw.trim());
            if (!Files.exists(path)) continue;
            try {
                for (ModuleReference ref : ModuleFinder.of(path).findAll()) {
                    if (ref.descriptor().name().equals(moduleName)) {
                        return Optional.of(extractRequires(ref.descriptor()));
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return Optional.empty();
    }

    private Set<String> extractRequires(ModuleDescriptor desc) {
        Set<String> reqs = new LinkedHashSet<>();
        for (ModuleDescriptor.Requires req : desc.requires()) {
            if (!req.modifiers().contains(ModuleDescriptor.Requires.Modifier.MANDATED)) {
                reqs.add(req.name());
            }
        }
        if (reqs.isEmpty()) {
            reqs.add("java.base");
        }
        return reqs;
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
