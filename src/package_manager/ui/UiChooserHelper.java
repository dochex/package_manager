package package_manager.ui;

import java.io.File;
import java.util.Optional;

import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class UiChooserHelper {

    private File lastDirectory;

    public Optional<File> chooseDirectory(Window owner, String title) {
        DirectoryChooser dc = new DirectoryChooser();
        dc.setTitle(title);
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            dc.setInitialDirectory(lastDirectory);
        }
        File dir = dc.showDialog(owner);
        if (dir != null) {
            lastDirectory = dir;
        }
        return Optional.ofNullable(dir);
    }

    public Optional<File> chooseOpenFile(Window owner, String title, FileChooser.ExtensionFilter... filters) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            fc.setInitialDirectory(lastDirectory);
        }
        if (filters != null && filters.length > 0) {
            fc.getExtensionFilters().addAll(filters);
        }
        File file = fc.showOpenDialog(owner);
        if (file != null) {
            lastDirectory = file.getParentFile();
        }
        return Optional.ofNullable(file);
    }

    public Optional<File> chooseSaveFile(
            Window owner, String title, File initialDir, String initialName, FileChooser.ExtensionFilter... filters) {

        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        if (initialDir != null && initialDir.isDirectory()) {
            fc.setInitialDirectory(initialDir);
        } else if (lastDirectory != null && lastDirectory.isDirectory()) {
            fc.setInitialDirectory(lastDirectory);
        }
        if (initialName != null && !initialName.isBlank()) {
            fc.setInitialFileName(initialName);
        }
        if (filters != null && filters.length > 0) {
            fc.getExtensionFilters().addAll(filters);
        }
        File file = fc.showSaveDialog(owner);
        if (file != null) {
            lastDirectory = file.getParentFile();
        }
        return Optional.ofNullable(file);
    }
}