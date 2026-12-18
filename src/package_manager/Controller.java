package package_manager;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Stream;
import java.util.LinkedHashSet;
import java.util.Set;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.geometry.Insets;
import javafx.scene.paint.Color;
import jfx.incubator.scene.control.richtext.RichTextArea;
import jfx.incubator.scene.control.richtext.model.SimpleViewOnlyStyledModel;
import jfx.incubator.scene.control.richtext.model.StyleAttributeMap;

import java.util.jar.JarFile;
import java.io.Reader;
import java.io.Writer;
import java.util.Properties;

public class Controller implements Initializable {

	private static final String OS_NAME = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
	private static final boolean IS_WINDOWS = OS_NAME.contains("win");
	private static final boolean IS_MAC = OS_NAME.contains("mac");

	private static final Set<String> VALUE_FLAGS = Set.of("--type", "--input", "--dest", "--name", "--main-jar",
			"--main-class", "--module-path", "--add-modules", "--icon", "--java-options", "--launcher", "--output");

	// --- Barre JDK globale ---
	@FXML
	private TextField jdkHomeField;
	@FXML
	private Label jdkStatusLabel;

	// --- Onglets ---
	@FXML
	private TabPane mainTabPane;

	// --- Onglet jpackage ---
	@FXML
	private ComboBox<String> packageTypeCombo;
	@FXML
	private CheckBox verboseCheck;
	@FXML
	private CheckBox winConsoleCheck;
	@FXML
	private CheckBox winShortcutCheck;
	@FXML
	private CheckBox winMenuCheck;
	@FXML
	private CheckBox winDirChooserCheck;
	@FXML
	private TextField inputDir;
	@FXML
	private TextField outputDir;
	@FXML
	private TextField nameApp;
	@FXML
	private ComboBox<String> mainJarCombo;
	@FXML
	private TextField modulePath;
	@FXML
	private TextField addModules;
	@FXML
	private TextField setIco;
	@FXML
	private TextField javaOptions;

	// --- Onglet jlink ---
	@FXML
	private ComboBox<String> jlinkCompressCombo;
	@FXML
	private CheckBox jlinkStripDebugCheck;
	@FXML
	private CheckBox jlinkNoHeaderCheck;
	@FXML
	private CheckBox jlinkNoManCheck;
	@FXML
	private TextField jModsPath;
	@FXML
	private TextField addModulesDir;
	@FXML
	private TextField jlinkOutputDir;
	@FXML
	private TextField nameApp1;
	@FXML
	private TextField moduleName;
	@FXML
	private TextField mainClass;

	// --- Onglet Jar to Modular Jar ---
	@FXML
	private TextField jarPathField;
	@FXML
	private TextArea moduleInfoArea;

	// --- Onglet Guide ---
	@FXML
	private RichTextArea howToArea;

	// --- Zone Commande & Console ---
	@FXML
	private TextArea textArea;
	@FXML
	private TextArea console;
	@FXML
	private Button executeBtn;
	@FXML
	private ProgressIndicator progressIndicator;
	@FXML
	private Label statusLabel;

	@FXML
	private TextField mainClassJpackage;
	@FXML
	private TextField jlinkExtraModules;
	@FXML
	private CheckBox jlinkOverwriteCheck;
	@FXML
	private TextField jarModulePathField;
	@FXML
	private ComboBox<String> multiReleaseCombo;

	// --- État interne ---
	private File lastDirectory;
	private String jarPath;
	private Path currentModuleWorkDir;
	private Path currentModuleInfoPath;
	private String currentModuleName;
	private File currentProfileFile;
	private boolean isLoadingProfile = false;

	@Override
	public void initialize(URL location, ResourceBundle resources) {
		Runtime.getRuntime().addShutdownHook(new Thread(this::cleanupModuleWorkDir));
		loadHelpFile();
		initControls();
		initListeners();
		detectDefaultJdk();
		rebuildCommand();
	}

	private void loadHelpFile() {
		howToArea.setEditable(false);
		howToArea.setContentPadding(new Insets(16, 22, 16, 22));

		SimpleViewOnlyStyledModel model = new SimpleViewOnlyStyledModel();

		StyleAttributeMap titleStyle = StyleAttributeMap.builder().setBold(true).setFontSize(20)
				.setTextColor(Color.web("#1e3a8a")).build();
		StyleAttributeMap titlePara = StyleAttributeMap.builder().setSpaceBelow(10).build();

		StyleAttributeMap h2Style = StyleAttributeMap.builder().setBold(true).setFontSize(15)
				.setTextColor(Color.web("#2563eb")).build();
		StyleAttributeMap h2Para = StyleAttributeMap.builder().setSpaceAbove(12).setSpaceBelow(4).build();

		StyleAttributeMap h3Style = StyleAttributeMap.builder().setBold(true).setFontSize(13.5)
				.setTextColor(Color.web("#334155")).build();
		StyleAttributeMap h3Para = StyleAttributeMap.builder().setSpaceAbove(6).setSpaceBelow(2).build();

		StyleAttributeMap bodyStyle = StyleAttributeMap.builder().setFontSize(13).setTextColor(Color.web("#1e293b"))
				.build();
		StyleAttributeMap boldStyle = StyleAttributeMap.builder().setBold(true).setFontSize(13)
				.setTextColor(Color.web("#0f172a")).build();
		StyleAttributeMap codeStyle = StyleAttributeMap.builder().setFontFamily("Consolas").setFontSize(12.5)
				.setTextColor(Color.web("#b45309")).build();

		StyleAttributeMap listPara = StyleAttributeMap.builder().setSpaceLeft(16).setSpaceBelow(3).build();

		StyleAttributeMap notePara = StyleAttributeMap.builder().setBackground(Color.web("#dbeafe", 0.55))
				.setSpaceAbove(4).setSpaceBelow(6).setSpaceLeft(10).build();
		StyleAttributeMap noteStyle = StyleAttributeMap.builder().setFontSize(13).setTextColor(Color.web("#1e3a8a"))
				.build();

		try (InputStream inputStream = getClass().getResourceAsStream("explications.txt")) {
			if (inputStream == null) {
				model.addSegment("Fichier explications.txt introuvable.", bodyStyle);
				howToArea.setModel(model);
				return;
			}
			try (BufferedReader in = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
				String line;
				while ((line = in.readLine()) != null) {
					if (line.isBlank()) {
						model.nl();
						continue;
					}
					if (line.startsWith("# ")) {
						model.setParagraphAttributes(titlePara);
						model.addSegment(line.substring(2), titleStyle);
					} else if (line.startsWith("## ")) {
						model.setParagraphAttributes(h2Para);
						model.addSegment(line.substring(3), h2Style);
					} else if (line.startsWith("### ")) {
						model.setParagraphAttributes(h3Para);
						model.addSegment(line.substring(4), h3Style);
					} else if (line.startsWith("> ")) {
						model.setParagraphAttributes(notePara);
						appendFormattedSegments(model, line.substring(2), noteStyle, boldStyle, codeStyle);
					} else if (line.startsWith("- ")) {
						model.setParagraphAttributes(listPara);
						model.addSegment("• ", boldStyle);
						appendFormattedSegments(model, line.substring(2), bodyStyle, boldStyle, codeStyle);
					} else {
						appendFormattedSegments(model, line, bodyStyle, boldStyle, codeStyle);
					}
					model.nl();
				}
			}
		} catch (IOException e) {
			model.addSegment("Erreur lors du chargement de l'aide : " + e.getMessage(), bodyStyle);
		}

		howToArea.setModel(model);
	}

