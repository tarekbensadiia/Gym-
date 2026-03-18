package controller.dialogs;

import javafx.scene.paint.Color;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.input.KeyCode;
import java.util.Optional;

public class WarningDialog extends BaseDialog {
    
    private static final double MIN_WIDTH = 300;
    private static final double MAX_WIDTH = 600;
    private static final double CHAR_WIDTH = 7.5; // عرض الحرف بالبكسل
    private static final double LINE_HEIGHT = 22; // ارتفاع السطر بالبكسل
    private static final double MAX_VISIBLE_LINES = 8; // أقصى عدد أسطر قبل ظهور scroll
    
    public static void show(Stage owner, String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.initOwner(owner);
        alert.initModality(Modality.APPLICATION_MODAL);
        
        DialogPane dialogPane = createDialogPane(title, message, ORANGE_WARNING_NEUTRAL, "OK");
        alert.setDialogPane(dialogPane);
        
        Stage stage = (Stage) alert.getDialogPane().getScene().getWindow();
        stage.setOnCloseRequest(e -> alert.setResult(ButtonType.OK));
        
        // السماح بتغيير الحجم
        stage.setResizable(true);
        
        // حساب وتحديد الحجم المناسب
        double[] dimensions = calculateOptimalSize(message);
        stage.setWidth(dimensions[0]);
        stage.setHeight(dimensions[1]);
        
        // تعيين الحد الأدنى
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(150);
        
        // إضافة معالج للأحداث
        stage.addEventHandler(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.ESCAPE) {
                event.consume();
                alert.setResult(ButtonType.OK);
                alert.close();
            }
        });
        
        Optional<ButtonType> result = alert.showAndWait();
    }
    
    private static DialogPane createDialogPane(String title, String message, Color accentColor, String confirmText) {
        DialogPane dialogPane = new DialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-padding: 20; -fx-border-color: black; -fx-border-width: 1;");
        
        HBox contentBox = new HBox(15);
        contentBox.setAlignment(Pos.TOP_LEFT);
        
        VBox iconBox = new VBox(createWarningIcon());
        iconBox.setAlignment(Pos.TOP_CENTER);
        iconBox.setPadding(new Insets(5, 0, 0, 0));
        
        VBox textBox = new VBox(10);
        textBox.setAlignment(Pos.TOP_LEFT);
        
        Text titleLabel = new Text(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLabel.setFill(accentColor);
        
        // حساب العرض المناسب للرسالة
        double[] dimensions = calculateOptimalSize(message);
        double wrappingWidth = dimensions[0] - 150; // 150 = مساحة الأيقونة + الهوامش
        
        Text messageLabel = new Text(message);
        messageLabel.setFont(Font.font("Segoe UI", 14));
        messageLabel.setWrappingWidth(wrappingWidth);
        
        // حساب الارتفاع الفعلي للنص
        double textHeight = messageLabel.getLayoutBounds().getHeight();
        double maxHeight = MAX_VISIBLE_LINES * LINE_HEIGHT;
        
        // إذا كان النص طويلاً، نضيف ScrollPane
        if (textHeight > maxHeight) {
            ScrollPane scrollPane = new ScrollPane();
            scrollPane.setContent(messageLabel);
            scrollPane.setFitToWidth(true);
            scrollPane.setFitToHeight(true);
            scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scrollPane.setStyle(
                "-fx-background: transparent;" +
                "-fx-background-color: transparent;" +
                "-fx-border-color: transparent;"
            );
            scrollPane.setMaxHeight(maxHeight);
            textBox.getChildren().addAll(titleLabel, scrollPane);
        } else {
            textBox.getChildren().addAll(titleLabel, messageLabel);
        }
        
        contentBox.getChildren().addAll(iconBox, textBox);
        dialogPane.setContent(contentBox);
        
        // إضافة بعض المسافات حول المحتوى
        VBox.setMargin(contentBox, new Insets(10, 10, 10, 10));
        
        ButtonType confirmButton = new ButtonType(confirmText, ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().addAll(confirmButton);
        
        // تخصيص الزر
        Button confirmBtn = (Button) dialogPane.lookupButton(confirmButton);
        if (confirmBtn != null) {
            styleButton(confirmBtn, accentColor);
            confirmBtn.setPrefWidth(90);
            confirmBtn.setPrefHeight(35);
            confirmBtn.setDefaultButton(true);
        }
        
        return dialogPane;
    }
    
    private static Text createWarningIcon() {
        Text icon = new Text("⚠️");
        icon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 32));
        icon.setFill(ORANGE_WARNING_NEUTRAL);
        return icon;
    }
    
    /**
     * حساب الحجم المناسب للنافذة بناءً على محتوى الرسالة
     */
    private static double[] calculateOptimalSize(String message) {
        String[] lines = message.split("\n");
        int maxLineLength = 0;
        
        // إيجاد أطول سطر
        for (String line : lines) {
            maxLineLength = Math.max(maxLineLength, line.length());
        }
        
        // حساب العرض: (أطول سطر × عرض الحرف) + الهوامش
        double width = maxLineLength * CHAR_WIDTH + 200; // 200 = مساحة الأيقونة + الهوامش
        
        // تحديد العرض ضمن الحدود المسموحة
        width = Math.min(Math.max(width, MIN_WIDTH), MAX_WIDTH);
        
        // حساب العرض الفعلي للنص بعد التغليف
        double availableTextWidth = width - 150;
        
        // تقدير عدد الأسطر بعد التغليف
        int estimatedLinesAfterWrapping = 0;
        for (String line : lines) {
            int charsInLine = line.length();
            int linesNeeded = (int) Math.ceil(charsInLine * CHAR_WIDTH / availableTextWidth);
            estimatedLinesAfterWrapping += Math.max(1, linesNeeded);
        }
        
        // حساب الارتفاع: (عدد الأسطر × ارتفاع السطر) + الهوامش
        double height = estimatedLinesAfterWrapping * LINE_HEIGHT + 150; // 150 = مساحة العنوان + الأزرار
        
        // تحديد الحد الأقصى للارتفاع
        double maxHeight = MAX_VISIBLE_LINES * LINE_HEIGHT + 150;
        if (height > maxHeight) {
            height = maxHeight; // سيظهر ScrollPane تلقائياً
        }
        
        // نضمن الحد الأدنى
        height = Math.max(height, 200);
        
        return new double[]{width, height};
    }
}