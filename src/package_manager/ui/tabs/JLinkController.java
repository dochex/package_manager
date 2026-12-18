package package_manager.ui.tabs;

import java.net.URL;
import java.util.ResourceBundle;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import package_manager.model.JLinkConfig;
import package_manager.ui.UiChooserHelper;

public class JLinkController implements Initializable {

    @FXML private ComboBox<String> jlinkCompressCombo;
    @FXML private CheckBox jlinkStripDebugCheck;
    @FXML private CheckBox jlinkNoHeaderCheck;
    @FXML private CheckBox jlinkNoManCheck;
    @FXML private TextField jModsPath;
    @FXML private TextField addModulesDir;
    @FXML private TextField jlinkOutputDir;
    @FXML private CheckBox jlinkOverwriteCheck;
    @FXML private TextField nameApp1;
    @FXML private TextField moduleName;
    @FXML private TextField jlinkExtraModules;
    @FXML private TextField mainClass;

    private UiChooserHelper chooserHelper;
    private Runnable onChange = () -> {};
    private boolean isUpdating = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        jlinkCompressCombo.getItems().addAll("zip-9", "zip-6", "zip-0", "2", "1", "0");
        jlinkCompressCombo.setValue("zip-9");

        jlinkCompressCombo.valueProperty().addListener((o, a, b) -> notifyChange());
        jlinkStripDebugCheck.selectedProperty().addListener((o, a, b) -> notifyChange());
        jlinkNoHeaderCheck.selectedProperty().addListener((o, a, b) -> notifyChange());
        jlinkNoManCheck.selectedProperty().addListener((o, a, b) -> notifyChange());
        jModsPath.textProperty().addListener((o, a, b) -> notifyChange());
        addModulesDir.textProperty().addListener((o, a, b) -> notifyChange());
        jlinkOutputDir.textProperty().addListener((o, a, b) -> notifyChange());
        nameApp1.textProperty().addListener((o, a, b) -> notifyChange());
        moduleName.textProperty().addListener((o, a, b) -> notifyChange());
        jlinkExtraModules.textProperty().addListener((o, a, b) -> notifyChange());
        mainClass.textProperty().addListener((o, a, b) -> notifyChange());
    }

    public void init(UiChooserHelper chooserHelper, Runnable onChange) {
        this.chooserHelper = chooserHelper;
        this.onChange = onChange;
    }

    public void adaptCompressionToJdk(int majorVersion) {
        if (majorVersion <= 0) return;
        String current = jlinkCompressCombo.getValue();
        if (majorVersion < 21 && current != null && current.startsWith("zip-")) {
            jlinkCompressCombo.setValue("2");
        } else if (majorVersion >= 21 && "2".equals(current)) {
            jlinkCompressCombo.setValue("zip-9");
        }
    }

    public JLinkConfig getConfig() {
        JLinkConfig cfg = new JLinkConfig();
        cfg.setCompress(jlinkCompressCombo.getValue());
        cfg.setStripDebug(jlinkStripDebugCheck.isSelected());
        cfg.setNoHeaderFiles(jlinkNoHeaderCheck.isSelected());
        cfg.setNoManPages(jlinkNoManCheck.isSelected());
        cfg.setJmodsPath(jModsPath.getText());
        cfg.setOtherModulesDir(addModulesDir.getText());
        cfg.setOutputDir(jlinkOutputDir.getText());
        cfg.setOverwrite(jlinkOverwriteCheck.isSelected());
        cfg.setLauncherName(nameApp1.getText());
        cfg.setMainModule(moduleName.getText());
        cfg.setExtraModules(jlinkExtraModules.getText());
        cfg.setMainClass(mainClass.getText());
        return cfg;
    }

    public void setConfig(JLinkConfig cfg) {
        isUpdating = true;
        try {
            if (jlinkCompressCombo.getItems().contains(cfg.getCompress())) {
                jlinkCompressCombo.setValue(cfg.getCompress());
            }
            jlinkStripDebugCheck.setSelected(cfg.isStripDebug());
            jlinkNoHeaderCheck.setSelected(cfg.isNoHeaderFiles());
            jlinkNoManCheck.setSelected(cfg.isNoManPages());
            jModsPath.setText(cfg.getJmodsPath());
            addModulesDir.setText(cfg.getOtherModulesDir());
            jlinkOutputDir.setText(cfg.getOutputDir());
            jlinkOverwriteCheck.setSelected(cfg.isOverwrite());
            nameApp1.setText(cfg.getLauncherName());
            moduleName.setText(cfg.getMainModule());
            jlinkExtraModules.setText(cfg.getExtraModules());
            mainClass.setText(cfg.getMainClass());
        } finally {
            isUpdating = false;
        }
    }

    public boolean validateRequired() {
        JLinkConfig cfg = getConfig();
        return !cfg.getOutputDir().isBlank() && !cfg.getMainModule().isBlank();
    }

    public boolean isOverwriteSelected() {
        return jlinkOverwriteCheck.isSelected();
    }

    @FXML
    public void setJmodsPath() {
        chooserHelper.chooseDirectory(getWindow(), "Select JavaFX jmods Directory")
                .ifPresent(dir -> jModsPath.setText(dir.getAbsolutePath()));
    }

    @FXML
    public void addModulesDir() {
        chooserHelper.chooseDirectory(getWindow(), "Select Modular JARs Directory")
                .ifPresent(dir -> addModulesDir.setText(dir.getAbsolutePath()));
    }

    @FXML
    public void browseJlinkOutput() {
        chooserHelper.chooseDirectory(getWindow(), "Select jlink Output Directory")
                .ifPresent(dir -> jlinkOutputDir.setText(dir.getAbsolutePath()));
    }

    private void notifyChange() {
        if (!isUpdating) {
            onChange.run();
        }
    }

    private Window getWindow() {
        return jModsPath.getScene() != null ? jModsPath.getScene().getWindow() : null;
    }
}
