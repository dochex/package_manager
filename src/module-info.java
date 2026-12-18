
module package_manager {
    requires javafx.controls;
    requires javafx.fxml;
    requires jfx.incubator.richtext;

    opens package_manager to javafx.fxml;
    opens package_manager.ui to javafx.fxml;
    opens package_manager.ui.tabs to javafx.fxml;

    exports package_manager;
}