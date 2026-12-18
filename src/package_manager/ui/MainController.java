package package_manager.ui;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import package_manager.model.AppProfile;
import package_manager.services.CommandBuilder;
import package_manager.services.JdkService;
import package_manager.services.ModularJarService;
import package_manager.services.ProcessRunner;
import package_manager.services.ProfileService;
import package_manager.ui.tabs.HelpController;
import package_manager.ui.tabs.JLinkController;
import package_manager.ui.tabs.JPackageController;
import package_manager.ui.tabs.ModularJarController;


public class MainController implements Initializable {

    @FXML private TextField jdkHomeField;
    @FXML private Label jdkStatusLabel;
    @FXML private TabPane mainTabPane;
    @FXML private TextArea textArea;
    @FXML private TextArea console;
    @FXML private Button executeBtn;
    @FXML private ProgressIndicator progressIndicator;
    @FXML private Label statusLabel;

    // Sous-contrôleurs injectés via <fx:include> (convention : fx:id + "Controller")
    @FXML private JPackageController jpackageTabController;
    @FXML private JLinkController jlinkTabController;
    @FXML private ModularJarController modularTabController;
    @FXML private HelpController helpTabController;

    private final JdkService jdkService = new JdkService();
    private final CommandBuilder commandBuilder = new CommandBuilder();
    private final ProcessRunner processRunner = new ProcessRunner();
    private final ModularJarService modularJarService = new ModularJarService(jdkService, processRunner);
    private final ProfileService profileService = new ProfileService();
    private final UiChooserHelper chooserHelper = new UiChooserHelper();

    private File currentProfileFile;
    private boolean isLoadingProfile = false;
    
    private Timeline waitDotsTimeline;
    private boolean waitingOnDots = false;
    private int dotCount = 0;
    
    

    @Override
    public void initialize(URL location, ResourceBundle resources) {
    	Runtime.getRuntime().addShutdownHook(new Thread(() -> modularJarService.cleanup()));
        waitDotsTimeline = new Timeline(new KeyFrame(Duration.millis(800), e -> appendWaitDot()));
        waitDotsTimeline.setCycleCount(Animation.INDEFINITE);
        
        jpackageTabController.init(
                chooserHelper,
                () -> jdkHomeField.getText(),   // <--  le jdkHomeSupplier !
                jdkService,
                processRunner,
                this::rebuildCommand
        );
        jlinkTabController.init(chooserHelper, this::rebuildCommand);
        modularTabController.init(
                chooserHelper,
                jdkHomeField::getText,
                processRunner,
                modularJarService,
                this::appendLogLine,
                console::clear,
                this::setBusyState
        );

        jdkHomeField.textProperty().addListener((obs, o, n) -> {
            updateJdkStatus();
            rebuildCommand();
        });

        mainTabPane.getSelectionModel().selectedIndexProperty().addListener((obs, o, newIdx) -> {
            if (newIdx.intValue() == 0 || newIdx.intValue() == 1) {
                rebuildCommand();
            }
        });

        jdkHomeField.setText(jdkService.detectDefaultJdk());
        updateJdkStatus();
        rebuildCommand();
    }

    @FXML
    public void browseJdkHome() {
        chooserHelper.chooseDirectory(getWindow(), "Select JDK Home")
                .ifPresent(dir -> jdkHomeField.setText(dir.getAbsolutePath()));
    }

    @FXML
    public void rebuildCommand() {
        if (isLoadingProfile) {
            return;
        }
        String jdkHome = jdkHomeField.getText();
        int tab = mainTabPane.getSelectionModel().getSelectedIndex();
        List<String> args = (tab == 1)
                ? commandBuilder.buildJLink(
                        jdkService.resolveTool(jdkHome, "jlink"),
                        jdkService.resolveJmods(jdkHome),
                        jlinkTabController.getConfig())
                : commandBuilder.buildJPackage(
                        jdkService.resolveTool(jdkHome, "jpackage"),
                        jpackageTabController.getConfig());

        textArea.setText(commandBuilder.formatForDisplay(args));
    }

    @FXML
    public void execute() {
        if (!checkRequiredFields()) {
            return;
        }
        List<String> args = commandBuilder.parseCommandLine(textArea.getText());
        if (args.isEmpty()) {
            console.appendText("Aucune commande à exécuter.\n");
            return;
        }
        console.clear();
        setBusyState(true, "Exécution en cours...");

        processRunner.runCommandAsync(
                args,
                () -> prepareJlinkOutputIfNeeded(args),
                line -> this.appendLogLine(line),
                code -> {
                    console.appendText(code == 0
                            ? "\n**** Commande exécutée avec succès ****\n"
                            : "\n**** Erreur lors de l'exécution (code " + code + ") ****\n");
                    setBusyState(false, code == 0 ? "✔ Succès" : "✖ Erreur (code " + code + ")");
                },
                err -> {
                    console.appendText("\n**** Erreur critique : " + err.getMessage() + " ****\n");
                    setBusyState(false, "✖ Échec");
                }
        );
    }

