package package_manager.ui.tabs;

import java.net.URL;
import java.util.ResourceBundle;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import jfx.incubator.scene.control.richtext.RichTextArea;
import package_manager.ui.HelpRenderer;

public class HelpController implements Initializable {

    @FXML private RichTextArea howToArea;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        new HelpRenderer().renderInto(howToArea, "/package_manager/explications.txt");
    }
}
