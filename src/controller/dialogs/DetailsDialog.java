package controller.dialogs;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class DetailsDialog extends BaseDialog {
    
    private static final double MIN_WIDTH = 350;
    private static final double MIN_HEIGHT = 200;
    private static final double MAX_WIDTH = 800; // أقصى عرض قبل إضافة scroll
    private static final double MAX_HEIGHT = 600; // أقصى ارتفاع قبل إضافة scroll
    private static final double CHAR_WIDTH = 7.5; // عرض الحرف بالبكسل (لخط 14)
    private static final double LINE_HEIGHT = 22; // ارتفاع السطر بالبكسل
    
    public static void show(Stage owner, String title, String content) {
        // حساب الحجم الأمثل
        double[] dimensions = calculateOptimalSize(content);
        double width = dimensions[0];
        double height = dimensions[1];
        
        show(owner, title, content, width, height);
    }
    
    public static void show(Stage owner, String title, String content, double width, double height) {
        Stage detailsStage = new Stage();
        detailsStage.initModality(Modality.APPLICATION_MODAL);
        detailsStage.initOwner(owner);
        detailsStage.setTitle(title);
        detailsStage.initStyle(StageStyle.DECORATED);
        
        detailsStage.setResizable(true);
        
        // تعيين الحجم المحسوب مع الحدود
        detailsStage.setWidth(Math.min(width, MAX_WIDTH));
        detailsStage.setHeight(Math.min(height, MAX_HEIGHT));
        
        detailsStage.setMinWidth(MIN_WIDTH);
        detailsStage.setMinHeight(MIN_HEIGHT);
        
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20, 20, 20, 20));
        root.setStyle("-fx-background-color: white; -fx-border-color: black; -fx-border-width: 1;");
        
        // الهيدر في الأعلى
        HBox headerBox = new HBox(12);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setPadding(new Insets(0, 0, 15, 0));
        headerBox.getChildren().addAll(createMuscleIcon(), createTitleLabel(title));
        root.setTop(headerBox);
        
        // محتوى النص
        Text textContent = new Text(content);
        textContent.setFont(Font.font("Segoe UI", 14));
        
        // حساب العرض الفعلي المتاح للنص
        double availableWidth = Math.min(width, MAX_WIDTH) - 100; // 100 = هوامش + مساحة للإزاحة
        textContent.setWrappingWidth(availableWidth);
        
        // حاوية للنص مع إزاحة لليمين
        HBox contentContainer = new HBox();
        contentContainer.setAlignment(Pos.TOP_LEFT);
        contentContainer.setPadding(new Insets(0, 0, 0, 40));
        contentContainer.getChildren().add(textContent);
        
        // حساب الارتفاع الفعلي للنص بعد التغليف
        double textHeight = textContent.getLayoutBounds().getHeight();
        double maxContentHeight = MAX_HEIGHT - 150; // 150 = مساحة الهيدر والأزرار
        
        // إذا كان النص طويلاً، نضيف ScrollPane
        if (textHeight > maxContentHeight) {
            ScrollPane scrollPane = new ScrollPane();
            scrollPane.setContent(contentContainer);
            scrollPane.setFitToWidth(true);
            scrollPane.setFitToHeight(true);
            scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scrollPane.setStyle(
                "-fx-background: transparent;" +
                "-fx-background-color: transparent;" +
                "-fx-border-color: transparent;"
            );
            root.setCenter(scrollPane);
        } else {
            root.setCenter(contentContainer);
        }
        
        // زر OK في الأسفل يمين
        Button okButton = createOkButton();
        okButton.setOnAction(e -> detailsStage.close());
        okButton.setPrefWidth(90);
        okButton.setPrefHeight(35);
        
        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setPadding(new Insets(15, 20, 3, 0));
        buttonBox.getChildren().add(okButton);
        root.setBottom(buttonBox);
        
        // التعامل مع مفتاح ESC
        detailsStage.addEventHandler(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                detailsStage.close();
            }
        });
        
        Scene scene = new Scene(root, Math.min(width, MAX_WIDTH), Math.min(height, MAX_HEIGHT));
        detailsStage.setScene(scene);
        detailsStage.showAndWait();
    }
    
    /**
     * حساب الحجم المناسب للنافذة بدقة
     */
    private static double[] calculateOptimalSize(String content) {
        String[] lines = content.split("\n");
        int lineCount = lines.length;
        int maxLineLength = 0;
        
        // إيجاد أطول سطر
        for (String line : lines) {
            maxLineLength = Math.max(maxLineLength, line.length());
        }
        
        // حساب العرض: (أطول سطر × عرض الحرف) + الهوامش + مساحة الإزاحة
        double contentWidth = maxLineLength * CHAR_WIDTH + 140; // 140 = هوامش + إزاحة
        
        // لا ندع العرض يتجاوز الحد الأقصى
        contentWidth = Math.min(contentWidth, MAX_WIDTH);
        
        // حساب الارتفاع بناءً على عدد السطور
        double contentHeight = lineCount * LINE_HEIGHT + 150; // 150 = الهيدر + الأزرار
        
        // إذا كان العرض المحدد سيسبب تغليفاً للأسطر الطويلة، نعيد حساب الارتفاع
        double availableWidthForText = contentWidth - 100;
        int estimatedLinesAfterWrapping = 0;
        
        for (String line : lines) {
            // تقدير عدد الأسطر بعد التغليف
            int charsInLine = line.length();
            int linesNeeded = (int) Math.ceil(charsInLine * CHAR_WIDTH / availableWidthForText);
            estimatedLinesAfterWrapping += Math.max(1, linesNeeded);
        }
        
        // استخدام التقدير الأعلى للارتفاع
        contentHeight = Math.max(
            contentHeight,
            estimatedLinesAfterWrapping * LINE_HEIGHT + 150
        );
        
        // لا ندع الارتفاع يتجاوز الحد الأقصى
        contentHeight = Math.min(contentHeight, MAX_HEIGHT);
        
        // نضمن عدم التصغير أكثر من اللازم
        contentWidth = Math.max(contentWidth, MIN_WIDTH);
        contentHeight = Math.max(contentHeight, MIN_HEIGHT);
        
        return new double[]{contentWidth, contentHeight};
    }
    
    private static Text createTitleLabel(String title) {
        Text titleLabel = new Text(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        titleLabel.setFill(ORANGE_PRIMARY);
        return titleLabel;
    }
    
    private static Button createOkButton() {
        Button okButton = new Button("OK");
        styleButton(okButton, ORANGE_PRIMARY);
        return okButton;
    }
}