// ==================== ملف: controller/add_person/BaseAddPerson.java (معدل بنظام الكارد المتطور) ====================
package controller.add_person;

// أضف هذه السطور مع الاستيرادات الموجودة في أعلى الملف
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Modality;
import controller.dialogs.*;
import javafx.application.Application;
import javafx.application.Platform;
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
import javafx.animation.RotateTransition;
import javafx.util.Duration;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;
import javafx.stage.WindowEvent;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;

// استيراد مكتبات البطاقات الذكية
import javax.smartcardio.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public abstract class BaseAddPerson extends Application {

    // ==================== الألوان الثابتة ====================
    protected static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    protected static final Color ORANGE_DARK = Color.rgb(255, 140, 0);
    protected static final Color ORANGE_LIGHT = Color.rgb(255, 160, 122);
    protected static final Color GRAY_LIGHT = Color.rgb(248, 249, 250);
    protected static final Color GRAY_MEDIUM = Color.rgb(233, 236, 239);
    protected static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    protected static final Color ERROR_RED = Color.rgb(220, 53, 69);
    protected static final Color SUCCESS_GREEN = Color.rgb(40, 167, 69);
    protected static final Color BLUE_INFO = Color.rgb(23, 162, 184);
    protected static final Color RED_DANGER = Color.rgb(220, 53, 69);

    // ==================== ثوابت Supabase ====================
    protected static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    protected static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");

    // ==================== بيانات المستخدم ====================
    protected int currentUserId;
    protected int currentGymId;
    protected String currentUsername;

    // ==================== حقول الإدخال المشتركة ====================
    protected TextField fullNameField;
    protected TextField emailField, phoneField;
    protected ComboBox<Integer> yearCombo;
    protected ComboBox<String> monthCombo;
    protected ComboBox<Integer> dayCombo;
    protected Label phoneLabel, emailLabel, fullNameLabel, birthDateLabel;
    
    // ==================== حقول الكارد (بنظام متطور) ====================
    protected TextField cardCodeField;
    protected Button scanCardButton;
    protected Label cardPreviewLabel;
    
    // ==================== متغيرات قارئ البطاقات (نظام متطور) ====================
    private ExecutorService cardReaderExecutor;
    private volatile boolean isScanning = false;
    private Future<?> cardReadingFuture;
    
    protected Stage primaryStage;
    
    // ==================== متغيرات التعديل ====================
    protected int editId = -1;
    protected String editType = "";
    protected boolean isEditMode = false;
    
    // ==================== متغيرات تخزين البيانات المسترجعة ====================
    protected int loadedPersonId = -1;
    protected int loadedEmployeeId = -1;
    protected int loadedWorkScheduleId = -1;
    protected int loadedUserId = -1;
    
    // ==================== متغيرات الحالة ====================
    protected boolean hasUnsavedData = false;
    protected Runnable onHiddenCallback;
    protected boolean isUpdating = false;

    // ==================== Regex للتحقق ====================
    protected static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    protected static final Pattern EMAIL_PATTERN = Pattern.compile(EMAIL_REGEX);
    protected static final String NAME_REGEX = "^[\\p{L}\\s]+$";
    protected static final Pattern NAME_PATTERN = Pattern.compile(NAME_REGEX);
    protected static final String PHONE_REGEX = "^\\+?[0-9]+$";
    protected static final Pattern PHONE_PATTERN = Pattern.compile(PHONE_REGEX);

    // ==================== أسماء الأشهر ====================
    protected final String[] MONTHS = {
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    };

    // ==================== دوال مجردة ====================
    protected abstract String getTitle();
    protected abstract String getPersonType();
    protected abstract String getIcon();
    protected abstract void addSpecificFields(GridPane formGrid, int rowCounter);
    protected abstract boolean validateSpecificFields();
    protected abstract void saveToDatabase();
    protected abstract void loadDataForEdit();

    // ==================== دوال تعيين البيانات ====================
    public void setUserData(int userId, int gymId, String username) {
        this.currentUserId = userId;
        this.currentGymId = gymId;
        this.currentUsername = username;
    }

    public void setEditId(int id, String type) {
        this.editId = id;
        this.editType = type;
        this.isEditMode = true;
        System.out.println("Edit mode activated: ID=" + id + ", Type=" + type);
    }

    public void setOnHidden(Runnable callback) {
        this.onHiddenCallback = callback;
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.initStyle(StageStyle.DECORATED);
        primaryStage.setTitle(getTitle());

        BorderPane root = createRootPane();
        VBox contentBox = createContentBox();
        
        HBox headerBox = createHeader();
        VBox personCard = createPersonCard();
        GridPane formGrid = createFormGrid();
        
        int rowCounter = addCommonFields(formGrid);
        addSpecificFields(formGrid, rowCounter);
        
        HBox buttonBox = createButtonBox();
        HBox helpBox = createHelpBox();
        
        personCard.getChildren().addAll(formGrid, buttonBox, helpBox);
        HBox footerBox = createFooter();

        contentBox.getChildren().addAll(headerBox, personCard, footerBox);
        
        Region bottomSpacer = new Region();
        bottomSpacer.setMinHeight(20);
        contentBox.getChildren().add(bottomSpacer);
        
        VBox.setVgrow(personCard, Priority.NEVER);
        
        ScrollPane scrollPane = createScrollPane(contentBox);
        StackPane scrollContainer = new StackPane(scrollPane);
        scrollContainer.setStyle("-fx-background-color: transparent;");
        root.setCenter(scrollContainer);

        Scene scene = new Scene(root, 800, 650);
        setupKeyboardShortcuts(scene);

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(400);
        primaryStage.setMinHeight(500);
        primaryStage.setResizable(true);
        primaryStage.setOnCloseRequest(this::handleWindowClose);
        primaryStage.show();

        Platform.runLater(() -> {
            scrollPane.setVvalue(0);
            if (isEditMode) {
                loadDataForEdit();
            }
        });

        primaryStage.setOnHiding(event -> {
            if (onHiddenCallback != null) {
                onHiddenCallback.run();
            }
        });

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), root);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();
    }

    @Override
    public void stop() throws Exception {
        super.stop();
        // تنظيف الموارد عند الإغلاق
        if (cardReaderExecutor != null && !cardReaderExecutor.isShutdown()) {
            cardReaderExecutor.shutdownNow();
        }
    }

    // ==================== دوال إنشاء الواجهة ====================
    
    protected BorderPane createRootPane() {
        BorderPane root = new BorderPane();
        Stop[] stops = new Stop[] {
            new Stop(0, Color.rgb(248, 249, 250)),
            new Stop(1, Color.rgb(255, 255, 255))
        };
        LinearGradient gradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops);
        root.setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, Insets.EMPTY)));

        Pane backgroundPane = new Pane();
        Circle circle1 = new Circle(100, 100, 150);
        circle1.setFill(Color.rgb(255, 107, 53, 0.03));
        Circle circle2 = new Circle(800, 400, 200);
        circle2.setFill(Color.rgb(54, 162, 235, 0.03));
        backgroundPane.getChildren().addAll(circle1, circle2);
        root.getChildren().add(backgroundPane);
        
        return root;
    }

    protected VBox createContentBox() {
        VBox contentBox = new VBox(20);
        contentBox.setAlignment(Pos.TOP_CENTER);
        contentBox.setPadding(new Insets(20, 20, 40, 20));
        return contentBox;
    }

    protected HBox createHeader() {
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setPadding(new Insets(0, 0, 10, 0));
        headerBox.setMaxWidth(900);

        HBox logoContainer = new HBox(8);
        logoContainer.setAlignment(Pos.CENTER_LEFT);

        Text gymText = new Text("GYM");
        gymText.setFont(Font.font("Montserrat", FontWeight.EXTRA_BOLD, 24));
        
        Stop[] gymStops = new Stop[] {
            new Stop(0, Color.rgb(40, 40, 40)),
            new Stop(1, Color.rgb(80, 80, 80))
        };
        LinearGradient gymGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, gymStops);
        gymText.setFill(gymGradient);

        Text powerText = new Text("POWER");
        powerText.setFont(Font.font("Montserrat", FontWeight.BLACK, 24));
        
        Stop[] fireStops = new Stop[] {
            new Stop(0, Color.rgb(255, 100, 0)),
            new Stop(0.5, Color.rgb(255, 150, 0)),
            new Stop(1, Color.rgb(255, 200, 0))
        };
        LinearGradient fireGradient = new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, fireStops);
        powerText.setFill(fireGradient);

        Text icon = new Text(getIcon());
        icon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 30));
        
        Stop[] iconStops = new Stop[] {
            new Stop(0, Color.rgb(255, 100, 0)),
            new Stop(0.5, Color.rgb(255, 150, 0)),
            new Stop(1, Color.rgb(255, 200, 0))
        };
        LinearGradient iconGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, iconStops);
        icon.setFill(iconGradient);

        logoContainer.getChildren().addAll(gymText, powerText, icon);

        Text pageTitle = new Text(isEditMode ? "Edit " + getPersonType() : "Add New " + getPersonType());
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        pageTitle.setFill(ORANGE_PRIMARY);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        headerBox.getChildren().addAll(logoContainer, spacer, pageTitle);
        
        return headerBox;
    }

    protected VBox createPersonCard() {
        VBox card = new VBox(20);
        card.setAlignment(Pos.TOP_CENTER);
        card.setMaxWidth(700);
        card.setMinWidth(300);
        card.setPadding(new Insets(30, 40, 40, 40));
        
        DropShadow cardShadow = new DropShadow();
        cardShadow.setColor(Color.rgb(0, 0, 0, 0.08));
        cardShadow.setRadius(20);
        cardShadow.setOffsetY(8);
        card.setEffect(cardShadow);
        
        card.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 25;" +
            "-fx-border-color: rgba(255, 107, 53, 0.2);" +
            "-fx-border-radius: 25;" +
            "-fx-border-width: 1;"
        );
        
        return card;
    }

    protected GridPane createFormGrid() {
        GridPane formGrid = new GridPane();
        formGrid.setHgap(20);
        formGrid.setVgap(15);
        formGrid.setAlignment(Pos.CENTER);
        formGrid.setPadding(new Insets(10, 0, 10, 0));

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        formGrid.getColumnConstraints().addAll(col1, col2);
        
        return formGrid;
    }

    // ========== حقول الإدخال الأساسية ==========
    protected int addCommonFields(GridPane formGrid) {
        int row = 0;
        
        fullNameLabel = new Label("Full Name *");
        fullNameLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        fullNameLabel.setTextFill(GRAY_DARK);
        
        birthDateLabel = new Label("Date of Birth *");
        birthDateLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        birthDateLabel.setTextFill(GRAY_DARK);
        
        phoneLabel = new Label("Phone Number (Optional)");
        phoneLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        phoneLabel.setTextFill(GRAY_DARK);
        
        emailLabel = new Label("Email (Optional)");
        emailLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        emailLabel.setTextFill(GRAY_DARK);

        fullNameField = createTextField("Enter full name");
        fullNameField.setPrefWidth(580);
        fullNameField.setMinWidth(250);
        fullNameField.setMaxWidth(Double.MAX_VALUE);
        GridPane.setColumnSpan(fullNameField, 2);
        fullNameField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.isEmpty() && !newVal.matches("^[\\p{L}\\s]*$")) {
                fullNameField.setText(oldVal);
            }
            checkUnsavedData();
        });

        formGrid.add(fullNameLabel, 0, row, 2, 1);
        formGrid.add(fullNameField, 0, row + 1, 2, 1);
        row += 2;

        HBox dateBox = createDateBox();
        formGrid.add(birthDateLabel, 0, row, 2, 1);
        formGrid.add(dateBox, 0, row + 1, 2, 1);
        row += 2;

        phoneField = createTextField("Enter phone number (optional)");
        phoneField.setPrefWidth(580);
        phoneField.setMinWidth(250);
        phoneField.setMaxWidth(Double.MAX_VALUE);
        GridPane.setColumnSpan(phoneField, 2);
        phoneField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.isEmpty() && !newVal.matches("^\\+?[0-9]*$")) {
                phoneField.setText(oldVal);
            }
            checkUnsavedData();
        });

        emailField = createTextField("Enter email (optional)");
        emailField.setPrefWidth(580);
        emailField.setMinWidth(250);
        emailField.setMaxWidth(Double.MAX_VALUE);
        GridPane.setColumnSpan(emailField, 2);
        emailField.textProperty().addListener((obs, oldVal, newVal) -> checkUnsavedData());

        formGrid.add(phoneLabel, 0, row, 2, 1);
        formGrid.add(phoneField, 0, row + 1, 2, 1);
        row += 2;
        
        formGrid.add(emailLabel, 0, row, 2, 1);
        formGrid.add(emailField, 0, row + 1, 2, 1);
        row += 2;
        
        return row;
    }

    protected TextField createTextField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setPrefWidth(280);
        field.setMinWidth(150);
        field.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 10;" +
            "-fx-font-size: 13;"
        );
        return field;
    }

    protected HBox createDateBox() {
        HBox dateBox = new HBox(10);
        dateBox.setAlignment(Pos.CENTER_LEFT);
        dateBox.setPrefWidth(580);
        dateBox.setMinWidth(250);
        HBox.setHgrow(dateBox, Priority.ALWAYS);

        yearCombo = new ComboBox<>();
        yearCombo.setPromptText("Year");
        yearCombo.setPrefWidth(140);
        yearCombo.setMinWidth(80);
        yearCombo.setMaxWidth(Double.MAX_VALUE);
        yearCombo.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;"
        );
        
        int currentYear = LocalDate.now().getYear();
        int minYear = currentYear - 100;
        int maxYear = currentYear - 5;

        ObservableList<Integer> years = FXCollections.observableArrayList();
        for (int year = maxYear; year >= minYear; year--) {
            years.add(year);
        }
        yearCombo.setItems(years);
        yearCombo.valueProperty().addListener((obs, oldVal, newVal) -> checkUnsavedData());

        monthCombo = new ComboBox<>();
        monthCombo.setPromptText("Month");
        monthCombo.setPrefWidth(180);
        monthCombo.setMinWidth(90);
        monthCombo.setMaxWidth(Double.MAX_VALUE);
        monthCombo.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;"
        );
        monthCombo.setItems(FXCollections.observableArrayList(MONTHS));
        monthCombo.valueProperty().addListener((obs, oldVal, newVal) -> checkUnsavedData());

        dayCombo = new ComboBox<>();
        dayCombo.setPromptText("Day");
        dayCombo.setPrefWidth(120);
        dayCombo.setMinWidth(70);
        dayCombo.setMaxWidth(Double.MAX_VALUE);
        dayCombo.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;"
        );
        
        dayCombo.setDisable(true);
        dayCombo.setItems(FXCollections.observableArrayList());
        dayCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            checkUnsavedData();
            if (!isUpdating && newVal != null) {
                checkBirthDate();
            }
        });

        yearCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!isUpdating) {
                updateDays();
            }
        });
        
        monthCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!isUpdating) {
                updateDays();
            }
        });

        HBox.setHgrow(yearCombo, Priority.ALWAYS);
        HBox.setHgrow(monthCombo, Priority.ALWAYS);
        HBox.setHgrow(dayCombo, Priority.ALWAYS);
        
        dateBox.getChildren().addAll(yearCombo, monthCombo, dayCombo);
        
        return dateBox;
    }

    // ======================================================
    // نظام الكارد المتطور (مأخوذ من كلاسات الإدارة)
    // ======================================================
    
    /**
     * إنشاء حقل إدخال كود البطاقة مع زر المسح
     */
    protected HBox createCardField(String labelText) {
        HBox cardBox = new HBox(10);
        cardBox.setAlignment(Pos.CENTER_LEFT);
        cardBox.setPrefWidth(580);
        cardBox.setMinWidth(250);
        HBox.setHgrow(cardBox, Priority.ALWAYS);
        
        // حقل إدخال كود البطاقة
        cardCodeField = new TextField();
        cardCodeField.setPromptText("Enter card code manually");
        cardCodeField.setPrefWidth(300);
        cardCodeField.setPrefHeight(40);
        HBox.setHgrow(cardCodeField, Priority.NEVER);
        cardCodeField.setStyle(
            "-fx-background-color: #f8f9fa;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-size: 14px;"
        );
        
        // زر مسح البطاقة
        scanCardButton = new Button("📷 Scan Card");
        scanCardButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        scanCardButton.setPrefWidth(150);
        scanCardButton.setPrefHeight(40);
        scanCardButton.setStyle(
            "-fx-background-color: " + toRgbString(BLUE_INFO) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-border: none;"
        );
        
        // تأثير الظل لزر المسح
        DropShadow scanButtonShadow = new DropShadow();
        scanButtonShadow.setColor(BLUE_INFO.deriveColor(0, 1, 1, 0.5));
        scanButtonShadow.setRadius(6);
        scanButtonShadow.setOffsetY(3);
        scanCardButton.setEffect(scanButtonShadow);
        
        // تأثير hover
        scanCardButton.setOnMouseEntered(e -> {
            scanCardButton.setStyle("-fx-background-color: " + toRgbString(BLUE_INFO.deriveColor(0, -0.1, 1, 1)) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(BLUE_INFO.deriveColor(0, 1, 1, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            scanCardButton.setEffect(hoverShadow);
        });
        
        scanCardButton.setOnMouseExited(e -> {
            scanCardButton.setStyle("-fx-background-color: " + toRgbString(BLUE_INFO) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            scanCardButton.setEffect(scanButtonShadow);
        });
        
        scanCardButton.setOnAction(e -> showCardScannerDialog());
        
        scanCardButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                scanCardButton.fire();
                event.consume();
            }
        });
        
        // منطقة عرض حالة الكود
        Region cardSpacer = new Region();
        HBox.setHgrow(cardSpacer, Priority.ALWAYS);
        
        cardPreviewLabel = new Label("Card code will appear here");
        cardPreviewLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 14));
        cardPreviewLabel.setTextFill(GRAY_DARK);
        
        // تحديث معاينة الكود عند الكتابة
        cardCodeField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                cardPreviewLabel.setText("✓ Card code: " + newVal);
                cardPreviewLabel.setTextFill(SUCCESS_GREEN);
            } else {
                cardPreviewLabel.setText("Card code will appear here");
                cardPreviewLabel.setTextFill(GRAY_DARK);
            }
            checkUnsavedData();
        });
        
        cardBox.getChildren().addAll(cardCodeField, scanCardButton, cardSpacer, cardPreviewLabel);
        
        return cardBox;
    }

    /**
     * نافذة مسح البطاقة - نفس التصميم الموجود في كلاسات الإدارة
     */
    protected void showCardScannerDialog() {
        // إنشاء نافذة المسح
        Stage scannerStage = new Stage();
        scannerStage.initModality(Modality.APPLICATION_MODAL);
        scannerStage.initStyle(StageStyle.TRANSPARENT);
        scannerStage.setAlwaysOnTop(true);
        
        // الحاوية الرئيسية
        VBox container = new VBox(20);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(30));
        container.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-border-width: 3;" +
            "-fx-border-radius: 20;"
        );
        
        // تأثير الظل
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(0, 0, 0, 0.2));
        shadow.setRadius(20);
        container.setEffect(shadow);
        
        // عنوان النافذة
        Label titleLabel = new Label("📷 RFID Scanner");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(ORANGE_PRIMARY);
        
        // أيقونة الماسح الضوئي
        StackPane scannerIcon = new StackPane();
        scannerIcon.setPrefSize(80, 80);
        
        Circle outerCircle = new Circle(35);
        outerCircle.setFill(null);
        outerCircle.setStroke(ORANGE_PRIMARY);
        outerCircle.setStrokeWidth(3);
        
        Circle innerCircle = new Circle(20);
        innerCircle.setFill(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.2));
        innerCircle.setStroke(ORANGE_PRIMARY);
        innerCircle.setStrokeWidth(2);
        
        Label scanLabel = new Label("📷");
        scanLabel.setFont(Font.font("Segoe UI Emoji", 40));
        
        scannerIcon.getChildren().addAll(outerCircle, innerCircle, scanLabel);
        
        // حركة دوران لا نهائية
        RotateTransition rotateTransition = new RotateTransition(Duration.seconds(2), outerCircle);
        rotateTransition.setByAngle(360);
        rotateTransition.setCycleCount(RotateTransition.INDEFINITE);
        rotateTransition.play();
        
        // حركة نبض لا نهائية
        FadeTransition fadeTransition = new FadeTransition(Duration.seconds(1), innerCircle);
        fadeTransition.setFromValue(0.5);
        fadeTransition.setToValue(1.0);
        fadeTransition.setCycleCount(FadeTransition.INDEFINITE);
        fadeTransition.setAutoReverse(true);
        fadeTransition.play();
        
        // نص التعليمات
        Label instructionLabel = new Label("Waiting for card...");
        instructionLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 16));
        instructionLabel.setTextFill(GRAY_DARK);
        
        // نص فرعي
        Label subLabel = new Label("Please tap your card on the reader");
        subLabel.setFont(Font.font("Segoe UI", 14));
        subLabel.setTextFill(GRAY_DARK.deriveColor(0, 1, 1, 0.7));
        
        // مؤشر حالة القارئ
        Label readerStatusLabel = new Label();
        readerStatusLabel.setFont(Font.font("Segoe UI", 12));
        readerStatusLabel.setVisible(false);
        
        // التحقق من وجود قارئ
        try {
            TerminalFactory factory = TerminalFactory.getDefault();
            List<CardTerminal> terminals = factory.terminals().list();
            if (terminals.isEmpty()) {
                readerStatusLabel.setText("⚠️ No card reader detected");
                readerStatusLabel.setTextFill(RED_DANGER);
                readerStatusLabel.setVisible(true);
            }
        } catch (Exception e) {
            readerStatusLabel.setText("⚠️ Error detecting card reader");
            readerStatusLabel.setTextFill(RED_DANGER);
            readerStatusLabel.setVisible(true);
        }
        
        // حقل إدخال يدوي
        TextField manualField = new TextField();
        manualField.setPromptText("Or enter code manually and press Enter");
        manualField.setPrefWidth(250);
        manualField.setStyle(
            "-fx-background-color: #f8f9fa;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-size: 14px;"
        );
        
        // دعم الإدخال اليدوي
        manualField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                String code = manualField.getText().trim();
                if (!code.isEmpty()) {
                    cardCodeField.setText(code);
                    scannerStage.close();
                }
            } else if (event.getCode() == KeyCode.ESCAPE) {
                scannerStage.close();
            }
        });
        
        // زر الإلغاء
        Button cancelButton = new Button("Cancel");
        cancelButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        cancelButton.setPrefWidth(120);
        cancelButton.setPrefHeight(40);
        cancelButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + toRgbString(GRAY_DARK) + ";" +
            "-fx-border-color: " + toRgbString(GRAY_DARK) + ";" +
            "-fx-border-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 10 20 10 20;" +
            "-fx-border-width: 2;"
        );
        
        cancelButton.setOnMouseEntered(e -> {
            cancelButton.setStyle("-fx-background-color: #f8f9fa; -fx-text-fill: " + toRgbString(GRAY_DARK) + "; -fx-border-color: " + toRgbString(GRAY_DARK) + "; -fx-border-radius: 8; -fx-cursor: hand; -fx-padding: 10 20 10 20; -fx-border-width: 2;");
        });
        
        cancelButton.setOnMouseExited(e -> {
            cancelButton.setStyle("-fx-background-color: transparent; -fx-text-fill: " + toRgbString(GRAY_DARK) + "; -fx-border-color: " + toRgbString(GRAY_DARK) + "; -fx-border-radius: 8; -fx-cursor: hand; -fx-padding: 10 20 10 20; -fx-border-width: 2;");
        });
        
        cancelButton.setOnAction(e -> {
            isScanning = false;
            scannerStage.close();
        });
        
        cancelButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                cancelButton.fire();
                event.consume();
            }
        });
        
        // دعم مفتاح ESC للإلغاء
        scannerStage.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                isScanning = false;
                scannerStage.close();
            }
        });
        
        // تجميع العناصر
        container.getChildren().addAll(
            titleLabel,
            scannerIcon,
            instructionLabel,
            subLabel,
            readerStatusLabel,
            new Separator(),
            manualField,
            cancelButton
        );
        
        VBox.setMargin(manualField, new Insets(10, 0, 10, 0));
        
        Scene scene = new Scene(container);
        scene.setFill(Color.TRANSPARENT);
        scannerStage.setScene(scene);
        
        // تمركز النافذة
        scannerStage.setOnShown(e -> {
            scannerStage.setX(primaryStage.getX() + (primaryStage.getWidth() - container.getWidth()) / 2);
            scannerStage.setY(primaryStage.getY() + (primaryStage.getHeight() - container.getHeight()) / 2);
            
            // بدء قراءة البطاقة في خيط منفصل
            if (!readerStatusLabel.isVisible()) {
                isScanning = true;
                cardReaderExecutor = Executors.newSingleThreadExecutor();
                
                cardReadingFuture = cardReaderExecutor.submit(() -> {
                    try {
                        String cardCode = readCardFromReader();
                        
                        javafx.application.Platform.runLater(() -> {
                            if (isScanning && cardCode != null && !cardCode.isEmpty()) {
                                cardCodeField.setText(cardCode);
                                scannerStage.close();
                            }
                        });
                    } catch (Exception ex) {
                        javafx.application.Platform.runLater(() -> {
                            if (isScanning) {
                                readerStatusLabel.setText("⚠️ Reader error: " + ex.getMessage());
                                readerStatusLabel.setTextFill(RED_DANGER);
                                readerStatusLabel.setVisible(true);
                            }
                        });
                    }
                    return null;
                });
            }
        });
        
        scannerStage.setOnHidden(e -> {
            isScanning = false;
            if (cardReadingFuture != null && !cardReadingFuture.isDone()) {
                cardReadingFuture.cancel(true);
            }
            if (cardReaderExecutor != null) {
                cardReaderExecutor.shutdownNow();
            }
            rotateTransition.stop();
            fadeTransition.stop();
        });
        
        scannerStage.showAndWait();
    }

    /**
     * دالة قراءة البطاقة من القارئ الفعلي
     */
    private String readCardFromReader() throws Exception {
        TerminalFactory factory = TerminalFactory.getDefault();
        List<CardTerminal> terminals = factory.terminals().list();
        
        if (terminals.isEmpty()) {
            throw new Exception("No card reader found");
        }
        
        CardTerminal terminal = terminals.get(0);
        System.out.println("Using card reader: " + terminal.getName());
        
        // انتظار وجود بطاقة إلى أجل غير مسمى
        terminal.waitForCardPresent(0);
        
        Card card = terminal.connect("*");
        CardChannel channel = card.getBasicChannel();
        
        // قراءة UID (معرف البطاقة)
        byte[] uid = card.getATR().getBytes();
        
        // تحويل UID إلى نص
        StringBuilder uidHex = new StringBuilder();
        for (byte b : uid) {
            uidHex.append(String.format("%02X", b));
        }
        
        card.disconnect(false);
        
        System.out.println("Card UID: " + uidHex.toString());
        return uidHex.toString();
    }

    /**
     * التحقق من عدم تكرار كود البطاقة
     */
    protected boolean isCardCodeExists(String cardCode) {
        try {
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_card_code", cardCode);
            
            if (isEditMode && loadedEmployeeId > 0) {
                rpcParams.put("p_exclude_employee_id", loadedEmployeeId);
                rpcParams.put("p_exclude_user_id", JSONObject.NULL);
            } else if (isEditMode && loadedUserId > 0) {
                rpcParams.put("p_exclude_user_id", loadedUserId);
                rpcParams.put("p_exclude_employee_id", JSONObject.NULL);
            } else {
                rpcParams.put("p_exclude_employee_id", JSONObject.NULL);
                rpcParams.put("p_exclude_user_id", JSONObject.NULL);
            }
            
            JSONObject result = callRPC("check_card_code_exists", rpcParams);
            return result != null && result.optBoolean("exists", false);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== دوال مساعدة ====================

    protected HBox createButtonBox() {
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));
        buttonBox.setMinWidth(200);

        Button saveButton = new Button(isEditMode ? "Update " + getPersonType() : "Save " + getPersonType());
        saveButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        saveButton.setPrefWidth(180);
        saveButton.setMinWidth(120);
        saveButton.setPrefHeight(45);
        saveButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 10;" +
            "-fx-cursor: hand;" +
            "-fx-border: none;"
        );

        DropShadow saveButtonShadow = new DropShadow();
        saveButtonShadow.setColor(Color.rgb(255, 140, 0, 0.5));
        saveButtonShadow.setRadius(8);
        saveButtonShadow.setOffsetY(3);
        saveButton.setEffect(saveButtonShadow);

        saveButton.setOnMouseEntered(e -> {
            saveButton.setStyle(
                "-fx-background-color: #FFA500;" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 10;" +
                "-fx-cursor: hand;" +
                "-fx-border: none;"
            );
        });

        saveButton.setOnMouseExited(e -> {
            saveButton.setStyle(
                "-fx-background-color: #FF8C00;" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 10;" +
                "-fx-cursor: hand;" +
                "-fx-border: none;"
            );
        });

        saveButton.setOnAction(e -> {
            if (validateCommonFields() && validateSpecificFields()) {
                showConfirmationDialog();
            }
        });

        Button cancelButton = new Button("Cancel");
        cancelButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        cancelButton.setPrefWidth(180);
        cancelButton.setMinWidth(120);
        cancelButton.setPrefHeight(45);
        cancelButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #FF8C00;" +
            "-fx-border-color: #FF8C00;" +
            "-fx-border-radius: 10;" +
            "-fx-background-radius: 10;" +
            "-fx-cursor: hand;" +
            "-fx-border-width: 2;"
        );

        cancelButton.setOnMouseEntered(e -> {
            cancelButton.setStyle(
                "-fx-background-color: #FFF4E6;" +
                "-fx-text-fill: #FF8C00;" +
                "-fx-border-color: #FF8C00;" +
                "-fx-border-radius: 10;" +
                "-fx-background-radius: 10;" +
                "-fx-cursor: hand;" +
                "-fx-border-width: 2;"
            );
        });

        cancelButton.setOnMouseExited(e -> {
            cancelButton.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: #FF8C00;" +
                "-fx-border-color: #FF8C00;" +
                "-fx-border-radius: 10;" +
                "-fx-background-radius: 10;" +
                "-fx-cursor: hand;" +
                "-fx-border-width: 2;"
            );
        });

        cancelButton.setOnAction(e -> {
            if (hasUnsavedData) {
                showExitConfirmationDialog();
            } else {
                primaryStage.close();
            }
        });

        buttonBox.getChildren().addAll(saveButton, cancelButton);
        
        return buttonBox;
    }

    protected HBox createHelpBox() {
        HBox helpBox = new HBox(5);
        helpBox.setAlignment(Pos.CENTER);
        Label helpIcon = new Label("ℹ️");
        helpIcon.setFont(Font.font("Segoe UI Emoji", 12));
        Text helpText = new Text("Fields marked with * are required - Person must be at least 5 years old");
        helpText.setFont(Font.font("Segoe UI", FontWeight.LIGHT, 11));
        helpText.setFill(Color.rgb(140, 140, 140));
        helpBox.getChildren().addAll(helpIcon, helpText);
        return helpBox;
    }

    protected HBox createFooter() {
        HBox footerBox = new HBox();
        footerBox.setAlignment(Pos.CENTER);
        footerBox.setPadding(new Insets(10, 0, 20, 0));

        Text footerText = new Text("GYM POWER PRO © 2024 - " + getPersonType() + " Management");
        footerText.setFont(Font.font("Segoe UI", 11));
        footerText.setFill(Color.rgb(173, 181, 189));

        footerBox.getChildren().add(footerText);
        return footerBox;
    }

    protected ScrollPane createScrollPane(VBox content) {
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setContent(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setPannable(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        scrollPane.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;"
        );
        return scrollPane;
    }

    protected void setupKeyboardShortcuts(Scene scene) {
        scene.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ENTER:
                    if (event.isControlDown() && validateCommonFields() && validateSpecificFields()) {
                        showConfirmationDialog();
                    }
                    break;
                case ESCAPE:
                    if (hasUnsavedData) showExitConfirmationDialog(); else primaryStage.close();
                    break;
                case F1:
                    InfoDialog.show(primaryStage, "Help - Keyboard Shortcuts", 
                        "Ctrl+Enter : Save the form\n" +
                        "Escape : Cancel/Exit\n" +
                        "F1 : Show this help");
                    break;
            }
        });
    }

    protected void updateDays() {
        Integer year = yearCombo.getValue();
        String monthStr = monthCombo.getValue();
        
        if (year != null && monthStr != null) {
            int month = getMonthNumber(monthStr);
            YearMonth yearMonth = YearMonth.of(year, month);
            int daysInMonth = yearMonth.lengthOfMonth();
            
            ObservableList<Integer> days = FXCollections.observableArrayList();
            for (int day = 1; day <= daysInMonth; day++) {
                days.add(day);
            }
            
            isUpdating = true;
            dayCombo.setDisable(false);
            dayCombo.setItems(days);
            dayCombo.setValue(null);
            isUpdating = false;
        } else {
            dayCombo.setDisable(true);
            dayCombo.setItems(FXCollections.observableArrayList());
            dayCombo.setValue(null);
        }
    }

    protected int getMonthNumber(String monthName) {
        for (int i = 0; i < MONTHS.length; i++) {
            if (MONTHS[i].equals(monthName)) {
                return i + 1;
            }
        }
        return 1;
    }

    protected LocalDate getSelectedDate() {
        Integer year = yearCombo.getValue();
        String monthStr = monthCombo.getValue();
        Integer day = dayCombo.getValue();
        
        if (year != null && monthStr != null && day != null) {
            int month = getMonthNumber(monthStr);
            return LocalDate.of(year, month, day);
        }
        return null;
    }

    protected void checkBirthDate() {
        LocalDate birthDate = getSelectedDate();
        if (birthDate != null) {
            if (birthDate.isAfter(LocalDate.now())) {
                ErrorDialog.show(primaryStage, "Invalid Date", "Birth date cannot be in the future!");
                Platform.runLater(() -> {
                    clearDateSelection();
                });
                return;
            }
            
            int age = calculateAge(birthDate);
            if (age < 5) {
                WarningDialog.show(primaryStage, "Age Restriction", 
                    "Person must be at least 5 years old.\nCurrent age: " + age + " years");
                Platform.runLater(() -> {
                    clearDateSelection();
                });
            }
        }
    }

    protected void clearDateSelection() {
        isUpdating = true;
        
        yearCombo.setValue(null);
        monthCombo.setValue(null);
        
        dayCombo.setDisable(true);
        dayCombo.setItems(FXCollections.observableArrayList());
        dayCombo.setValue(null);
        
        isUpdating = false;
    }

    protected int calculateAge(LocalDate birthDate) {
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    protected void checkUnsavedData() {
        // يتم تنفيذها في الأبناء
    }

    protected void handleWindowClose(WindowEvent event) {
        if (hasUnsavedData) {
            event.consume();
            showExitConfirmationDialog();
        }
    }
    
    protected void showExitConfirmationDialog() {
        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Exit",
            "You have unsaved changes. Are you sure you want to exit without saving?"
        );
        
        if (confirmed) {
            primaryStage.close();
        }
    }

    protected boolean validateCommonFields() {
        String fullName = fullNameField.getText().trim();
        if (fullName.isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Full name is required");
            fullNameField.requestFocus();
            return false;
        }
        if (!NAME_PATTERN.matcher(fullName).matches()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Full name must contain only letters and spaces (any language)");
            fullNameField.requestFocus();
            return false;
        }
        
        LocalDate birthDate = getSelectedDate();
        if (birthDate == null) {
            ErrorDialog.show(primaryStage, "Validation Error", "Complete date of birth is required");
            return false;
        }
        
        if (birthDate.isAfter(LocalDate.now())) {
            ErrorDialog.show(primaryStage, "Validation Error", "Birth date cannot be in the future");
            return false;
        }
        
        int age = calculateAge(birthDate);
        if (age < 5) {
            ErrorDialog.show(primaryStage, "Validation Error", 
                "Person must be at least 5 years old.\nCurrent age: " + age);
            return false;
        }
        
        String phone = phoneField.getText().trim();
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Phone number must contain only numbers and can start with +");
            phoneField.requestFocus();
            return false;
        }
        
        String email = emailField.getText().trim();
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please enter a valid email address");
            emailField.requestFocus();
            return false;
        }
        
        if (currentGymId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Invalid gym ID. Please log in again.");
            return false;
        }
        
        return true;
    }

    protected void showConfirmationDialog() {
        String fullName = fullNameField.getText().trim();
        String birthDate = getSelectedDate() != null ? getSelectedDate().toString() : "Not set";
        String phone = phoneField.getText().trim().isEmpty() ? "Not provided" : phoneField.getText().trim();
        String email = emailField.getText().trim().isEmpty() ? "None" : emailField.getText().trim();
        
        int age = getSelectedDate() != null ? calculateAge(getSelectedDate()) : 0;
        
        StringBuilder message = new StringBuilder();
        message.append("📋 ").append(getPersonType()).append(" Details:\n\n");
        message.append("• Full Name: ").append(fullName).append("\n");
        message.append("• Date of Birth: ").append(birthDate).append(" (").append(age).append(" years)\n");
        message.append("• Phone: ").append(phone).append("\n");
        message.append("• Email: ").append(email).append("\n");
        
        addConfirmationDetails(message);
        
        if (cardCodeField != null && !cardCodeField.getText().trim().isEmpty()) {
            message.append("• Access Card: ").append(cardCodeField.getText().trim()).append("\n");
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        message.append("\n🕐 Time: ").append(LocalDateTime.now().format(formatter));
        
        String title = isEditMode ? "Confirm Update" : "Confirm Addition";
        String confirmText = isEditMode ? "Update" : "Add";
        
        boolean confirmed = ConfirmationDialog.show(
            primaryStage, 
            title, 
            message.toString(),
            confirmText,
            "Cancel"
        );
        
        if (confirmed) {
            saveToDatabase();
        }
    }

    protected void addConfirmationDetails(StringBuilder message) {
        // للأبناء
    }

    // ==================== دوال Supabase ====================

    protected JSONObject callRPC(String functionName, JSONObject params) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SUPABASE_URL + "/rest/v1/rpc/" + functionName);
            System.out.println("Calling RPC: " + functionName + " with params: " + params.toString());
            
            conn = (HttpURLConnection) url.openConnection();
            
            conn.setRequestMethod("POST");
            conn.setRequestProperty("apikey", SUPABASE_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
            conn.setRequestProperty("Content-Type", "application/json");
            
            conn.setDoOutput(true);
            
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = params.toString().getBytes("utf-8");
                os.write(input, 0, input.length);
                os.flush();
            }
            
            int responseCode = conn.getResponseCode();
            System.out.println("RPC response code: " + responseCode);
            
            if (responseCode == 200 || responseCode == 201) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    String responseStr = response.toString();
                    System.out.println("RPC response: " + responseStr);
                    
                    if (responseStr != null && !responseStr.isEmpty()) {
                        return new JSONObject(responseStr);
                    } else {
                        JSONObject emptyResult = new JSONObject();
                        emptyResult.put("success", true);
                        return emptyResult;
                    }
                }
            } else {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    System.err.println("RPC error response: " + response.toString());
                }
                return null;
            }
            
        } catch (Exception e) {
            System.err.println("Error calling RPC " + functionName + ": " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    protected JSONObject insertIntoTable(String table, JSONObject data) throws Exception {
        String urlString = SUPABASE_URL + "/rest/v1/" + table;
        
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("apikey", SUPABASE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Prefer", "return=representation");
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(data.toString().getBytes("utf-8"));
            os.flush();
        }

        if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();
            conn.disconnect();
            
            JSONArray result = new JSONArray(response.toString());
            return result.getJSONObject(0);
        } else {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();
            conn.disconnect();
            throw new Exception("Insert failed: " + response.toString());
        }
    }

    /**
     * تسجيل النشاط في activity_logs
     */
    protected void logActivity(String actionType, String targetTable, int targetId, String targetName) {
        try {
            if (currentUserId <= 0) {
                System.err.println("Cannot log activity: currentUserId is " + currentUserId);
                return;
            }
            
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS");
            String formattedTime = now.format(formatter);
            
            JSONObject activityLog = new JSONObject();
            activityLog.put("user_id", currentUserId);
            activityLog.put("action_type", actionType);
            activityLog.put("target_table", targetTable);
            activityLog.put("target_id", targetId);
            activityLog.put("target_name", targetName);
            activityLog.put("action_time", formattedTime);
            
            System.out.println("📝 Inserting activity with user_id: " + currentUserId);
            
            boolean activityLogged = insertActivityLog(activityLog);
            
            if (activityLogged) {
                System.out.println("✅ Activity inserted successfully");
            } else {
                System.err.println("⚠️ Failed to insert activity");
            }
            
        } catch (Exception e) {
            System.err.println("Error logging activity: " + e.getMessage());
        }
    }

    protected boolean insertActivityLog(JSONObject activityLog) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SUPABASE_URL + "/rest/v1/activity_logs");
            System.out.println("Inserting into activity_logs: " + activityLog.toString());
            
            conn = (HttpURLConnection) url.openConnection();
            
            conn.setRequestMethod("POST");
            conn.setRequestProperty("apikey", SUPABASE_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Prefer", "return=minimal");
            
            conn.setDoOutput(true);
            
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = activityLog.toString().getBytes("utf-8");
                os.write(input, 0, input.length);
                os.flush();
            }
            
            int responseCode = conn.getResponseCode();
            System.out.println("Activity log insert response code: " + responseCode);
            
            if (responseCode >= 400) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    System.err.println("Error response: " + response.toString());
                }
            }
            
            return responseCode == 201 || responseCode == 204 || responseCode == 200;
            
        } catch (Exception e) {
            System.err.println("Error inserting activity log: " + e.getMessage());
            return false;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    protected String toRgbString(Color color) {
        return String.format("rgb(%d, %d, %d)", 
            (int)(color.getRed() * 255),
            (int)(color.getGreen() * 255), 
            (int)(color.getBlue() * 255));
    }
}