    @FXML
    public void jpackageHelp() {
        Path tool = jdkService.resolveTool(jdkHomeField.getText(), "jpackage");
        console.clear();
        setBusyState(true, "Chargement aide jpackage...");
        processRunner.runCommandAsync(
                List.of(tool != null ? tool.toString() : "jpackage", "--help"),
                null,
                this::appendLogLine,
                code -> setBusyState(false, code == 0 ? "✔ Aide jpackage" : "✖ Erreur"),
                err -> setBusyState(false, "✖ Échec")
        );
    }

    @FXML
    public void jlinkHelp() {
        Path tool = jdkService.resolveTool(jdkHomeField.getText(), "jlink");
        console.clear();
        setBusyState(true, "Chargement aide jlink...");
        processRunner.runCommandAsync(
                List.of(tool != null ? tool.toString() : "jlink", "--help"),
                null,
                line -> this.appendLogLine(line), // équivalent à this::appendLogLine
                code -> setBusyState(false, code == 0 ? "✔ Aide jlink" : "✖ Erreur"),
                err -> setBusyState(false, "✖ Échec")
        );
    }

    @FXML
    public void saveProfile() {
        String appName = jpackageTabController.getConfig().getAppName();
        String suggested = (appName != null && !appName.isBlank())
                ? appName.trim().replaceAll("[^a-zA-Z0-9._-]", "_") + ".properties"
                : "package_profile.properties";

        File initialDir = currentProfileFile != null ? currentProfileFile.getParentFile() : null;
        String initialName = currentProfileFile != null ? currentProfileFile.getName() : suggested;

        chooserHelper.chooseSaveFile(getWindow(), "Save Project Profile", initialDir, initialName,
                new FileChooser.ExtensionFilter("Profile Files (*.properties)", "*.properties"))
                .ifPresent(file -> {
                    File target = file.getName().toLowerCase(Locale.ROOT).endsWith(".properties")
                            ? file
                            : new File(file.getParentFile(), file.getName() + ".properties");
                    try {
                        profileService.save(target.toPath(), collectProfile());
                        currentProfileFile = target;
                        statusLabel.setText("✔ Profil sauvegardé : " + target.getName());
                        console.appendText("Profil sauvegardé : " + target.getAbsolutePath() + "\n");
                    } catch (IOException e) {
                        statusLabel.setText("✖ Erreur sauvegarde profil");
                        console.appendText("Erreur sauvegarde profil : " + e.getMessage() + "\n");
                    }
                });
    }

    @FXML
    public void loadProfile() {
        chooserHelper.chooseOpenFile(getWindow(), "Load Project Profile",
                new FileChooser.ExtensionFilter("Profile Files (*.properties)", "*.properties"))
                .ifPresent(file -> {
                    try {
                        AppProfile profile = profileService.load(file.toPath());
                        applyProfile(profile);
                        currentProfileFile = file;
                        statusLabel.setText("✔ Profil chargé : " + file.getName());
                        console.appendText("Profil chargé : " + file.getAbsolutePath() + "\n");
                    } catch (IOException e) {
                        statusLabel.setText("✖ Erreur chargement profil");
                        console.appendText("Erreur chargement profil : " + e.getMessage() + "\n");
                    }
                });
    }

    @FXML
    public void copyCommand() {
        ClipboardContent content = new ClipboardContent();
        content.putString(textArea.getText().replaceAll("\\R+", " ").trim());
        Clipboard.getSystemClipboard().setContent(content);
        statusLabel.setText("Commande copiée");
    }

    @FXML
    public void clearConsole() {
        console.clear();
    }

    private AppProfile collectProfile() {
        AppProfile profile = new AppProfile();
        profile.setActiveTab(mainTabPane.getSelectionModel().getSelectedIndex());
        profile.setJdkHome(jdkHomeField.getText());
        profile.setJpackageConfig(jpackageTabController.getConfig());
        profile.setJlinkConfig(jlinkTabController.getConfig());
        profile.setModularJarConfig(modularTabController.getConfig());
        return profile;
    }

