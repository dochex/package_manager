package package_manager.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import javafx.geometry.Insets;
import javafx.scene.paint.Color;
import jfx.incubator.scene.control.richtext.RichTextArea;
import jfx.incubator.scene.control.richtext.model.SimpleViewOnlyStyledModel;
import jfx.incubator.scene.control.richtext.model.StyleAttributeMap;

public class HelpRenderer {

    public void renderInto(RichTextArea area, String resourcePath) {
        area.setEditable(false);
        area.setContentPadding(new Insets(16, 22, 16, 22));

        SimpleViewOnlyStyledModel model = new SimpleViewOnlyStyledModel();

        StyleAttributeMap titleStyle = StyleAttributeMap.builder()
                .setBold(true).setFontSize(20).setTextColor(Color.web("#1e3a8a")).build();
        StyleAttributeMap titlePara = StyleAttributeMap.builder().setSpaceBelow(10).build();

        StyleAttributeMap h2Style = StyleAttributeMap.builder()
                .setBold(true).setFontSize(15).setTextColor(Color.web("#2563eb")).build();
        StyleAttributeMap h2Para = StyleAttributeMap.builder().setSpaceAbove(12).setSpaceBelow(4).build();

        StyleAttributeMap h3Style = StyleAttributeMap.builder()
                .setBold(true).setFontSize(13.5).setTextColor(Color.web("#334155")).build();
        StyleAttributeMap h3Para = StyleAttributeMap.builder().setSpaceAbove(6).setSpaceBelow(2).build();

        StyleAttributeMap bodyStyle = StyleAttributeMap.builder()
                .setFontSize(13).setTextColor(Color.web("#1e293b")).build();
        StyleAttributeMap boldStyle = StyleAttributeMap.builder()
                .setBold(true).setFontSize(13).setTextColor(Color.web("#0f172a")).build();
        StyleAttributeMap codeStyle = StyleAttributeMap.builder()
                .setFontFamily("Consolas").setFontSize(12.5).setTextColor(Color.web("#b45309")).build();

        StyleAttributeMap listPara = StyleAttributeMap.builder().setSpaceLeft(16).setSpaceBelow(3).build();

        StyleAttributeMap notePara = StyleAttributeMap.builder()
                .setBackground(Color.web("#dbeafe", 0.55))
                .setSpaceAbove(4).setSpaceBelow(6).setSpaceLeft(10).build();
        StyleAttributeMap noteStyle = StyleAttributeMap.builder()
                .setFontSize(13).setTextColor(Color.web("#1e3a8a")).build();

        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                model.addSegment("Fichier d'aide introuvable : " + resourcePath, bodyStyle);
                area.setModel(model);
                return;
            }
            try (BufferedReader in = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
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
        area.setModel(model);
    }

    private void appendFormattedSegments(SimpleViewOnlyStyledModel model, String text,
            StyleAttributeMap baseStyle, StyleAttributeMap boldStyle, StyleAttributeMap codeStyle) {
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
}
