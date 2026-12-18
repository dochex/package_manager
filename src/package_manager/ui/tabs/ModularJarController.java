package package_manager.ui.tabs;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import package_manager.model.ModularJarConfig;
import package_manager.services.ModularJarService;
import package_manager.services.ProcessRunner;
import package_manager.ui.UiChooserHelper;

public class ModularJarController implements Initializable {

    @FXML private TextField jarPathField;
    @FXML private TextField jarModulePathField;
    @FXML private ComboBox<String> multiReleaseCombo;
    @FXML private TextArea moduleInfoArea;
    @FXML private Button generateBtn;
    @FXML private Button saveBtn;
    @FXML private Button compileBtn;
    @FXML private Button updateJarBtn;
    @FXML private Button autoBtn;

    private UiChooserHelper chooserHelper;
    private Supplier<String> jdkHomeSupplier;
    private ProcessRunner processRunner;
    private ModularJarService modularJarService;
    private Consumer<String> onLog;
    private Runnable onClearLog;
    private BiConsumer<Boolean, String> onBusyState;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        multiReleaseCombo.getItems().addAll("", "base", "17", "21");
        multiReleaseCombo.setValue("");
    }

    public void init(
            UiChooserHelper chooserHelper,
            Supplier<String> jdkHomeSupplier,
            ProcessRunner processRunner,
            ModularJarService modularJarService,
            Consumer<String> onLog,
            Runnable onClearLog,
            BiConsumer<Boolean, String> onBusyState) {
        this.chooserHelper = chooserHelper;
        this.jdkHomeSupplier = jdkHomeSupplier;
        this.processRunner = processRunner;
        this.modularJarService = modularJarService;
        this.onLog = onLog;
        this.onClearLog = onClearLog;
        this.onBusyState = onBusyState;
    }

    public ModularJarConfig getConfig() {
        ModularJarConfig cfg = new ModularJarConfig();
        cfg.setJarPath(jarPathField.getText() != null ? jarPathField.getText().trim() : "");
        cfg.setModulePath(jarModulePathField.getText() != null ? jarModulePathField.getText().trim() : "");
        String mr = multiReleaseCombo.getEditor().getText();
        if (mr == null || mr.isBlank()) mr = multiReleaseCombo.getValue();
        cfg.setMultiRelease(mr != null ? mr.trim() : "");
        return cfg;
    }

    public void setConfig(ModularJarConfig cfg) {
        jarPathField.setText(cfg.getJarPath());
        jarModulePathField.setText(cfg.getModulePath());
        multiReleaseCombo.setValue(cfg.getMultiRelease());
        multiReleaseCombo.getEditor().setText(cfg.getMultiRelease());
    }

    @FXML
    public void chooseJar() {
        chooserHelper.chooseOpenFile(getWindow(), "Choose JAR File",
                new FileChooser.ExtensionFilter("JAR Files (*.jar)", "*.jar"))
                .ifPresent(file -> jarPathField.setText(file.getAbsolutePath()));
    }

    @FXML
    public void browseJarModulePath() {
        chooserHelper.chooseDirectory(getWindow(), "Select Dependencies / Module Path")
                .ifPresent(dir -> jarModulePathField.setText(dir.getAbsolutePath()));
    }

    @FXML
    public void copyTheJar() {
        ModularJarConfig cfg = getConfig();
        if (cfg.getJarPath().isBlank()) {
            onLog.accept("Veuillez d'abord sélectionner un fichier JAR.");
            return;
        }
        Optional<java.nio.file.Path> backup = modularJarService.backupJar(Paths.get(cfg.getJarPath()), onLog);
        backup.ifPresent(p -> onLog.accept("Copie de sauvegarde créée : " + p));
    }

    @FXML
    public void createInfo() {
        ModularJarConfig cfg = getConfig();
        if (cfg.getJarPath().isBlank()) {
            onLog.accept("Veuillez d'abord sélectionner un fichier JAR.");
            return;
        }
        onClearLog.run();
        setBusy(true, "Génération de module-info.java...");

        processRunner.runWorkflowAsync(() -> {
            String content = modularJarService.generateModuleInfo(jdkHomeSupplier.get(), cfg, onLog);
            Platform.runLater(() -> {
                moduleInfoArea.setText(content);
                onLog.accept("Module détecté : " + modularJarService.getModuleName());
            });
        }, () -> setBusy(false, "✔ module-info.java généré"),
           err -> {
               onLog.accept("\nErreur : " + err.getMessage());
               setBusy(false, "✖ Échec génération");
           });
    }

    @FXML
    public boolean saveModuleInfo() {
        try {
            modularJarService.saveModuleInfo(moduleInfoArea.getText());
            onLog.accept("Modifications enregistrées dans : " + modularJarService.getModuleInfoPath());
            return true;
        } catch (IOException e) {
            onLog.accept("Erreur lors de la sauvegarde : " + e.getMessage());
            return false;
        }
    }

    @FXML
    public void compileCommand() {
        ModularJarConfig cfg = getConfig();
        if (!modularJarService.hasGeneratedModuleInfo() || cfg.getJarPath().isBlank()) {
            onLog.accept("Veuillez d'abord générer le module-info.java (étape 1).");
            return;
        }
        if (!saveModuleInfo()) return;

        setBusy(true, "Compilation en cours...");
        processRunner.runCommandAsync(
                modularJarService.buildJavacArgs(jdkHomeSupplier.get(), cfg),
                null, onLog,
                code -> {
                    onLog.accept(code == 0 ? "\n**** module-info.class compilé ****" : "\n**** Erreur compilation (" + code + ") ****");
                    setBusy(false, code == 0 ? "✔ Compilé" : "✖ Erreur compilation");
                },
                err -> {
                    onLog.accept("\nErreur : " + err.getMessage());
                    setBusy(false, "✖ Échec compilation");
                });
    }

    @FXML
    public void recreateJar() {
        ModularJarConfig cfg = getConfig();
        if (!modularJarService.hasCompiledModuleInfo() || cfg.getJarPath().isBlank()) {
            onLog.accept("module-info.class introuvable. Lancez d'abord l'étape 3 (Compile).");
            return;
        }
        setBusy(true, "Mise à jour du JAR...");
        processRunner.runCommandAsync(
                modularJarService.buildJarUpdateArgs(jdkHomeSupplier.get(), cfg),
                null, onLog,
                code -> {
                    onLog.accept(code == 0 ? "\n**** JAR mis à jour ****" : "\n**** Erreur JAR (" + code + ") ****");
                    setBusy(false, code == 0 ? "✔ JAR mis à jour" : "✖ Erreur JAR");
                },
                err -> {
                    onLog.accept("\nErreur : " + err.getMessage());
                    setBusy(false, "✖ Échec JAR");
                });
    }

    @FXML
    public void addModuleInfo() {
        if (getConfig().getJarPath().isBlank()) {
            chooseJar();
            if (getConfig().getJarPath().isBlank()) return;
        }
        ModularJarConfig cfg = getConfig();
        onClearLog.run();
        setBusy(true, "Modularisation automatique en cours...");

        processRunner.runWorkflowAsync(() -> {
            modularJarService.backupJar(Paths.get(cfg.getJarPath()), onLog)
                    .ifPresent(p -> Platform.runLater(() -> onLog.accept("Sauvegarde créée : " + p)));

            String content = modularJarService.generateModuleInfo(jdkHomeSupplier.get(), cfg, onLog);
            Platform.runLater(() -> {
                moduleInfoArea.setText(content);
                onLog.accept("Module détecté : " + modularJarService.getModuleName());
            });

            if (processRunner.runSync(modularJarService.buildJavacArgs(jdkHomeSupplier.get(), cfg), onLog) != 0) {
                throw new IOException("Échec de la compilation de module-info.java");
            }
            if (processRunner.runSync(modularJarService.buildJarUpdateArgs(jdkHomeSupplier.get(), cfg), onLog) != 0) {
                throw new IOException("Échec de la mise à jour du JAR");
            }
        }, () -> {
            onLog.accept("\n**** JAR modularisé avec succès : " + cfg.getJarPath() + " ****");
            setBusy(false, "✔ JAR modularisé");
        }, err -> {
            onLog.accept("\n**** Échec : " + err.getMessage() + " ****");
            setBusy(false, "✖ Échec modularisation");
        });
    }

    private void setBusy(boolean busy, String statusText) {
        generateBtn.setDisable(busy);
        saveBtn.setDisable(busy);
        compileBtn.setDisable(busy);
        updateJarBtn.setDisable(busy);
        autoBtn.setDisable(busy);
        onBusyState.accept(busy, statusText);
    }

    private Window getWindow() {
        return jarPathField.getScene() != null ? jarPathField.getScene().getWindow() : null;
    }
}