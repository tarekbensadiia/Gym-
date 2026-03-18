// ==================== ملف: controller/login.java (معدل لاستخدام 3 معاملات) ====================
package controller;

import controller.manager_dashboard;
import controller.receptionist_dashboard;
import util.SupabaseConnection;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.stage.StageStyle;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.util.Duration;
import javafx.scene.input.KeyCode;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;

import org.json.JSONObject;

public class login extends Application {

    // ألوان ثابتة
    private static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    
    private Stage primaryStage;
    
    // عناصر واجهة المستخدم
    private Label messageLabel;
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField visiblePasswordField;
    private Button loginButton;
    private ProgressIndicator loadingIndicator;
    
    // عناصر للتكييف مع الحجم
    private StackPane root;
    private VBox contentBox;
    private Text gymText;
    private Text powerText;
    private Text muscleIcon;
    private Text loginTitle;
    private VBox loginCard;
    private HBox logoContainer;
    private HBox underlineBox;
    private StackPane iconContainer;
    private VBox fieldsBox;
    private VBox bottomBox;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.initStyle(StageStyle.DECORATED);
        primaryStage.setTitle("GYM POWER PRO - Login");

        // ========== الحاوية الرئيسية ==========
        root = new StackPane();
        
        // خلفية متدرجة أنيقة
        Stop[] stops = new Stop[] {
            new Stop(0, Color.rgb(248, 249, 250)),
            new Stop(1, Color.rgb(255, 255, 255))
        };
        LinearGradient gradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops);
        root.setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, Insets.EMPTY)));

        // ========== عناصر زخرفية في الخلفية ==========
        Pane backgroundPane = new Pane();
        
        Circle circle1 = new Circle(100, 100, 150);
        circle1.setFill(Color.rgb(255, 107, 53, 0.03));
        
        Circle circle2 = new Circle(800, 400, 200);
        circle2.setFill(Color.rgb(54, 162, 235, 0.03));
        
        Circle circle3 = new Circle(300, 500, 100);
        circle3.setFill(Color.rgb(255, 215, 0, 0.03));
        
        backgroundPane.getChildren().addAll(circle1, circle2, circle3);
        root.getChildren().add(backgroundPane);

        // ========== الحاوية الرئيسية للمحتوى ==========
        contentBox = new VBox();
        contentBox.setAlignment(Pos.CENTER);
        contentBox.setPadding(new Insets(20));
        contentBox.setMinHeight(670);
        contentBox.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // ========== القسم العلوي (الشعار المتحرك) ==========
        VBox topBox = new VBox(15);
        topBox.setAlignment(Pos.CENTER);
        topBox.setPadding(new Insets(20, 0, 5, 0));
        topBox.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        logoContainer = new HBox(15);
        logoContainer.setAlignment(Pos.CENTER);
        logoContainer.setPadding(new Insets(10));

        // نص GYM
        gymText = new Text("GYM");
        gymText.setFont(Font.font("Montserrat", FontWeight.EXTRA_BOLD, 65));
        
        Stop[] gymStops = new Stop[] {
            new Stop(0, Color.rgb(40, 40, 40)),
            new Stop(1, Color.rgb(80, 80, 80))
        };
        LinearGradient gymGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, gymStops);
        gymText.setFill(gymGradient);
        
        DropShadow gymShadow = new DropShadow();
        gymShadow.setColor(Color.rgb(0, 0, 0, 0.3));
        gymShadow.setRadius(10);
        gymShadow.setOffsetX(3);
        gymShadow.setOffsetY(3);
        gymText.setEffect(gymShadow);

        // نص POWER
        powerText = new Text("POWER");
        powerText.setFont(Font.font("Montserrat", FontWeight.BLACK, 65));
        
        Stop[] fireStops = new Stop[] {
            new Stop(0, Color.rgb(255, 100, 0)),
            new Stop(0.5, Color.rgb(255, 150, 0)),
            new Stop(1, Color.rgb(255, 200, 0))
        };
        LinearGradient fireGradient = new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, fireStops);
        powerText.setFill(fireGradient);
        
        DropShadow powerGlow = new DropShadow();
        powerGlow.setColor(Color.rgb(255, 100, 0, 0.5));
        powerGlow.setRadius(20);
        powerGlow.setSpread(0.3);
        powerText.setEffect(powerGlow);

        // ========== أيقونة العضلة ==========
        muscleIcon = new Text("💪");
        muscleIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 80));
        
        Stop[] muscleStops = new Stop[] {
            new Stop(0, Color.rgb(255, 100, 0)),
            new Stop(0.5, Color.rgb(255, 150, 0)),
            new Stop(1, Color.rgb(255, 200, 0))
        };
        LinearGradient muscleGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, muscleStops);
        muscleIcon.setFill(muscleGradient);
        
        DropShadow muscleShadow = new DropShadow();
        muscleShadow.setColor(Color.rgb(255, 100, 0, 0.5));
        muscleShadow.setRadius(15);
        muscleShadow.setOffsetX(3);
        muscleShadow.setOffsetY(3);
        muscleIcon.setEffect(muscleShadow);
        
        applyMuscleEmojiAnimation(muscleIcon);

        logoContainer.getChildren().addAll(gymText, powerText, muscleIcon);

        // خط تحت الشعار
        underlineBox = new HBox();
        underlineBox.setAlignment(Pos.CENTER);
        underlineBox.setMaxWidth(250);
        underlineBox.setMinHeight(4);
        underlineBox.setStyle(
            "-fx-background-color: linear-gradient(to right, transparent, #FF6B35, #FFD93D, #FF8C5A, #FF6B35, transparent);" +
            "-fx-background-radius: 2;" +
            "-fx-effect: dropshadow(gaussian, rgba(255,107,53,0.3), 10, 0, 0, 2);"
        );

        topBox.getChildren().addAll(logoContainer, underlineBox);

        // ========== قسم تسجيل الدخول ==========
        HBox centerWrapper = new HBox();
        centerWrapper.setAlignment(Pos.CENTER);
        centerWrapper.setPadding(new Insets(10, 0, 10, 0));
        HBox.setHgrow(centerWrapper, Priority.ALWAYS);

        loginCard = new VBox(15);
        loginCard.setAlignment(Pos.CENTER);
        loginCard.setMaxWidth(450);
        loginCard.setMinWidth(300);
        loginCard.setPadding(new Insets(30, 35, 35, 35));
        
        DropShadow cardShadow = new DropShadow();
        cardShadow.setColor(Color.rgb(0, 0, 0, 0.08));
        cardShadow.setRadius(20);
        cardShadow.setOffsetY(8);
        cardShadow.setSpread(0.1);
        loginCard.setEffect(cardShadow);
        
        loginCard.setStyle(
            "-fx-background-color: rgba(255, 255, 255, 0.95);" +
            "-fx-background-radius: 25;" +
            "-fx-border-color: rgba(255, 107, 53, 0.2);" +
            "-fx-border-radius: 25;" +
            "-fx-border-width: 1;"
        );

        // أيقونة المستخدم
        iconContainer = new StackPane();
        iconContainer.setMaxSize(70, 70);
        iconContainer.setMinSize(70, 70);
        
        Stop[] iconStops = new Stop[] {
            new Stop(0, Color.rgb(255, 107, 53)),
            new Stop(1, Color.rgb(255, 160, 122))
        };
        LinearGradient iconGradient = new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, iconStops);
        BackgroundFill iconFill = new BackgroundFill(iconGradient, new CornerRadii(35), Insets.EMPTY);
        Background iconBackground = new Background(iconFill);
        iconContainer.setBackground(iconBackground);
        
        DropShadow iconShadow = new DropShadow();
        iconShadow.setColor(Color.rgb(255, 107, 53, 0.4));
        iconShadow.setRadius(12);
        iconShadow.setOffsetY(4);
        iconContainer.setEffect(iconShadow);

        Text userIcon = new Text("👤");
        userIcon.setFont(Font.font("Segoe UI Emoji", 32));
        userIcon.setFill(Color.WHITE);
        iconContainer.getChildren().add(userIcon);

        loginTitle = new Text("Login");
        loginTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        loginTitle.setFill(Color.rgb(33, 37, 41));

        // ========== رسالة الخطأ ==========
        messageLabel = new Label("");
        messageLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        messageLabel.setTextFill(Color.RED);
        messageLabel.setWrapText(true);
        messageLabel.setAlignment(Pos.CENTER);
        messageLabel.setMaxWidth(350);
        messageLabel.setVisible(false);

        // حقول الإدخال
        fieldsBox = new VBox(12);
        fieldsBox.setMaxWidth(400);
        fieldsBox.setMinWidth(250);

        // Username field
        VBox usernameFieldBox = new VBox(3);
        Label usernameLabel = new Label("Username");
        usernameLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        usernameLabel.setTextFill(Color.rgb(73, 80, 87));
        
        HBox usernameInputBox = new HBox();
        usernameInputBox.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 12;" +
            "-fx-border-width: 1;"
        );
        
        Label usernameIcon = new Label("👤");
        usernameIcon.setFont(Font.font("Segoe UI Emoji", 14));
        usernameIcon.setPadding(new Insets(0, 8, 0, 0));
        
        usernameField = new TextField();
        usernameField.setPromptText("Enter username");
        usernameField.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border: none;" +
            "-fx-padding: 10 5;" +
            "-fx-font-size: 13;" +
            "-fx-font-family: 'Segoe UI';"
        );
        usernameField.setPrefWidth(280);
        HBox.setHgrow(usernameField, Priority.ALWAYS);
        
        usernameInputBox.getChildren().addAll(usernameIcon, usernameField);
        usernameFieldBox.getChildren().addAll(usernameLabel, usernameInputBox);

        // Password field مع زر إظهار/إخفاء
        VBox passwordFieldBox = new VBox(3);
        Label passwordLabel = new Label("Password");
        passwordLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        passwordLabel.setTextFill(Color.rgb(73, 80, 87));
        
        HBox passwordInputBox = new HBox();
        passwordInputBox.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 12;" +
            "-fx-border-width: 1;"
        );
        passwordInputBox.setAlignment(Pos.CENTER_LEFT);
        
        Label passwordIcon = new Label("🔒");
        passwordIcon.setFont(Font.font("Segoe UI Emoji", 14));
        passwordIcon.setPadding(new Insets(0, 8, 0, 0));
        
        // حقل كلمة المرور المخفي
        passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");
        passwordField.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border: none;" +
            "-fx-padding: 10 5;" +
            "-fx-font-size: 13;" +
            "-fx-font-family: 'Segoe UI';"
        );
        passwordField.setPrefWidth(220);
        HBox.setHgrow(passwordField, Priority.ALWAYS);
        
        // حقل كلمة المرور الظاهر (نص عادي)
        visiblePasswordField = new TextField();
        visiblePasswordField.setPromptText("Enter password");
        visiblePasswordField.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border: none;" +
            "-fx-padding: 10 5;" +
            "-fx-font-size: 13;" +
            "-fx-font-family: 'Segoe UI';"
        );
        visiblePasswordField.setPrefWidth(220);
        HBox.setHgrow(visiblePasswordField, Priority.ALWAYS);
        visiblePasswordField.setVisible(false);
        visiblePasswordField.setManaged(false);
        
        // ربط قيم الحقلين
        passwordField.textProperty().bindBidirectional(visiblePasswordField.textProperty());
        
        // زر إظهار/إخفاء كلمة المرور
        Button showPasswordButton = new Button("👁");
        showPasswordButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-cursor: hand;" +
            "-fx-font-size: 14;" +
            "-fx-padding: 5;"
        );
        showPasswordButton.setOnAction(e -> {
            if (passwordField.isVisible()) {
                passwordField.setVisible(false);
                passwordField.setManaged(false);
                visiblePasswordField.setVisible(true);
                visiblePasswordField.setManaged(true);
                visiblePasswordField.requestFocus();
                showPasswordButton.setText("👁️‍🗨️");
            } else {
                passwordField.setVisible(true);
                passwordField.setManaged(true);
                visiblePasswordField.setVisible(false);
                visiblePasswordField.setManaged(false);
                passwordField.requestFocus();
                showPasswordButton.setText("👁");
            }
        });
        
        passwordInputBox.getChildren().addAll(passwordIcon, passwordField, visiblePasswordField, showPasswordButton);
        passwordFieldBox.getChildren().addAll(passwordLabel, passwordInputBox);

        fieldsBox.getChildren().addAll(usernameFieldBox, passwordFieldBox);

        // ========== زر تسجيل الدخول ==========
        loginButton = new Button("Sign In");
        loginButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(45);
        loginButton.setMinWidth(200);
        
        loginButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 12;" +
            "-fx-cursor: hand;" +
            "-fx-border: none;"
        );
        
        DropShadow buttonShadow = new DropShadow();
        buttonShadow.setColor(Color.rgb(255, 140, 0, 0.5));
        buttonShadow.setRadius(10);
        buttonShadow.setOffsetY(4);
        loginButton.setEffect(buttonShadow);
        
        loginButton.setOnMouseEntered(e -> {
            loginButton.setStyle(
                "-fx-background-color: #FFA500;" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 12;" +
                "-fx-cursor: hand;" +
                "-fx-border: none;"
            );
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(Color.rgb(255, 140, 0, 0.6));
            hoverShadow.setRadius(12);
            hoverShadow.setOffsetY(5);
            loginButton.setEffect(hoverShadow);
        });
        
        loginButton.setOnMouseExited(e -> {
            loginButton.setStyle(
                "-fx-background-color: #FF8C00;" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 12;" +
                "-fx-cursor: hand;" +
                "-fx-border: none;"
            );
            loginButton.setEffect(buttonShadow);
        });

        // ========== إضافة التنقل باستخدام Enter ==========
        setupEnterKeyNavigation();

        // مؤشر التحميل
        loadingIndicator = new ProgressIndicator();
        loadingIndicator.setVisible(false);
        loadingIndicator.setMaxSize(25, 25);
        loadingIndicator.setStyle("-fx-progress-color: #FF8C00;");

        // ========== حدث تسجيل الدخول مع Supabase ==========
        loginButton.setOnAction(e -> performLogin());

        // تجميع بطاقة تسجيل الدخول
        HBox buttonBox = new HBox(10, loginButton, loadingIndicator);
        buttonBox.setAlignment(Pos.CENTER);
        
        loginCard.getChildren().addAll(
            iconContainer,
            loginTitle,
            messageLabel,
            fieldsBox,
            buttonBox
        );

        centerWrapper.getChildren().add(loginCard);

        // ========== Footer بسيط جداً ==========
        bottomBox = new VBox(10);
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setPadding(new Insets(0, 0, 15, 0));

        Text copyrightText = new Text("© 2024 GYM POWER PRO");
        copyrightText.setFont(Font.font("Segoe UI", 11));
        copyrightText.setFill(Color.rgb(173, 181, 189));
        
        bottomBox.getChildren().add(copyrightText);

        // ترتيب المحتوى
        contentBox.getChildren().addAll(topBox, centerWrapper, bottomBox);
        VBox.setVgrow(centerWrapper, Priority.ALWAYS);
        
        root.getChildren().add(contentBox);

        // إنشاء المشهد
        Scene scene = new Scene(root, 650, 780);
        
        // ========== إضافة مستمع لتغيير حجم النافذة ==========
        scene.widthProperty().addListener(new ChangeListener<Number>() {
            @Override
            public void changed(ObservableValue<? extends Number> observable, Number oldValue, Number newValue) {
                adjustLayout(newValue.doubleValue(), scene.getHeight());
            }
        });
        
        scene.heightProperty().addListener(new ChangeListener<Number>() {
            @Override
            public void changed(ObservableValue<? extends Number> observable, Number oldValue, Number newValue) {
                adjustLayout(scene.getWidth(), newValue.doubleValue());
            }
        });
        
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(100);
        primaryStage.setMinHeight(100);
        primaryStage.setMaxWidth(10000);
        primaryStage.setMaxHeight(10000);
        primaryStage.setResizable(true);
        primaryStage.show();

        // تأثير الظهور
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), root);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();
    }
    
    /**
     * تعديل تخطيط الواجهة بناءً على حجم النافذة
     */
    private void adjustLayout(double width, double height) {
        // حساب عامل التكبير بناءً على الحجم
        double scaleFactor = Math.min(width / 650, height / 780);
        scaleFactor = Math.max(0.15, Math.min(scaleFactor, 15.0));
        
        // تعديل أحجام الخطوط
        int baseFontSize = (int)(22 * scaleFactor);
        int smallFontSize = (int)(12 * scaleFactor);
        int largeFontSize = (int)(65 * scaleFactor);
        int iconSize = (int)(70 * scaleFactor);
        
        // تعديل الشعار
        gymText.setFont(Font.font("Montserrat", FontWeight.EXTRA_BOLD, Math.max(10, largeFontSize)));
        powerText.setFont(Font.font("Montserrat", FontWeight.BLACK, Math.max(10, largeFontSize)));
        muscleIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, Math.max(15, largeFontSize + 15)));
        
        // تعديل عنوان Login
        loginTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(10, baseFontSize)));
        
        // تعديل أيقونة المستخدم
        iconContainer.setMaxSize(Math.max(30, iconSize), Math.max(30, iconSize));
        iconContainer.setMinSize(Math.max(30, iconSize), Math.max(30, iconSize));
        
        // تعديل رسالة الخطأ
        messageLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, Math.max(8, smallFontSize)));
        
        // تعديل حقول الإدخال
        usernameField.setStyle("-fx-background-color: transparent; -fx-border: none; -fx-padding: " + 
                              (int)(10 * scaleFactor) + " 5; -fx-font-size: " + Math.max(8, (int)(13 * scaleFactor)) + ";");
        passwordField.setStyle("-fx-background-color: transparent; -fx-border: none; -fx-padding: " + 
                              (int)(10 * scaleFactor) + " 5; -fx-font-size: " + Math.max(8, (int)(13 * scaleFactor)) + ";");
        visiblePasswordField.setStyle("-fx-background-color: transparent; -fx-border: none; -fx-padding: " + 
                                     (int)(10 * scaleFactor) + " 5; -fx-font-size: " + Math.max(8, (int)(13 * scaleFactor)) + ";");
        
        // تعديل زر تسجيل الدخول
        loginButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, Math.max(8, (int)(16 * scaleFactor))));
        loginButton.setPrefHeight(Math.max(25, 45 * scaleFactor));
        
        // تعديل التباعد
        int spacing = (int)(15 * scaleFactor);
        loginCard.setSpacing(Math.max(5, spacing));
        fieldsBox.setSpacing(Math.max(5, (int)(12 * scaleFactor)));
        
        // تعديل الحشو
        loginCard.setPadding(new Insets(
            Math.max(5, 30 * scaleFactor),
            Math.max(5, 35 * scaleFactor),
            Math.max(5, 35 * scaleFactor),
            Math.max(5, 35 * scaleFactor)
        ));
        
        // إخفاء/إظهار العناصر حسب الحجم
        if (width < 300 || height < 400) {
            // حجم صغير جداً - إخفاء بعض العناصر
            muscleIcon.setVisible(false);
            underlineBox.setVisible(false);
            iconContainer.setVisible(false);
            bottomBox.setVisible(false);
            messageLabel.setVisible(false);
            
            // تعديل عرض حقول الإدخال
            usernameField.setPrefWidth(width - 60);
            passwordField.setPrefWidth(width - 60);
            visiblePasswordField.setPrefWidth(width - 60);
            
        } else if (width < 500 || height < 600) {
            // حجم متوسط - إظهار العناصر الأساسية فقط
            muscleIcon.setVisible(true);
            underlineBox.setVisible(true);
            iconContainer.setVisible(true);
            bottomBox.setVisible(true);
            
            if (width < 400 || height < 500) {
                messageLabel.setVisible(false);
            } else {
                messageLabel.setVisible(true);
            }
            
        } else {
            // حجم كبير - إظهار كل شيء
            muscleIcon.setVisible(true);
            underlineBox.setVisible(true);
            iconContainer.setVisible(true);
            bottomBox.setVisible(true);
            messageLabel.setVisible(true);
        }
        
        // تعديل عرض بطاقة تسجيل الدخول
        loginCard.setMaxWidth(Math.min(450, width - 40));
        loginCard.setMinWidth(Math.min(300, width - 40));
        
        // تعديل عرض حقل اسم المستخدم
        usernameField.setPrefWidth(Math.min(280, width - 80));
        
        // تحديث التخطيط
        contentBox.requestLayout();
    }
    
    /**
     * إعداد التنقل بين الحقول باستخدام زر Enter
     */
    private void setupEnterKeyNavigation() {
        usernameField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                if (passwordField.isVisible()) {
                    passwordField.requestFocus();
                } else {
                    visiblePasswordField.requestFocus();
                }
                event.consume();
            }
        });
        
        passwordField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                performLogin();
                event.consume();
            }
        });
        
        visiblePasswordField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                performLogin();
                event.consume();
            }
        });
    }
    
    /**
     * تنفيذ عملية تسجيل الدخول باستخدام RPC
     */
    private void performLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        
        // إخفاء رسالة الخطأ السابقة
        messageLabel.setVisible(false);
        
        if (username.isEmpty()) {
            showMessage("Please enter username", true);
            usernameField.requestFocus();
            return;
        }
        
        if (password.isEmpty()) {
            showMessage("Please enter password", true);
            if (passwordField.isVisible()) {
                passwordField.requestFocus();
            } else {
                visiblePasswordField.requestFocus();
            }
            return;
        }
        
        // إظهار مؤشر التحميل وتعطيل الزر
        loadingIndicator.setVisible(true);
        loginButton.setDisable(true);
        loginButton.setText("Logging in...");
        
        // تخزين القيم في متغيرات final
        final String finalUsername = username;
        final String finalPassword = password;
        
        // تشغيل عملية تسجيل الدخول في خيط منفصل
        new Thread(() -> {
            try {
                // استدعاء RPC للمصادقة
                JSONObject params = new JSONObject();
                params.put("p_username", finalUsername);
                params.put("p_password", finalPassword);
                
                JSONObject result = SupabaseConnection.callRPC("login_user", params);
                
                System.out.println("Login result: " + (result != null ? result.toString() : "null"));
                
                final JSONObject finalResult = result;
                
                // تحديث واجهة المستخدم
                javafx.application.Platform.runLater(() -> {
                    loadingIndicator.setVisible(false);
                    loginButton.setDisable(false);
                    loginButton.setText("Sign In");
                    
                    if (finalResult != null && finalResult.has("success") && finalResult.getBoolean("success")) {
                        // تسجيل الدخول ناجح
                        try {
                            int userId = finalResult.getInt("user_id");
                            int gymId = finalResult.getInt("gym_id");
                            String fullName = finalResult.optString("full_name", finalUsername);
                            String role = finalResult.getString("role");
                            
                            System.out.println("Login successful - User ID: " + userId + 
                                             ", Gym ID: " + gymId + 
                                             ", Role: " + role);
                            
                            // الانتقال إلى الصفحة المناسبة حسب الدور
                            if ("admin".equals(role) || "manager".equals(role)) {
                                try {
                                    manager_dashboard dashboard = new manager_dashboard();
                                    dashboard.setUserData(userId, gymId, finalUsername);
                                    Stage dashboardStage = new Stage();
                                    dashboard.start(dashboardStage);
                                    primaryStage.close();
                                } catch (Exception ex) {
                                    showMessage("Error opening manager dashboard: " + ex.getMessage(), true);
                                    ex.printStackTrace();
                                }
                            } 
                            else if ("receptionist".equals(role)) {
                                try {
                                    receptionist_dashboard dashboard = new receptionist_dashboard();
                                    dashboard.setUserData(userId, gymId, finalUsername);
                                    Stage dashboardStage = new Stage();
                                    dashboard.start(dashboardStage);
                                    primaryStage.close();
                                } catch (Exception ex) {
                                    showMessage("Error opening receptionist dashboard: " + ex.getMessage(), true);
                                    ex.printStackTrace();
                                }
                            }
                            else if ("trainer".equals(role)) {
                                showMessage("Trainer dashboard coming soon...", false);
                            }
                            else if ("subscriber".equals(role)) {
                                showMessage("Subscriber portal coming soon...", false);
                            }
                            else {
                                showMessage("Unknown role: " + role, true);
                            }
                        } catch (Exception ex) {
                            showMessage("Error processing login data: " + ex.getMessage(), true);
                            ex.printStackTrace();
                        }
                    } else {
                        String errorMsg = "Invalid username or password";
                        if (finalResult != null) {
                            if (finalResult.has("message")) {
                                errorMsg = finalResult.getString("message");
                            } else if (finalResult.has("error")) {
                                errorMsg = finalResult.getString("error");
                            }
                        }
                        showMessage(errorMsg, true);
                        usernameField.requestFocus();
                        usernameField.selectAll();
                    }
                });
                
            } catch (Exception ex) {
                final Exception finalEx = ex;
                javafx.application.Platform.runLater(() -> {
                    loadingIndicator.setVisible(false);
                    loginButton.setDisable(false);
                    loginButton.setText("Sign In");
                    showMessage("Connection error: " + finalEx.getMessage(), true);
                    finalEx.printStackTrace();
                });
            }
        }).start();
    }
    
    /**
     * عرض رسالة في الصفحة نفسها
     */
    private void showMessage(String message, boolean isError) {
        messageLabel.setText(message);
        if (isError) {
            messageLabel.setTextFill(Color.RED);
        } else {
            messageLabel.setTextFill(Color.GREEN);
        }
        messageLabel.setVisible(true);
        
        FadeTransition ft = new FadeTransition(Duration.millis(300), messageLabel);
        ft.setFromValue(0.5);
        ft.setToValue(1.0);
        ft.setCycleCount(2);
        ft.setAutoReverse(true);
        ft.play();
    }
    
    private void applyMuscleEmojiAnimation(Text muscleIcon) {
        ScaleTransition scaleTransition = new ScaleTransition(Duration.seconds(1.2), muscleIcon);
        scaleTransition.setToX(1.15);
        scaleTransition.setToY(1.15);
        scaleTransition.setCycleCount(ScaleTransition.INDEFINITE);
        scaleTransition.setAutoReverse(true);
        scaleTransition.setInterpolator(Interpolator.EASE_BOTH);
        
        RotateTransition rotateTransition = new RotateTransition(Duration.seconds(1.5), muscleIcon);
        rotateTransition.setByAngle(5);
        rotateTransition.setCycleCount(RotateTransition.INDEFINITE);
        rotateTransition.setAutoReverse(true);
        rotateTransition.setInterpolator(Interpolator.EASE_BOTH);
        
        TranslateTransition translateTransition = new TranslateTransition(Duration.seconds(1.2), muscleIcon);
        translateTransition.setByY(-5);
        translateTransition.setCycleCount(TranslateTransition.INDEFINITE);
        translateTransition.setAutoReverse(true);
        translateTransition.setInterpolator(Interpolator.EASE_BOTH);
        
        ParallelTransition parallelTransition = new ParallelTransition(
            muscleIcon, 
            scaleTransition, 
            rotateTransition, 
            translateTransition
        );
        parallelTransition.play();
    }

    public static void main(String[] args) {
        launch(args);
    }
}