	private void appendFormattedSegments(SimpleViewOnlyStyledModel model, String text, StyleAttributeMap baseStyle,
			StyleAttributeMap boldStyle, StyleAttributeMap codeStyle) {
		int i = 0;
		StringBuilder buffer = new StringBuilder();

		while (i < text.length()) {
			if (text.charAt(i) == '`') {
				int end = text.indexOf('`', i + 1);
				if (end > i) {
					if (!buffer.isEmpty()) {
						model.addSegment(buffer.toString(), baseStyle);
						buffer.setLength(0);
					}
					model.addSegment(text.substring(i + 1, end), codeStyle);
					i = end + 1;
					continue;
				}
			} else if (text.startsWith("**", i)) {
				int end = text.indexOf("**", i + 2);
				if (end > i) {
					if (!buffer.isEmpty()) {
						model.addSegment(buffer.toString(), baseStyle);
						buffer.setLength(0);
					}
					model.addSegment(text.substring(i + 2, end), boldStyle);
					i = end + 2;
					continue;
				}
			}
			buffer.append(text.charAt(i));
			i++;
		}
		if (!buffer.isEmpty()) {
			model.addSegment(buffer.toString(), baseStyle);
		}
	}

	private void initControls() {
		if (IS_WINDOWS) {
			packageTypeCombo.getItems().addAll("app-image", "exe", "msi");
		} else if (IS_MAC) {
			packageTypeCombo.getItems().addAll("app-image", "dmg", "pkg");
		} else {
			packageTypeCombo.getItems().addAll("app-image", "deb", "rpm");
		}
		packageTypeCombo.setValue("app-image");

		jlinkCompressCombo.getItems().addAll("zip-9", "zip-6", "zip-0", "2", "1", "0");
		jlinkCompressCombo.setValue("zip-9");

		multiReleaseCombo.getItems().addAll("", "base", "17", "21");
		multiReleaseCombo.setValue("");

		if (!IS_WINDOWS) {
			winConsoleCheck.setDisable(true);
			winShortcutCheck.setDisable(true);
			winMenuCheck.setDisable(true);
			winDirChooserCheck.setDisable(true);
		}
	}