    private void applyProfile(AppProfile profile) {
        isLoadingProfile = true;
        try {
            if (profile.getJdkHome() != null && !profile.getJdkHome().isBlank()) {
                jdkHomeField.setText(profile.getJdkHome());
            }
            String warning = jpackageTabController.setConfig(profile.getJpackageConfig());
            if (warning != null) {
                console.appendText("⚠ " + warning + "\n");
            }
            jlinkTabController.setConfig(profile.getJlinkConfig());
            modularTabController.setConfig(profile.getModularJarConfig());

            int tab = profile.getActiveTab();
            if (tab >= 0 && tab < mainTabPane.getTabs().size()) {
                mainTabPane.getSelectionModel().select(tab);
            }
        } finally {
            isLoadingProfile = false;
            rebuildCommand();
        }
    }

    private boolean checkRequiredFields() {
        int tab = mainTabPane.getSelectionModel().getSelectedIndex();
        if (tab == 0 && !jpackageTabController.validateRequired()) {
        	var jpCfg = jpackageTabController.getConfig();
        	Path in = Paths.get(jpCfg.getInputDir().trim()).toAbsolutePath().normalize();
        	Path out = Paths.get(jpCfg.getOutputDir().trim()).toAbsolutePath().normalize();
        	if (in.equals(out)) {
        	    console.appendText("⚠ Attention : Input et Output pointent vers le même dossier. "
        	            + "Utilisez un dossier séparé pour Output afin de ne pas embarquer d'anciens builds.\n");
        	}
            statusLabel.setText("⚠ Remplissez tous les champs marqués *");
            console.appendText("⚠ Veuillez renseigner tous les champs obligatoires (*) de l'onglet jpackage.\n");
            return false;
        }
        if (tab == 1 && !jlinkTabController.validateRequired()) {
            statusLabel.setText("⚠ Remplissez tous les champs marqués *");
            console.appendText("⚠ Veuillez renseigner tous les champs obligatoires (*) de l'onglet jlink.\n");
            return false;
        }
        return true;
    }

    private void prepareJlinkOutputIfNeeded(List<String> command) throws IOException {
        if (!jlinkTabController.isOverwriteSelected() || command.isEmpty() || command.contains("--help")) {
            return;
        }
        String exe = Paths.get(command.get(0)).getFileName().toString().toLowerCase(Locale.ROOT);
        if (!exe.equals("jlink") && !exe.equals("jlink.exe")) {
            return;
        }
        int idx = command.indexOf("--output");
        if (idx < 0 || idx + 1 >= command.size()) {
            return;
        }
        Path outPath = Paths.get(command.get(idx + 1));
        if (Files.exists(outPath)) {
            if (!Files.isDirectory(outPath) || !Files.exists(outPath.resolve("release"))) {
                throw new IOException("Le dossier '" + outPath
                        + "' existe déjà mais ne contient pas de fichier 'release'. Suppression annulée par sécurité.");
            }
            ProcessRunner.deleteDirectoryRecursively(outPath);
            Platform.runLater(() -> console.appendText("Ancien runtime supprimé : " + outPath + "\n"));
        }
    }

    private void updateJdkStatus() {
        String home = jdkHomeField.getText();
        if (jdkService.isValidJdk(home)) {
            int major = jdkService.detectMajorVersion(home);
            String label = major > 0 ? "JDK " + major : "JDK";
            jdkStatusLabel.setText("✔ " + label + " valide");
            jdkStatusLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
            jlinkTabController.adaptCompressionToJdk(major);
        } else {
            jdkStatusLabel.setText("✖ jpackage introuvable");
            jdkStatusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
        }
    }

    private Window getWindow() {
        return jdkHomeField.getScene() != null ? jdkHomeField.getScene().getWindow() : null;
    }
    
    private void appendWaitDot() {
        if (dotCount >= 50) {
            console.appendText("\n");
            dotCount = 0;
            waitingOnDots = false;
        }
        console.appendText(".");
        dotCount++;
        waitingOnDots = true;
    }

    private void appendLogLine(String line) {
        if (waitingOnDots) {
            console.appendText("\n");
            waitingOnDots = false;
            dotCount = 0;
        }
        console.appendText(line + "\n");
    }

    private void setBusyState(boolean busy, String status) {
        progressIndicator.setVisible(busy);
        executeBtn.setDisable(busy);
        statusLabel.setText(status);

        if (busy) {
            dotCount = 0;
            waitingOnDots = false;
            waitDotsTimeline.playFromStart();
        } else {
            waitDotsTimeline.stop();
            if (waitingOnDots) {
                console.appendText("\n");
                waitingOnDots = false;
                dotCount = 0;
            }
        }
    }
}
