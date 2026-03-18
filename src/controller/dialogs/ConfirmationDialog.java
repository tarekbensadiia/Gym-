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
import java.util.Optional;

public class ConfirmationDialog extends BaseDialog {
    
    private static final double MIN_WIDTH = 300;
    private static final double MAX_WIDTH = 600;
    private static final double CHAR_WIDTH = 7.5; // عرض الحرف بالبكسل
    private static final double LINE_HEIGHT = 22; // ارتفاع السطر بالبكسل
    private static final double MAX_VISIBLE_LINES = 8; // أقصى عدد أسطر قبل ظهور scroll
    
    public static boolean show(Stage owner, String title, String message) {
        return show(owner, title, message, "Confirm", "Cancel");
    }
    
    public static boolean show(Stage owner, String title, String message, String confirmText, String cancelText) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.initOwner(owner);
        alert.initModality(Modality.APPLICATION_MODAL);
        
        DialogPane dialogPane = createDialogPane(title, message, ORANGE_PRIMARY, confirmText, cancelText);
        alert.setDialogPane(dialogPane);
        
        Stage stage = (Stage) alert.getDialogPane().getScene().getWindow();
        stage.setOnCloseRequest(e -> alert.setResult(ButtonType.CANCEL));
        
        // السماح بتغيير الحجم
        stage.setResizable(true);
        
        // حساب وتحديد الحجم المناسب
        double[] dimensions = calculateOptimalSize(message);
        stage.setWidth(dimensions[0]);
        stage.setHeight(dimensions[1]);
        
        // تعيين الحد الأدنى
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(150);
        
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get().getText().equals(confirmText);
    }
    
    private static DialogPane createDialogPane(String title, String message, Color accentColor, 
                                               String confirmText, String cancelText) {
        DialogPane dialogPane = new DialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-padding: 20; -fx-border-color: black; -fx-border-width: 1;");
        
        HBox contentBox = new HBox(15);
        contentBox.setAlignment(Pos.TOP_LEFT);
        
        VBox iconBox = new VBox(createMuscleIcon());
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
        ButtonType cancelButton = new ButtonType(cancelText, ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogPane.getButtonTypes().addAll(confirmButton, cancelButton);
        
        // تخصيص الأزرار
        Button confirmBtn = (Button) dialogPane.lookupButton(confirmButton);
        if (confirmBtn != null) {
            styleButton(confirmBtn, accentColor);
            confirmBtn.setPrefWidth(90);
            confirmBtn.setPrefHeight(35);
        }
        
        Button cancelBtn = (Button) dialogPane.lookupButton(cancelButton);
        if (cancelBtn != null) {
            cancelBtn.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-color: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-radius: 5;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 8 20 8 20;" +
                "-fx-font-weight: bold;"
            );
            cancelBtn.setPrefWidth(90);
            cancelBtn.setPrefHeight(35);
        }
        
        return dialogPane;
    }
    
    /**
     * حساب الحجم المناسب للنافذة بناءً على محتوى الرسالة
     */
    private static double[] calculateOptimalSize(String message) {
        String[] lines = message.split("\n");
        int lineCount = lines.length;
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
    
    private static double calculateWrappingWidth(int messageLength, int lines) {
        int avgLineLength = messageLength / Math.max(lines, 1);
        
        // كل حرف ~ 7.5 بكسل
        double width = avgLineLength * CHAR_WIDTH + 150;
        
        // تحديد الحد الأدنى والأقصى
        width = Math.max(width, MIN_WIDTH);
        width = Math.min(width, MAX_WIDTH);
        
        return width;
    }
}