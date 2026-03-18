package controller.dialogs;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public abstract class BaseDialog {
    
    protected static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    protected static final Color ORANGE_DARK = Color.rgb(255, 140, 0);
    protected static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    protected static final Color RED_NEUTRAL = Color.rgb(220, 53, 69);
    protected static final Color GREEN_NEUTRAL = Color.rgb(40, 167, 69);
    protected static final Color ORANGE_WARNING_NEUTRAL = Color.rgb(255, 193, 7);
    
    protected static Node createMuscleIcon() {
        Text muscleIcon = new Text("💪");
        muscleIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 32));
        muscleIcon.setFill(ORANGE_PRIMARY);
        return muscleIcon;
    }
    
    public static String toRgbString(Color color) {
        return String.format("rgb(%d, %d, %d)", 
            (int)(color.getRed() * 255),
            (int)(color.getGreen() * 255), 
            (int)(color.getBlue() * 255));
    }
    
    public static void styleButton(Button button, Color bgColor, Color textColor) {
        button.setStyle(
            "-fx-background-color: " + toRgbString(bgColor) + ";" +
            "-fx-text-fill: " + toRgbString(textColor) + ";" +
            "-fx-background-radius: 5;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 20 8 20;" +
            "-fx-font-weight: bold;"
        );
    }
    
    public static void styleButton(Button button, Color bgColor) {
        styleButton(button, bgColor, Color.WHITE);
    }
}