	private void initListeners() {
		// Mise à jour du statut JDK
		jdkHomeField.textProperty().addListener((obs, oldV, newV) -> {
			updateJdkStatus();
			rebuildCommand();
		});

		// Changement d'onglet -> régénérer la commande si onglet jpackage (0) ou jlink
		// (1)
		mainTabPane.getSelectionModel().selectedIndexProperty().addListener((obs, oldIdx, newIdx) -> {
			if (newIdx.intValue() == 0 || newIdx.intValue() == 1) {
				rebuildCommand();
			}
		});

		// Listeners jpackage
		packageTypeCombo.valueProperty().addListener((obs, o, n) -> rebuildCommand());
		verboseCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());
		winConsoleCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());
		winShortcutCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());
		winMenuCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());
		winDirChooserCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());

		inputDir.textProperty().addListener((obs, o, newVal) -> {
			populateJarsFromInputDir(newVal);
			rebuildCommand();
		});
		outputDir.textProperty().addListener((obs, o, n) -> rebuildCommand());
		nameApp.textProperty().addListener((obs, o, n) -> rebuildCommand());
		mainJarCombo.valueProperty().addListener((obs, o, n) -> rebuildCommand());
		mainJarCombo.getEditor().textProperty().addListener((obs, o, n) -> rebuildCommand());
		modulePath.textProperty().addListener((obs, o, n) -> rebuildCommand());
		addModules.textProperty().addListener((obs, o, n) -> rebuildCommand());
		setIco.textProperty().addListener((obs, o, n) -> rebuildCommand());
		javaOptions.textProperty().addListener((obs, o, n) -> rebuildCommand());

		// Listeners jlink
		jlinkCompressCombo.valueProperty().addListener((obs, o, n) -> rebuildCommand());
		jlinkStripDebugCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());
		jlinkNoHeaderCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());
		jlinkNoManCheck.selectedProperty().addListener((obs, o, n) -> rebuildCommand());
		jModsPath.textProperty().addListener((obs, o, n) -> rebuildCommand());
		addModulesDir.textProperty().addListener((obs, o, n) -> rebuildCommand());
		jlinkOutputDir.textProperty().addListener((obs, o, n) -> rebuildCommand());
		nameApp1.textProperty().addListener((obs, o, n) -> rebuildCommand());
		moduleName.textProperty().addListener((obs, o, n) -> rebuildCommand());
		mainClass.textProperty().addListener((obs, o, n) -> rebuildCommand());

		mainClassJpackage.textProperty().addListener((obs, o, n) -> rebuildCommand());
		jlinkExtraModules.textProperty().addListener((obs, o, n) -> rebuildCommand());
	}

	private void detectDefaultJdk() {
		String envJavaHome = System.getenv("JAVA_HOME");
		String sysJavaHome = System.getProperty("java.home");
		if (envJavaHome != null && !envJavaHome.isBlank() && Files.isDirectory(Paths.get(envJavaHome))) {
			jdkHomeField.setText(envJavaHome);
		} else if (sysJavaHome != null && !sysJavaHome.isBlank()) {
			jdkHomeField.setText(sysJavaHome);
		}
		updateJdkStatus();
	}

	private void updateJdkStatus() {
		Path jpackagePath = resolveJdkTool("jpackage");
		if (jpackagePath != null && Files.isExecutable(jpackagePath)) {
			int major = detectJdkMajorVersion(jdkHomeField.getText());
			String verLabel = major > 0 ? "JDK " + major : "JDK";
			jdkStatusLabel.setText("✔ " + verLabel + " valide");
			jdkStatusLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");

			// Adapte automatiquement l'option --compress de jlink selon la version du JDK
			if (major > 0 && major < 21 && jlinkCompressCombo.getValue() != null
					&& jlinkCompressCombo.getValue().startsWith("zip-")) {
				jlinkCompressCombo.setValue("2");
			} else if (major >= 21 && "2".equals(jlinkCompressCombo.getValue())) {
				jlinkCompressCombo.setValue("zip-9");
			}
		} else {
			jdkStatusLabel.setText("✖ jpackage introuvable");
			jdkStatusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
		}
	}

	private int detectJdkMajorVersion(String jdkHome) {
		if (!isNotBlank(jdkHome))
			return -1;
		Path releaseFile = Paths.get(jdkHome.trim(), "release");
		if (!Files.isRegularFile(releaseFile))
			return -1;
		try {
			for (String line : Files.readAllLines(releaseFile, StandardCharsets.UTF_8)) {
				if (line.startsWith("JAVA_VERSION=")) {
					String ver = line.substring("JAVA_VERSION=".length()).replace("\"", "").trim();
					int major = Integer.parseInt(ver.split("\\.")[0]);
					return major == 1 ? 8 : major;
				}
			}
		} catch (Exception ignored) {
		}
		return -1;
	}

	private void populateJarsFromInputDir(String dirPath) {
		if (!isNotBlank(dirPath))
			return;
		Path dir = Paths.get(dirPath.trim());
		if (!Files.isDirectory(dir))
			return;

		String currentText = mainJarCombo.getEditor().getText();
		try (Stream<Path> files = Files.list(dir)) {
			List<String> jars = files.filter(Files::isRegularFile).map(p -> p.getFileName().toString())
					.filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".jar")).sorted().toList();
			mainJarCombo.getItems().setAll(jars);
			if (!jars.isEmpty() && (!isNotBlank(currentText) || !jars.contains(currentText.trim()))) {
				mainJarCombo.setValue(jars.get(0));
				mainJarCombo.getEditor().setText(jars.get(0));
			}
		} catch (IOException ignored) {
		}
	}

	// =========================================================================
	// Construction propre des commandes
	// =========================================================================

	private List<String> buildJPackageArgs() {
		List<String> args = new ArrayList<>();
		Path tool = resolveJdkTool("jpackage");
		args.add(tool != null ? tool.toString() : "jpackage");

		if (verboseCheck.isSelected())
			args.add("--verbose");
		addFlag(args, "--type", packageTypeCombo.getValue());
		addFlag(args, "--input", inputDir.getText());
		addFlag(args, "--dest", outputDir.getText());
		addFlag(args, "--name", nameApp.getText());

		String mainJar = mainJarCombo.getEditor().getText();
		if (!isNotBlank(mainJar))
			mainJar = mainJarCombo.getValue();
		addFlag(args, "--main-jar", mainJar);
		addFlag(args, "--main-class", mainClassJpackage.getText());
		addFlag(args, "--module-path", modulePath.getText());
		addFlag(args, "--add-modules", addModules.getText());
		addFlag(args, "--icon", setIco.getText());
		addFlag(args, "--java-options", javaOptions.getText());

		if (IS_WINDOWS) {
			if (winConsoleCheck.isSelected())
				args.add("--win-console");
			if (winShortcutCheck.isSelected())
				args.add("--win-shortcut");
			if (winMenuCheck.isSelected())
				args.add("--win-menu");
			if (winDirChooserCheck.isSelected())
				args.add("--win-dir-chooser");
		}
		return args;
	}

	private List<String> buildJLinkArgs() {
		List<String> args = new ArrayList<>();
		Path tool = resolveJdkTool("jlink");
		args.add(tool != null ? tool.toString() : "jlink");
		args.add("--verbose");

		List<String> modPaths = new ArrayList<>();
		Path jdkJmods = resolveJdkJmods();
		if (jdkJmods != null)
			modPaths.add(jdkJmods.toString());
		if (isNotBlank(jModsPath.getText()))
			modPaths.add(jModsPath.getText().trim());
		if (isNotBlank(addModulesDir.getText()))
			modPaths.add(addModulesDir.getText().trim());
		if (!modPaths.isEmpty()) {
			args.add("--module-path");
			args.add(String.join(File.pathSeparator, modPaths));
		}

		Set<String> modulesToAdd = new LinkedHashSet<>();
		if (isNotBlank(moduleName.getText())) {
			for (String m : moduleName.getText().split(",")) {
				if (isNotBlank(m))
					modulesToAdd.add(m.trim());
			}
		}
		if (isNotBlank(jlinkExtraModules.getText())) {
			for (String m : jlinkExtraModules.getText().split(",")) {
				if (isNotBlank(m))
					modulesToAdd.add(m.trim());
			}
		}
		if (!modulesToAdd.isEmpty()) {
			args.add("--add-modules");
			args.add(String.join(",", modulesToAdd));
		}

		if (isNotBlank(nameApp1.getText()) && isNotBlank(moduleName.getText()) && isNotBlank(mainClass.getText())) {
			String mainMod = moduleName.getText().split(",")[0].trim();
			args.add("--launcher");
			args.add(nameApp1.getText().trim() + "=" + mainMod + "/" + mainClass.getText().trim());
		}

		addFlag(args, "--output", jlinkOutputDir.getText());
		if (jlinkStripDebugCheck.isSelected())
			args.add("--strip-debug");
		if (jlinkCompressCombo.getValue() != null)
			args.add("--compress=" + jlinkCompressCombo.getValue());
		if (jlinkNoHeaderCheck.isSelected())
			args.add("--no-header-files");
		if (jlinkNoManCheck.isSelected())
			args.add("--no-man-pages");
		return args;
	}

	private String formatArgsForDisplay(List<String> args) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < args.size(); i++) {
			String token = quoteIfNeeded(args.get(i));
			if (i == 0) {
				sb.append(token).append("\n");
			} else if (VALUE_FLAGS.contains(args.get(i)) && i + 1 < args.size()) {
				sb.append("  ").append(token).append(" ").append(quoteIfNeeded(args.get(++i))).append("\n");
			} else {
				sb.append("  ").append(token).append("\n");
			}
		}
		return sb.toString();
	}

	@FXML
	public void rebuildCommand() {
		if (isLoadingProfile) {
			return;
		}
	int tabIndex = mainTabPane.getSelectionModel().getSelectedIndex();
	List<String> args = (tabIndex == 1) ? buildJLinkArgs() : buildJPackageArgs();textArea.setText(formatArgsForDisplay(args));
    }

	private void addFlag(List<String> args, String flag, String value) {
        if (isNotBlank(value)) {
            args.add(flag);
            args.add(value.trim());
        }
    }

	private String quoteIfNeeded(String s) {
		if (s.contains(" ") || s.contains("\t") || s.isEmpty()) {
			return "\"" + s.replace("\"", "\\\"") + "\"";
		}
		return s;
	}

	/**
	 * Découpe le texte éventuellement édité à la main dans textArea en liste
	 * d'arguments compatible ProcessBuilder (en respectant les guillemets et
	 * retours à la ligne).
	 */
	private List<String> parseCommandLine(String text) {
		List<String> tokens = new ArrayList<>();
		if (text == null || text.isBlank()) {
			return tokens;
		}
		StringBuilder current = new StringBuilder();
		boolean inQuotes = false;

		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\\' && inQuotes && i + 1 < text.length() && text.charAt(i + 1) == '"') {
				current.append('"');
				i++;
			} else if (c == '"') {
				inQuotes = !inQuotes;
			} else if (Character.isWhitespace(c) && !inQuotes) {
				if (!current.isEmpty()) {
					tokens.add(current.toString());
					current.setLength(0);
				}
			} else {
				current.append(c);
			}
		}
		if (!current.isEmpty()) {
			tokens.add(current.toString());
		}
		return tokens;
	}

	// =========================================================================
	// Sélecteurs de fichiers / dossiers
	// =========================================================================

	@FXML
	public void browseJdkHome() {
		chooseDirectory("Select JDK Home").ifPresent(dir -> jdkHomeField.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void searchInput() {
		chooseDirectory("Select Input Directory").ifPresent(dir -> inputDir.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void searchOutput() {
		chooseDirectory("Select Output Directory").ifPresent(dir -> outputDir.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void searchModulePath() {
		chooseDirectory("Select Module Path Directory").ifPresent(dir -> modulePath.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void addIco() {
		FileChooser fc = new FileChooser();
		fc.setTitle("Select Icon File");
		if (lastDirectory != null && lastDirectory.isDirectory()) {
			fc.setInitialDirectory(lastDirectory);
		}
		fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Icon Files (*.ico)", "*.ico"));
		File file = fc.showOpenDialog(getWindow());
		if (file != null) {
			lastDirectory = file.getParentFile();
			setIco.setText(file.getAbsolutePath());
		}
	}

	@FXML
	public void setJmodsPath() {
		chooseDirectory("Select JavaFX jmods Directory").ifPresent(dir -> jModsPath.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void addModulesDir() {
		chooseDirectory("Select Modular JARs Directory").ifPresent(dir -> addModulesDir.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void browseJlinkOutput() {
		chooseDirectory("Select jlink Output Directory")
				.ifPresent(dir -> jlinkOutputDir.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void chooseJar() {
		FileChooser fc = new FileChooser();
		fc.setTitle("Choose JAR File");
		if (lastDirectory != null && lastDirectory.isDirectory()) {
			fc.setInitialDirectory(lastDirectory);
		}
		fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JAR Files (*.jar)", "*.jar"));
		File file = fc.showOpenDialog(getWindow());
		if (file != null) {
			lastDirectory = file.getParentFile();
			jarPath = file.getAbsolutePath();
			jarPathField.setText(jarPath);
		}
	}

	private Optional<File> chooseDirectory(String title) {
		DirectoryChooser dc = new DirectoryChooser();
		dc.setTitle(title);
		if (lastDirectory != null && lastDirectory.isDirectory()) {
			dc.setInitialDirectory(lastDirectory);
		}
		File dir = dc.showDialog(getWindow());
		if (dir != null) {
			lastDirectory = dir;
		}
		return Optional.ofNullable(dir);
	}

	private Window getWindow() {
		return textArea.getScene() != null ? textArea.getScene().getWindow() : null;
	}

	// =========================================================================
	// Exécution asynchrone des commandes
	// =========================================================================

	@FXML
	public void execute() {
		if (!checkRequiredFields())
			return;
		List<String> args = parseCommandLine(textArea.getText());
		if (args.isEmpty()) {
			console.appendText("Aucune commande à exécuter.\n");
			return;
		}
		console.clear();
		runCommandAsync(args, "Exécution terminée avec succès", "Erreur lors de l'exécution");
	}

	private boolean checkRequiredFields() {
		int tab = mainTabPane.getSelectionModel().getSelectedIndex();
		if (tab == 0) { // jpackage
			if (!isNotBlank(inputDir.getText()) || !isNotBlank(outputDir.getText()) || !isNotBlank(nameApp.getText())
					|| !isNotBlank(mainJarCombo.getEditor().getText())) {
				statusLabel.setText("⚠ Remplissez tous les champs marqués *");
				console.appendText("⚠ Veuillez renseigner tous les champs obligatoires (*) de l'onglet jpackage.\n");
				return false;
			}
		} else if (tab == 1) { // jlink
			if (!isNotBlank(jlinkOutputDir.getText()) || !isNotBlank(moduleName.getText())) {
				statusLabel.setText("⚠ Remplissez tous les champs marqués *");
				console.appendText("⚠ Veuillez renseigner tous les champs obligatoires (*) de l'onglet jlink.\n");
				return false;
			}
		}
		return true;
	}

	@FXML
	public void jpackageHelp() {
		Path tool = resolveJdkTool("jpackage");
		console.clear();
		runCommandAsync(List.of(tool != null ? tool.toString() : "jpackage", "--help"), "Aide jpackage affichée",
				"Impossible d'afficher l'aide jpackage");
	}

	@FXML
	public void jlinkHelp() {
		Path tool = resolveJdkTool("jlink");
		console.clear();
		runCommandAsync(List.of(tool != null ? tool.toString() : "jlink", "--help"), "Aide jlink affichée",
				"Impossible d'afficher l'aide jlink");
	}

	private void runCommandAsync(List<String> command, String successMsg, String errorMsg) {
		setRunningState(true, "Exécution en cours...");

		Task<Integer> task = new Task<>() {
			@Override
			protected Integer call() throws Exception {
				prepareJlinkOutputIfNeeded(command);
				return runProcessSync(command, true);
			}
		};

		task.setOnSucceeded(e -> {
			int exitCode = task.getValue();
			if (exitCode == 0) {
				console.appendText("\n**** " + successMsg + " ****\n");
				setRunningState(false, "✔ Succès");
			} else {
				console.appendText("\n**** " + errorMsg + " (code " + exitCode + ") ****\n");
				setRunningState(false, "✖ Erreur (code " + exitCode + ")");
			}
		});

		task.setOnFailed(e -> {
			Throwable ex = task.getException();
			console.appendText("\n**** Erreur : " + (ex != null ? ex.getMessage() : "inconnue") + " ****\n");
			setRunningState(false, "✖ Échec");
		});

		startDaemonThread(task);
	}

	private void prepareJlinkOutputIfNeeded(List<String> command) throws IOException {
		if (!jlinkOverwriteCheck.isSelected() || command.isEmpty() || command.contains("--help")) {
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
			deleteDirectoryRecursively(outPath);
			Platform.runLater(() -> console.appendText("Ancien runtime supprimé : " + outPath + "\n"));
		}
	}

	private int runProcessSync(List<String> command, boolean streamToConsole) throws IOException, InterruptedException {
		ProcessBuilder pb = new ProcessBuilder(command);
		pb.redirectErrorStream(true);
		Process process = pb.start();

		try (BufferedReader br = new BufferedReader(
				new InputStreamReader(process.getInputStream(), Charset.defaultCharset()))) {
			String line;
			while ((line = br.readLine()) != null) {
				if (streamToConsole) {
					String currentLine = line;
					Platform.runLater(() -> console.appendText(currentLine + "\n"));
				}
			}
		}
		return process.waitFor();
	}

	// =========================================================================
	// Onglet "Jar to Modular Jar"
	// =========================================================================

	@FXML
	public void browseJarModulePath() {
		chooseDirectory("Select Dependencies / Module Path")
				.ifPresent(dir -> jarModulePathField.setText(dir.getAbsolutePath()));
	}

	@FXML
	public void copyTheJar() {
		if (!isNotBlank(jarPath)) {
			console.appendText("Veuillez d'abord sélectionner un fichier JAR.\n");
			return;
		}
		Optional<Path> backup = createJarBackup(Paths.get(jarPath));
		backup.ifPresent(p -> console.appendText("Copie de sauvegarde créée : " + p + "\n"));
	}

	@FXML
	public void createInfo() {
		if (!isNotBlank(jarPath)) {
			console.appendText("Veuillez d'abord sélectionner un fichier JAR.\n");
			return;
		}
		console.clear();
		setRunningState(true, "Génération de module-info.java...");

		Task<Void> task = new Task<>() {
			@Override
			protected Void call() throws Exception {
				generateModuleInfoStep();
				return null;
			}
		};

		task.setOnSucceeded(e -> setRunningState(false, "✔ module-info.java généré"));
		task.setOnFailed(e -> {
			console.appendText("\nErreur : " + task.getException().getMessage() + "\n");
			setRunningState(false, "✖ Échec génération");
		});
		startDaemonThread(task);
	}

	@FXML
	public boolean saveModuleInfo() {
		if (currentModuleInfoPath == null) {
			console.appendText("Aucun module-info.java généré pour l'instant (lancez l'étape 1 d'abord).\n");
			return false;
		}
		try {
			Files.writeString(currentModuleInfoPath, moduleInfoArea.getText(), StandardCharsets.UTF_8);
			console.appendText("Modifications enregistrées dans : " + currentModuleInfoPath + "\n");
			return true;
		} catch (IOException e) {
			console.appendText("Erreur lors de la sauvegarde : " + e.getMessage() + "\n");
			return false;
		}
	}

	@FXML
	public void compileCommand() {
		if (currentModuleInfoPath == null || !isNotBlank(currentModuleName) || !isNotBlank(jarPath)) {
			console.appendText("Veuillez d'abord générer le module-info.java (étape 1).\n");
			return;
		}
		if (!saveModuleInfo()) {
			return;
		}
		runCommandAsync(buildJavacPatchArgs(), "module-info.class compilé avec succès",
				"Erreur lors de la compilation");
	}

	@FXML
	public void addModuleInfo() {
		if (!isNotBlank(jarPath)) {
			chooseJar();
			if (!isNotBlank(jarPath))
				return;
		}
		console.clear();
		setRunningState(true, "Modularisation automatique en cours...");

		Task<Void> task = new Task<>() {
			@Override
			protected Void call() throws Exception {
				Optional<Path> backup = createJarBackup(Paths.get(jarPath));
				backup.ifPresent(p -> Platform.runLater(() -> console.appendText("Sauvegarde créée : " + p + "\n")));

				generateModuleInfoStep();

				if (runProcessSync(buildJavacPatchArgs(), true) != 0) {
					throw new IOException("Échec de la compilation de module-info.java");
				}

				Path jarTool = resolveJdkTool("jar");
				List<String> jarCmd = List.of(jarTool != null ? jarTool.toString() : "jar", "uf", jarPath, "-C",
						currentModuleInfoPath.getParent().toString(), "module-info.class");
				if (runProcessSync(jarCmd, true) != 0) {
					throw new IOException("Échec de la mise à jour du JAR");
				}
				return null;
			}
		};

		task.setOnSucceeded(e -> {
			console.appendText("\n**** JAR modularisé avec succès : " + jarPath + " ****\n");
			setRunningState(false, "✔ JAR modularisé");
		});
		task.setOnFailed(e -> {
			console.appendText("\n**** Échec : " + task.getException().getMessage() + " ****\n");
			setRunningState(false, "✖ Échec modularisation");
		});
		startDaemonThread(task);
	}

	private List<String> buildJavacPatchArgs() {
		Path javacTool = resolveJdkTool("javac");
		List<String> cmd = new ArrayList<>();
		cmd.add(javacTool != null ? javacTool.toString() : "javac");

		if (isNotBlank(jarModulePathField.getText())) {
			cmd.add("--module-path");
			cmd.add(jarModulePathField.getText().trim());
		}
		cmd.add("--patch-module");
		cmd.add(currentModuleName + "=" + jarPath);
		cmd.add("-d");
		cmd.add(currentModuleInfoPath.getParent().toString());
		cmd.add(currentModuleInfoPath.toString());
		return cmd;
	}

	private void generateModuleInfoStep() throws IOException, InterruptedException {
		inspectTargetJar(Paths.get(jarPath));

		deleteDirectoryRecursively(currentModuleWorkDir);
		currentModuleWorkDir = Files.createTempDirectory("pkgmgr_mod_");

		Path jdepsTool = resolveJdkTool("jdeps");
		List<String> cmd = new ArrayList<>();
		cmd.add(jdepsTool != null ? jdepsTool.toString() : "jdeps");
		cmd.add("--ignore-missing-deps");

		String mr = multiReleaseCombo.getEditor().getText();
		if (!isNotBlank(mr))
			mr = multiReleaseCombo.getValue();
		if (isNotBlank(mr)) {
			cmd.add("--multi-release");
			cmd.add(mr.trim());
		}
		if (isNotBlank(jarModulePathField.getText())) {
			cmd.add("--module-path");
			cmd.add(jarModulePathField.getText().trim());
		}
		cmd.add("--generate-module-info");
		cmd.add(currentModuleWorkDir.toString());
		cmd.add(jarPath);

		int exitCode = runProcessSync(cmd, true);
		if (exitCode != 0) {
			throw new IOException("jdeps a échoué (code " + exitCode + ")");
		}

		try (Stream<Path> walk = Files.walk(currentModuleWorkDir, 3)) {
			currentModuleInfoPath = walk.filter(p -> p.getFileName().toString().equals("module-info.java")).findFirst()
					.orElseThrow(() -> new IOException("module-info.java non généré par jdeps."));
		}

		currentModuleName = currentModuleInfoPath.getParent().getFileName().toString();
		String content = Files.readString(currentModuleInfoPath, StandardCharsets.UTF_8);

		Platform.runLater(() -> {
			moduleInfoArea.setText(content);
			console.appendText("Module détecté : " + currentModuleName + "\n");
		});
	}

	private void inspectTargetJar(Path jarFilePath) throws IOException {
		try (JarFile jf = new JarFile(jarFilePath.toFile())) {
			boolean alreadyModular = jf.stream().anyMatch(e -> e.getName().equals("module-info.class")
					|| (e.getName().startsWith("META-INF/versions/") && e.getName().endsWith("/module-info.class")));
			if (alreadyModular) {
				throw new IOException("Ce JAR contient déjà un module-info.class (il est déjà modulaire).");
			}
			boolean isSigned = jf.stream().anyMatch(e -> e.getName().startsWith("META-INF/")
					&& (e.getName().endsWith(".SF") || e.getName().endsWith(".RSA") || e.getName().endsWith(".DSA")));
			if (isSigned) {
				Platform.runLater(() -> console.appendText(
						"⚠ ATTENTION : Ce JAR est signé numériquement. Y injecter module-info.class invalidera sa signature.\n"));
			}
		}
	}

	private void cleanupModuleWorkDir() {
		deleteDirectoryRecursively(currentModuleWorkDir);
	}

	private void deleteDirectoryRecursively(Path dirToDelete) {
		if (dirToDelete == null || !Files.exists(dirToDelete))
			return;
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

	@FXML
	public void recreateJar() {
		if (currentModuleInfoPath == null || !isNotBlank(jarPath)) {
			console.appendText("Veuillez d'abord compiler module-info.java (étape 3).\n");
			return;
		}
		Path moduleDir = currentModuleInfoPath.getParent();
		if (!Files.exists(moduleDir.resolve("module-info.class"))) {
			console.appendText("module-info.class introuvable. Lancez d'abord l'étape 3 (Compile).\n");
			return;
		}
		Path jarTool = resolveJdkTool("jar");
		List<String> cmd = List.of(jarTool != null ? jarTool.toString() : "jar", "uf", jarPath, "-C",
				moduleDir.toString(), "module-info.class");
		runCommandAsync(cmd, "JAR mis à jour avec module-info.class", "Erreur lors de la mise à jour du JAR");
	}

	private Optional<Path> createJarBackup(Path source) {
		String fileName = source.getFileName().toString();
		String backupName = fileName.replaceFirst("(?i)\\.jar$", "_copy.jar");
		Path target = source.resolveSibling(backupName);
		try {
			Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
			return Optional.of(target);
		} catch (IOException e) {
			Platform.runLater(() -> console.appendText("Erreur lors de la copie : " + e.getMessage() + "\n"));
			return Optional.empty();
		}
	}

	// =========================================================================
	// Utilitaires divers
	// =========================================================================

	@FXML
	public void copyCommand() {
		ClipboardContent content = new ClipboardContent();
		String singleLine = textArea.getText().replaceAll("\\R+", " ").trim();
		content.putString(singleLine);
		Clipboard.getSystemClipboard().setContent(content);
		statusLabel.setText("📋 Commande copiée");
	}

	@FXML
	public void clearConsole() {
		console.clear();
	}

	private void setRunningState(boolean running, String statusText) {
		progressIndicator.setVisible(running);
		executeBtn.setDisable(running);
		statusLabel.setText(statusText);
	}

	private void startDaemonThread(Runnable task) {
		Thread t = new Thread(task);
		t.setDaemon(true);
		t.start();
	}

	private Path resolveJdkTool(String toolName) {
		String home = jdkHomeField.getText();
		if (!isNotBlank(home)) {
			return null;
		}
		String exeName = IS_WINDOWS ? toolName + ".exe" : toolName;
		return Paths.get(home.trim(), "bin", exeName);
	}

	private Path resolveJdkJmods() {
		String home = jdkHomeField.getText();
		if (!isNotBlank(home)) {
			return null;
		}
		Path jmods = Paths.get(home.trim(), "jmods");
		return Files.isDirectory(jmods) ? jmods : null;
	}

	private boolean isNotBlank(String s) {
		return s != null && !s.isBlank();
	}

	// =========================================================================
	// Sauvegarde et chargement de profils (.properties)
	// =========================================================================

	@FXML
	public void saveProfile() {
		FileChooser fc = new FileChooser();
		fc.setTitle("Save Project Profile");
		fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Profile Files (*.properties)", "*.properties"));

		if (currentProfileFile != null && currentProfileFile.getParentFile() != null) {
			fc.setInitialDirectory(currentProfileFile.getParentFile());
			fc.setInitialFileName(currentProfileFile.getName());
		} else {
			if (lastDirectory != null && lastDirectory.isDirectory()) {
				fc.setInitialDirectory(lastDirectory);
			}
			String suggested = isNotBlank(nameApp.getText())
					? nameApp.getText().trim().replaceAll("[^a-zA-Z0-9._-]", "_")
					: "package_profile";
			fc.setInitialFileName(suggested + ".properties");
		}

		File file = fc.showSaveDialog(getWindow());
		if (file == null) {
			return;
		}
		if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".properties")) {
			file = new File(file.getParentFile(), file.getName() + ".properties");
		}

		Properties props = collectPropertiesFromUi();
		try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
			props.store(writer, "Package Manager Profile");
			currentProfileFile = file;
			lastDirectory = file.getParentFile();
			statusLabel.setText("✔ Profil sauvegardé : " + file.getName());
			console.appendText("Profil sauvegardé : " + file.getAbsolutePath() + "\n");
		} catch (IOException e) {
			statusLabel.setText("✖ Erreur sauvegarde profil");
			console.appendText("Erreur lors de la sauvegarde du profil : " + e.getMessage() + "\n");
		}
	}

	@FXML
	public void loadProfile() {
		FileChooser fc = new FileChooser();
		fc.setTitle("Load Project Profile");
		fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Profile Files (*.properties)", "*.properties"));

		if (currentProfileFile != null && currentProfileFile.getParentFile() != null
				&& currentProfileFile.getParentFile().isDirectory()) {
			fc.setInitialDirectory(currentProfileFile.getParentFile());
		} else if (lastDirectory != null && lastDirectory.isDirectory()) {
			fc.setInitialDirectory(lastDirectory);
		}

		File file = fc.showOpenDialog(getWindow());
		if (file == null) {
			return;
		}

		Properties props = new Properties();
		try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
			props.load(reader);
		} catch (IOException e) {
			statusLabel.setText("✖ Erreur chargement profil");
			console.appendText("Erreur lors du chargement du profil : " + e.getMessage() + "\n");
			return;
		}

		applyPropertiesToUi(props);
		currentProfileFile = file;
		lastDirectory = file.getParentFile();
		statusLabel.setText("✔ Profil chargé : " + file.getName());
		console.appendText("Profil chargé : " + file.getAbsolutePath() + "\n");
	}

	private Properties collectPropertiesFromUi() {
		Properties props = new Properties();
		props.setProperty("activeTab", String.valueOf(mainTabPane.getSelectionModel().getSelectedIndex()));
		props.setProperty("jdk.home", safeText(jdkHomeField.getText()));

		// jpackage
		props.setProperty("jpackage.type", safeText(packageTypeCombo.getValue()));
		props.setProperty("jpackage.verbose", String.valueOf(verboseCheck.isSelected()));
		props.setProperty("jpackage.winConsole", String.valueOf(winConsoleCheck.isSelected()));
		props.setProperty("jpackage.winShortcut", String.valueOf(winShortcutCheck.isSelected()));
		props.setProperty("jpackage.winMenu", String.valueOf(winMenuCheck.isSelected()));
		props.setProperty("jpackage.winDirChooser", String.valueOf(winDirChooserCheck.isSelected()));
		props.setProperty("jpackage.inputDir", safeText(inputDir.getText()));
		props.setProperty("jpackage.outputDir", safeText(outputDir.getText()));
		props.setProperty("jpackage.appName", safeText(nameApp.getText()));
		props.setProperty("jpackage.mainJar", safeText(getComboText(mainJarCombo)));
		props.setProperty("jpackage.mainClass", safeText(mainClassJpackage.getText()));
		props.setProperty("jpackage.modulePath", safeText(modulePath.getText()));
		props.setProperty("jpackage.addModules", safeText(addModules.getText()));
		props.setProperty("jpackage.icon", safeText(setIco.getText()));
		props.setProperty("jpackage.javaOptions", safeText(javaOptions.getText()));

		// jlink
		props.setProperty("jlink.compress", safeText(jlinkCompressCombo.getValue()));
		props.setProperty("jlink.stripDebug", String.valueOf(jlinkStripDebugCheck.isSelected()));
		props.setProperty("jlink.noHeaderFiles", String.valueOf(jlinkNoHeaderCheck.isSelected()));
		props.setProperty("jlink.noManPages", String.valueOf(jlinkNoManCheck.isSelected()));
		props.setProperty("jlink.jmodsPath", safeText(jModsPath.getText()));
		props.setProperty("jlink.otherModulesDir", safeText(addModulesDir.getText()));
		props.setProperty("jlink.outputDir", safeText(jlinkOutputDir.getText()));
		props.setProperty("jlink.overwrite", String.valueOf(jlinkOverwriteCheck.isSelected()));
		props.setProperty("jlink.launcherName", safeText(nameApp1.getText()));
		props.setProperty("jlink.mainModule", safeText(moduleName.getText()));
		props.setProperty("jlink.extraModules", safeText(jlinkExtraModules.getText()));
		props.setProperty("jlink.mainClass", safeText(mainClass.getText()));

		// Jar to Modular Jar
		props.setProperty("modular.jarPath", safeText(jarPath));
		props.setProperty("modular.modulePath", safeText(jarModulePathField.getText()));
		props.setProperty("modular.multiRelease", safeText(getComboText(multiReleaseCombo)));

		return props;
	}

	private void applyPropertiesToUi(Properties props) {
		isLoadingProfile = true;
		try {
			// 1. JDK en premier (car il peut influencer jlinkCompressCombo)
			String savedJdk = props.getProperty("jdk.home", "");
			if (isNotBlank(savedJdk)) {
				jdkHomeField.setText(savedJdk);
			}

			// 2. jpackage
			String pkgType = props.getProperty("jpackage.type", "app-image");
			if (packageTypeCombo.getItems().contains(pkgType)) {
				packageTypeCombo.setValue(pkgType);
			} else {
				packageTypeCombo.setValue("app-image");
				console.appendText("⚠ Type '" + pkgType + "' non supporté sur cet OS, remplacé par 'app-image'.\n");
			}
			verboseCheck.setSelected(Boolean.parseBoolean(props.getProperty("jpackage.verbose", "true")));
			if (IS_WINDOWS) {
				winConsoleCheck.setSelected(Boolean.parseBoolean(props.getProperty("jpackage.winConsole", "false")));
				winShortcutCheck.setSelected(Boolean.parseBoolean(props.getProperty("jpackage.winShortcut", "false")));
				winMenuCheck.setSelected(Boolean.parseBoolean(props.getProperty("jpackage.winMenu", "false")));
				winDirChooserCheck
						.setSelected(Boolean.parseBoolean(props.getProperty("jpackage.winDirChooser", "false")));
			}

			// inputDir avant mainJarCombo pour peupler la liste des JARs d'abord
			inputDir.setText(props.getProperty("jpackage.inputDir", ""));
			outputDir.setText(props.getProperty("jpackage.outputDir", ""));
			nameApp.setText(props.getProperty("jpackage.appName", ""));

			String savedMainJar = props.getProperty("jpackage.mainJar", "");
			mainJarCombo.setValue(savedMainJar);
			mainJarCombo.getEditor().setText(savedMainJar);

			mainClassJpackage.setText(props.getProperty("jpackage.mainClass", ""));
			modulePath.setText(props.getProperty("jpackage.modulePath", ""));
			addModules.setText(props.getProperty("jpackage.addModules", ""));
			setIco.setText(props.getProperty("jpackage.icon", ""));
			javaOptions.setText(props.getProperty("jpackage.javaOptions", ""));

			// 3. jlink
			String compress = props.getProperty("jlink.compress", "zip-9");
			if (jlinkCompressCombo.getItems().contains(compress)) {
				jlinkCompressCombo.setValue(compress);
			}
			jlinkStripDebugCheck.setSelected(Boolean.parseBoolean(props.getProperty("jlink.stripDebug", "true")));
			jlinkNoHeaderCheck.setSelected(Boolean.parseBoolean(props.getProperty("jlink.noHeaderFiles", "true")));
			jlinkNoManCheck.setSelected(Boolean.parseBoolean(props.getProperty("jlink.noManPages", "true")));
			jModsPath.setText(props.getProperty("jlink.jmodsPath", ""));
			addModulesDir.setText(props.getProperty("jlink.otherModulesDir", ""));
			jlinkOutputDir.setText(props.getProperty("jlink.outputDir", "runtime"));
			jlinkOverwriteCheck.setSelected(Boolean.parseBoolean(props.getProperty("jlink.overwrite", "false")));
			nameApp1.setText(props.getProperty("jlink.launcherName", ""));
			moduleName.setText(props.getProperty("jlink.mainModule", ""));
			jlinkExtraModules.setText(props.getProperty("jlink.extraModules", ""));
			mainClass.setText(props.getProperty("jlink.mainClass", ""));

			// 4. Jar to Modular Jar
			jarPath = props.getProperty("modular.jarPath", "");
			jarPathField.setText(jarPath);
			jarModulePathField.setText(props.getProperty("modular.modulePath", ""));
			String mr = props.getProperty("modular.multiRelease", "");
			multiReleaseCombo.setValue(mr);
			multiReleaseCombo.getEditor().setText(mr);

			// 5. Onglet actif
			try {
				int tabIdx = Integer.parseInt(props.getProperty("activeTab", "0"));
				if (tabIdx >= 0 && tabIdx < mainTabPane.getTabs().size()) {
					mainTabPane.getSelectionModel().select(tabIdx);
				}
			} catch (NumberFormatException ignored) {
			}
		} finally {
			isLoadingProfile = false;
			rebuildCommand();
		}
	}

	private String getComboText(ComboBox<String> combo) {
		String text = combo.getEditor().getText();
		return isNotBlank(text) ? text : combo.getValue();
	}

	private String safeText(String s) {
		return s == null ? "" : s.trim();
	}

}