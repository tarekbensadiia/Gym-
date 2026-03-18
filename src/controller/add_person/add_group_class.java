// ==================== ملف: controller/add_person/add_group_class.java (معدل مع تسجيل الأحداث) ====================
package controller.add_person;

import controller.dialogs.*;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ParallelTransition;
import javafx.util.Duration;
import javafx.stage.WindowEvent;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.application.Platform;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.regex.Pattern;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.json.JSONArray;

public class add_group_class extends Application {

    private static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    private static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    
    // ثوابت Supabase
    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    
    // بيانات المستخدم
    private int currentUserId;
    private int currentGymId;
    private String currentUsername;
    
    // متغيرات التعديل
    private int editId = -1;
    private String editType = "";
    private boolean isEditMode = false;
    
    private Stage primaryStage;
    private boolean hasUnsavedData = false;
    
    // المتغيرات الأصلية للتحقق من التغييرات
    private String originalClassName = "";
    private int originalTrainerId = -1;
    private String originalSpecialty = "";
    private double originalPrice = 0.0;
    private String originalCurrency = "";
    private String originalDays = "";
    private String originalTimeRange = "";
    
    // حقول الإدخال
    private TextField classNameField;
    private ComboBox<String> trainerCombo;
    private TextField specialtyField;
    private TextField priceField;
    private ComboBox<String> currencyCombo;
    
    // حقول الوقت
    private ComboBox<String> startHourCombo;
    private ComboBox<String> startMinuteCombo;
    private ComboBox<String> endHourCombo;
    private ComboBox<String> endMinuteCombo;
    private Label timeDisplayLabel;
    
    // قائمة المدربين
    private ObservableList<String> trainersList = FXCollections.observableArrayList();
    private ObservableList<Integer> trainerIds = FXCollections.observableArrayList();
    private List<TrainerInfo> trainersFromDB = new ArrayList<>();
    
    // أيام الأسبوع
    private final String[] WEEK_DAYS = {
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };
    private boolean[] daySelections = new boolean[7];
    private Label daysDisplayLabel;
    private String selectedDays = "";
    
    // خيارات الساعات والدقائق
    private final String[] HOURS = {
        "00", "01", "02", "03", "04", "05", "06", "07", "08", "09",
        "10", "11", "12", "13", "14", "15", "16", "17", "18", "19",
        "20", "21", "22", "23"
    };
    
    private final String[] MINUTES = {
        "00", "05", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55"
    };
    
    // خيارات العملة
    private final String[] CURRENCIES = {
        "USD ($)", "EUR (€)", "DZD (د.ج)"
    };
    
    // Regex للتحقق
    private static final String PRICE_REGEX = "^[0-9]+\\.?[0-9]*$";
    private static final Pattern PRICE_PATTERN = Pattern.compile(PRICE_REGEX);
    
    // كلاس مساعد للمدربين
    private static class TrainerInfo {
        int id;
        String name;
        String specialty;
        
        TrainerInfo(int id, String name, String specialty) {
            this.id = id;
            this.name = name;
            this.specialty = specialty;
        }
    }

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

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle(isEditMode ? "GYM POWER PRO - Edit Group Class" : "GYM POWER PRO - Add Group Class");

        BorderPane root = new BorderPane();
        
        // خلفية متدرجة
        Stop[] stops = new Stop[] {
            new Stop(0, Color.rgb(248, 249, 250)),
            new Stop(1, Color.rgb(255, 255, 255))
        };
        root.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops), 
            CornerRadii.EMPTY, Insets.EMPTY)));

        // عناصر زخرفية
        Pane backgroundPane = new Pane();
        backgroundPane.getChildren().addAll(
            createCircle(100, 100, 150, Color.rgb(255, 107, 53, 0.03)),
            createCircle(400, 200, 200, Color.rgb(54, 162, 235, 0.03))
        );
        root.getChildren().add(backgroundPane);

        // المحتوى الرئيسي مع ScrollPane
        VBox contentBox = new VBox(20);
        contentBox.setAlignment(Pos.TOP_CENTER);
        contentBox.setPadding(new Insets(20));
        
        ScrollPane mainScrollPane = new ScrollPane(contentBox);
        mainScrollPane.setFitToWidth(true);
        mainScrollPane.setFitToHeight(true);
        mainScrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
        
        root.setCenter(mainScrollPane);

        // تحميل بيانات المدربين
        loadTrainersFromDatabase();

        // الهيدر
        HBox headerBox = createHeader();
        
        // بطاقة المحتوى
        VBox card = createCard();
        
        // محتوى البطاقة
        VBox cardContent = createCardContent();
        card.getChildren().add(cardContent);

        contentBox.getChildren().addAll(headerBox, card);
        
        VBox.setVgrow(card, Priority.ALWAYS);

        Scene scene = new Scene(root, 800, 750);
        
        // اختصارات لوحة المفاتيح
        scene.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ENTER:
                    if (event.isControlDown() && validateInputs()) {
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

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(200);
        primaryStage.setMinHeight(100);
        primaryStage.setOnCloseRequest(this::handleWindowClose);
        primaryStage.show();

        // بعد عرض النافذة، إذا كان في وضع التعديل، قم بتحميل البيانات
        Platform.runLater(() -> {
            if (isEditMode) {
                loadDataForEdit();
            }
        });

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), root);
        fadeIn.setFromValue(0); fadeIn.setToValue(1); fadeIn.play();
    }

    private HBox createHeader() {
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setMaxWidth(900);
        headerBox.setPadding(new Insets(0, 0, 10, 0));

        HBox logoContainer = new HBox(8);
        logoContainer.setAlignment(Pos.CENTER_LEFT);
        
        Text gymText = createGradientText("GYM", 24, 
            new Stop[] { new Stop(0, Color.rgb(40,40,40)), new Stop(1, Color.rgb(80,80,80)) });
        Text powerText = createGradientText("POWER", 24,
            new Stop[] { new Stop(0, Color.rgb(255,100,0)), new Stop(0.5, Color.rgb(255,150,0)), new Stop(1, Color.rgb(255,200,0)) });
        
        Text classIcon = new Text("👥");
        classIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 30));
        classIcon.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
            new Stop[] { new Stop(0, Color.rgb(255,100,0)), new Stop(1, Color.rgb(255,200,0)) }));

        logoContainer.getChildren().addAll(gymText, powerText, classIcon);

        Text pageTitle = new Text(isEditMode ? "Edit Group Class" : "Add New Group Class");
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        pageTitle.setFill(ORANGE_PRIMARY);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        headerBox.getChildren().addAll(logoContainer, spacer, pageTitle);
        
        return headerBox;
    }

    private VBox createCard() {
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

    private VBox createCardContent() {
        VBox content = new VBox(20);
        content.setAlignment(Pos.TOP_CENTER);
        
        // GridPane للحقول
        GridPane formGrid = new GridPane();
        formGrid.setHgap(15);
        formGrid.setVgap(15);
        formGrid.setAlignment(Pos.CENTER);
        formGrid.setPadding(new Insets(10, 0, 10, 0));
        formGrid.setPrefWidth(580);
        formGrid.setMinWidth(580);

        int row = 0;
        
        // اسم الحصة
        classNameField = createTextField("Class Name (e.g., Yoga Morning)");
        classNameField.setPrefWidth(580);
        classNameField.textProperty().addListener((obs, old, nw) -> checkUnsavedData());

        formGrid.add(createLabel("Class Name *"), 0, row, 2, 1);
        formGrid.add(classNameField, 0, row + 1, 2, 1);
        row += 2;

        // المدرب
        trainerCombo = new ComboBox<>();
        trainerCombo.setPromptText("Select Trainer");
        trainerCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 10; -fx-border-color: #dee2e6; -fx-border-radius: 10; -fx-padding: 0 10;");
        trainerCombo.setItems(trainersList);
        trainerCombo.setPrefWidth(580);
        trainerCombo.valueProperty().addListener((obs, old, nw) -> checkUnsavedData());

        formGrid.add(createLabel("Trainer *"), 0, row, 2, 1);
        formGrid.add(trainerCombo, 0, row + 1, 2, 1);
        row += 2;

        // التخصص
        specialtyField = createTextField("Specialty (e.g., Yoga, Zumba, Pilates)");
        specialtyField.setPrefWidth(580);
        specialtyField.textProperty().addListener((obs, old, nw) -> checkUnsavedData());

        formGrid.add(createLabel("Specialty *"), 0, row, 2, 1);
        formGrid.add(specialtyField, 0, row + 1, 2, 1);
        row += 2;

        // السعر والعملة
        HBox priceCurrencyBox = new HBox(15);
        priceCurrencyBox.setAlignment(Pos.CENTER_LEFT);
        priceCurrencyBox.setPrefWidth(580);
        
        priceField = createTextField("Price");
        priceField.setPrefWidth(280);
        priceField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.isEmpty() && !PRICE_PATTERN.matcher(newValue).matches()) {
                priceField.setText(oldValue);
            }
            checkUnsavedData();
        });
        
        currencyCombo = new ComboBox<>();
        currencyCombo.setPromptText("Currency");
        currencyCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 10; -fx-border-color: #dee2e6; -fx-border-radius: 10; -fx-padding: 0 10;");
        currencyCombo.setItems(FXCollections.observableArrayList(CURRENCIES));
        currencyCombo.setPrefWidth(280);
        currencyCombo.setValue("USD ($)");
        currencyCombo.valueProperty().addListener((obs, old, nw) -> checkUnsavedData());
        
        priceCurrencyBox.getChildren().addAll(priceField, currencyCombo);

        formGrid.add(createLabel("Price *"), 0, row, 2, 1);
        formGrid.add(priceCurrencyBox, 0, row + 1, 2, 1);
        row += 2;

        // اختيار الأيام
        HBox daysBox = new HBox(10);
        daysBox.setAlignment(Pos.CENTER_LEFT);
        daysBox.setPrefWidth(580);
        
        Button selectDaysButton = new Button("📅 Select Days");
        selectDaysButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;"
        );
        selectDaysButton.setOnAction(e -> showDaysSelectionDialog());
        
        daysDisplayLabel = new Label("No days selected");
        daysDisplayLabel.setFont(Font.font("Segoe UI", 11));
        daysDisplayLabel.setTextFill(GRAY_DARK);
        daysDisplayLabel.setPadding(new Insets(5, 0, 0, 0));
        
        VBox daysContainer = new VBox(5);
        daysContainer.setAlignment(Pos.CENTER_LEFT);
        daysContainer.getChildren().addAll(selectDaysButton, daysDisplayLabel);

        formGrid.add(createLabel("Days *"), 0, row, 2, 1);
        formGrid.add(daysContainer, 0, row + 1, 2, 1);
        row += 2;

        // اختيار الوقت
        HBox timeSelectionBox = new HBox(20);
        timeSelectionBox.setAlignment(Pos.CENTER_LEFT);
        timeSelectionBox.setPrefWidth(580);
        
        // وقت البداية
        VBox startTimeBox = new VBox(5);
        Label startLabel = new Label("Start Time");
        startLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 11));
        startLabel.setTextFill(GRAY_DARK);
        
        HBox startTimePicker = new HBox(5);
        startTimePicker.setAlignment(Pos.CENTER_LEFT);
        
        startHourCombo = new ComboBox<>();
        startHourCombo.setPromptText("HH");
        startHourCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8; -fx-padding: 0 5;");
        startHourCombo.setItems(FXCollections.observableArrayList(HOURS));
        startHourCombo.setPrefWidth(70);
        startHourCombo.valueProperty().addListener((obs, old, nw) -> updateTimeDisplay());
        
        Label colonLabel = new Label(":");
        colonLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        colonLabel.setTextFill(GRAY_DARK);
        
        startMinuteCombo = new ComboBox<>();
        startMinuteCombo.setPromptText("MM");
        startMinuteCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8; -fx-padding: 0 5;");
        startMinuteCombo.setItems(FXCollections.observableArrayList(MINUTES));
        startMinuteCombo.setPrefWidth(70);
        startMinuteCombo.valueProperty().addListener((obs, old, nw) -> updateTimeDisplay());
        
        startTimePicker.getChildren().addAll(startHourCombo, colonLabel, startMinuteCombo);
        startTimeBox.getChildren().addAll(startLabel, startTimePicker);
        
        // وقت النهاية
        VBox endTimeBox = new VBox(5);
        Label endLabel = new Label("End Time");
        endLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 11));
        endLabel.setTextFill(GRAY_DARK);
        
        HBox endTimePicker = new HBox(5);
        endTimePicker.setAlignment(Pos.CENTER_LEFT);
        
        endHourCombo = new ComboBox<>();
        endHourCombo.setPromptText("HH");
        endHourCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8; -fx-padding: 0 5;");
        endHourCombo.setItems(FXCollections.observableArrayList(HOURS));
        endHourCombo.setPrefWidth(70);
        endHourCombo.valueProperty().addListener((obs, old, nw) -> updateTimeDisplay());
        
        Label colonLabel2 = new Label(":");
        colonLabel2.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        colonLabel2.setTextFill(GRAY_DARK);
        
        endMinuteCombo = new ComboBox<>();
        endMinuteCombo.setPromptText("MM");
        endMinuteCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8; -fx-padding: 0 5;");
        endMinuteCombo.setItems(FXCollections.observableArrayList(MINUTES));
        endMinuteCombo.setPrefWidth(70);
        endMinuteCombo.valueProperty().addListener((obs, old, nw) -> updateTimeDisplay());
        
        endTimePicker.getChildren().addAll(endHourCombo, colonLabel2, endMinuteCombo);
        endTimeBox.getChildren().addAll(endLabel, endTimePicker);
        
        // عرض الوقت المحدد
        timeDisplayLabel = new Label("Not set");
        timeDisplayLabel.setFont(Font.font("Segoe UI", 11));
        timeDisplayLabel.setTextFill(GRAY_DARK);
        timeDisplayLabel.setPadding(new Insets(5, 0, 0, 0));
        
        timeSelectionBox.getChildren().addAll(startTimeBox, endTimeBox);
        
        VBox timeContainer = new VBox(5);
        timeContainer.setAlignment(Pos.CENTER_LEFT);
        timeContainer.getChildren().addAll(timeSelectionBox, timeDisplayLabel);

        formGrid.add(createLabel("Time *"), 0, row, 2, 1);
        formGrid.add(timeContainer, 0, row + 1, 2, 1);
        row += 2;

        // الأزرار
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));

        Button saveButton = createStyledButton(isEditMode ? "Update Class" : "Save Class", true);
        Button cancelButton = createStyledButton("Cancel", false);

        saveButton.setOnAction(e -> { 
            if (validateInputs()) {
                showConfirmationDialog();
            }
        });
        
        cancelButton.setOnAction(e -> { 
            if (hasUnsavedData) showExitConfirmationDialog(); else primaryStage.close(); 
        });

        buttonBox.getChildren().addAll(saveButton, cancelButton);

        // رسالة مساعدة
        HBox helpBox = new HBox(5);
        helpBox.setAlignment(Pos.CENTER);
        Label helpIcon = new Label("ℹ️");
        helpIcon.setFont(Font.font("Segoe UI Emoji", 11));
        Text helpText = new Text("Fields marked with * are required");
        helpText.setFont(Font.font("Segoe UI", FontWeight.LIGHT, 10));
        helpText.setFill(Color.rgb(140, 140, 140));
        helpBox.getChildren().addAll(helpIcon, helpText);

        // Footer
        Text footerText = new Text("GYM POWER PRO © 2024 - Group Class Management");
        footerText.setFont(Font.font("Segoe UI", 10));
        footerText.setFill(Color.rgb(173, 181, 189));
        
        HBox footerBox = new HBox();
        footerBox.setAlignment(Pos.CENTER);
        footerBox.setPadding(new Insets(10, 0, 0, 0));
        footerBox.getChildren().add(footerText);

        content.getChildren().addAll(formGrid, buttonBox, helpBox, footerBox);
        
        return content;
    }

    // ==================== دوال مساعدة ====================

    private void loadTrainersFromDatabase() {
        trainersList.clear();
        trainerIds.clear();
        trainersFromDB.clear();
        
        try {
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_gym_id", currentGymId);
            
            JSONArray results = callRPCArray("get_trainers_with_details", rpcParams);
            
            if (results != null) {
                for (int i = 0; i < results.length(); i++) {
                    JSONObject trainer = results.getJSONObject(i);
                    
                    int id = trainer.getInt("id");
                    String firstName = trainer.optString("first_name", "");
                    String lastName = trainer.optString("last_name", "");
                    String specialty = trainer.optString("specialty", "");
                    
                    String displayName = firstName + " " + lastName + " - " + specialty;
                    trainersList.add(displayName);
                    trainerIds.add(id);
                    trainersFromDB.add(new TrainerInfo(id, firstName + " " + lastName, specialty));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            ErrorDialog.show(primaryStage, "Database Error", "Could not load trainers: " + e.getMessage());
        }
    }

    private void loadDataForEdit() {
        try {
            if (editId <= 0) {
                ErrorDialog.show(primaryStage, "Error", "Invalid ID for editing");
                return;
            }

            System.out.println("Loading data for edit: ID=" + editId + ", Type=" + editType);

            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_session_id", editId);
            
            JSONObject result = callRPC("get_group_session_by_id", rpcParams);
            
            if (result != null && result.has("session_id")) {
                final String name = result.optString("name", "");
                final int trainerId = result.optInt("trainer_id", -1);
                final String specialty = result.optString("specialty", "");
                final double price = result.optDouble("price", 0.0);
                final String currency = result.optString("currency", "USD ($)");
                final String days = result.optString("days", "");
                final String timeRange = result.optString("time_range", "");
                
                // حفظ القيم الأصلية
                originalClassName = name;
                originalTrainerId = trainerId;
                originalSpecialty = specialty;
                originalPrice = price;
                originalCurrency = currency;
                originalDays = days;
                originalTimeRange = timeRange;
                
                final String finalPriceStr = String.valueOf(price);
                
                Platform.runLater(() -> {
                    classNameField.setText(name);
                    specialtyField.setText(specialty);
                    priceField.setText(finalPriceStr);
                    currencyCombo.setValue(currency);
                    
                    // تعيين المدرب المختار
                    if (trainerId > 0) {
                        for (int i = 0; i < trainerIds.size(); i++) {
                            if (trainerIds.get(i) == trainerId) {
                                trainerCombo.setValue(trainersList.get(i));
                                break;
                            }
                        }
                    }
                    
                    // تعيين الأيام
                    if (days != null && !days.isEmpty() && !days.equals("null")) {
                        daysDisplayLabel.setText(days);
                        daysDisplayLabel.setTextFill(Color.BLACK);
                        selectedDays = days;
                        String[] selectedDaysArray = days.split(", ");
                        for (String day : selectedDaysArray) {
                            for (int i = 0; i < WEEK_DAYS.length; i++) {
                                if (WEEK_DAYS[i].equals(day)) {
                                    daySelections[i] = true;
                                    break;
                                }
                            }
                        }
                    }
                    
                    // تعيين الوقت
                    if (timeRange != null && !timeRange.isEmpty() && !timeRange.equals("null")) {
                        String[] times = timeRange.split("-");
                        if (times.length == 2) {
                            String[] start = times[0].split(":");
                            String[] end = times[1].split(":");
                            
                            if (start.length == 2) {
                                startHourCombo.setValue(start[0]);
                                startMinuteCombo.setValue(start[1]);
                            }
                            if (end.length == 2) {
                                endHourCombo.setValue(end[0]);
                                endMinuteCombo.setValue(end[1]);
                            }
                        }
                        updateTimeDisplay();
                    }
                });
            } else {
                String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Could not find group session with ID: " + editId;
                ErrorDialog.show(primaryStage, "Error", errorMsg);
            }
        } catch (Exception e) {
            e.printStackTrace();
            ErrorDialog.show(primaryStage, "Error", "Failed to load data: " + e.getMessage());
        }
    }

    private void showConfirmationDialog() {
        String className = classNameField.getText().trim();
        String trainer = trainerCombo.getValue() != null ? trainerCombo.getValue() : "Not selected";
        String specialty = specialtyField.getText().trim();
        String price = priceField.getText().trim();
        String currency = currencyCombo.getValue() != null ? currencyCombo.getValue() : "USD ($)";
        String days = daysDisplayLabel.getText().equals("No days selected") ? "None" : daysDisplayLabel.getText();
        String time = getSelectedTime().isEmpty() ? "Not set" : getSelectedTime();
        
        int trainerId = getSelectedTrainerId();
        
        StringBuilder message = new StringBuilder();
        message.append("📋 Group Class Details:\n\n");
        message.append("• Class Name: ").append(className).append("\n");
        message.append("• Trainer: ").append(trainer).append(" (ID: ").append(trainerId > 0 ? trainerId : "N/A").append(")\n");
        message.append("• Specialty: ").append(specialty).append("\n");
        message.append("• Price: ").append(price).append(" ").append(currency).append("\n");
        message.append("• Days: ").append(days).append("\n");
        message.append("• Time: ").append(time).append("\n\n");
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        message.append("🕐 Time: ").append(LocalDateTime.now().format(formatter));
        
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

    private void saveToDatabase() {
        String className = classNameField.getText().trim();
        int trainerId = getSelectedTrainerId();
        String specialty = specialtyField.getText().trim();
        double price = Double.parseDouble(priceField.getText().trim());
        String currency = currencyCombo.getValue() != null ? currencyCombo.getValue() : "USD ($)";
        String days = daysDisplayLabel.getText().equals("No days selected") ? "" : daysDisplayLabel.getText();
        String timeRange = getSelectedTime();

        if (currentUserId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Could not identify current user.");
            return;
        }

        final String finalClassName = className;
        final int finalTrainerId = trainerId;
        final String finalSpecialty = specialty;
        final double finalPrice = price;
        final String finalCurrency = currency;
        final String finalDays = days;
        final String finalTimeRange = timeRange;

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Saving...");
        loadingAlert.setHeaderText(null);
        loadingAlert.setGraphic(loadingIndicator);
        loadingAlert.setContentText(isEditMode ? "Updating group class..." : "Adding new group class...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                if (isEditMode) {
                    updateGroupClass(finalClassName, finalTrainerId, finalSpecialty, finalPrice, 
                                   finalCurrency, finalDays, finalTimeRange, loadingAlert);
                } else {
                    addNewGroupClass(finalClassName, finalTrainerId, finalSpecialty, finalPrice, 
                                   finalCurrency, finalDays, finalTimeRange, loadingAlert);
                }
            } catch (Exception e) {
                Platform.runLater(() -> {
                    loadingAlert.close();
                    
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("duplicate")) {
                        ErrorDialog.show(primaryStage, "Duplicate Error", 
                            "This class name already exists.\nPlease choose a different name.");
                    } else {
                        ErrorDialog.show(primaryStage, "Database Error", "Failed to save: " + errorMessage);
                    }
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void addNewGroupClass(String className, int trainerId, String specialty, double price, 
                                  String currency, String days, String timeRange, Alert loadingAlert) throws Exception {
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_gym_id", currentGymId);
        rpcParams.put("p_name", className);
        rpcParams.put("p_trainer_id", trainerId > 0 ? trainerId : JSONObject.NULL);
        rpcParams.put("p_specialty", specialty);
        rpcParams.put("p_price", price);
        rpcParams.put("p_currency", currency);
        rpcParams.put("p_days", days.isEmpty() ? JSONObject.NULL : days);
        rpcParams.put("p_time_range", timeRange.isEmpty() ? JSONObject.NULL : timeRange);
        rpcParams.put("p_created_by", currentUserId);
        
        JSONObject result = callRPC("add_new_group_session", rpcParams);
        
        if (result != null && result.has("session_id")) {
            int newId = result.getInt("session_id");
            
            // ✅ تسجيل النشاط بعد النجاح مع اسم الحصة
            logActivity("ADD_GROUP_CLASS", "group_sessions", newId, className);
            
            Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Group class added successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to add group class: " + errorMsg);
        }
    }

    private void updateGroupClass(String className, int trainerId, String specialty, double price,
                                  String currency, String days, String timeRange, Alert loadingAlert) throws Exception {
        
        if (editId <= 0) {
            throw new Exception("No session ID found for update. Please try reloading the data.");
        }
        
        System.out.println("Updating group session with ID: " + editId);
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_session_id", editId);
        rpcParams.put("p_name", className);
        rpcParams.put("p_trainer_id", trainerId > 0 ? trainerId : JSONObject.NULL);
        rpcParams.put("p_specialty", specialty);
        rpcParams.put("p_price", price);
        rpcParams.put("p_currency", currency);
        rpcParams.put("p_days", days.isEmpty() ? JSONObject.NULL : days);
        rpcParams.put("p_time_range", timeRange.isEmpty() ? JSONObject.NULL : timeRange);
        rpcParams.put("p_updated_by", currentUserId);
        
        JSONObject result = callRPC("update_group_session", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            
            // ✅ تسجيل النشاط بعد النجاح مع اسم الحصة
            logActivity("EDIT_GROUP_CLASS", "group_sessions", editId, className);
            
            Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Group class updated successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to update group class: " + errorMsg);
        }
    }

    private int getSelectedTrainerId() {
        int selectedIndex = trainerCombo.getSelectionModel().getSelectedIndex();
        if (selectedIndex >= 0 && selectedIndex < trainerIds.size()) {
            return trainerIds.get(selectedIndex);
        }
        return -1;
    }

    private void updateTimeDisplay() {
        String startHour = startHourCombo.getValue();
        String startMinute = startMinuteCombo.getValue();
        String endHour = endHourCombo.getValue();
        String endMinute = endMinuteCombo.getValue();
        
        if (startHour != null && startMinute != null && endHour != null && endMinute != null) {
            String timeStr = startHour + ":" + startMinute + "-" + endHour + ":" + endMinute;
            timeDisplayLabel.setText(timeStr);
            timeDisplayLabel.setTextFill(Color.BLACK);
        } else {
            timeDisplayLabel.setText("Not set");
            timeDisplayLabel.setTextFill(GRAY_DARK);
        }
        checkUnsavedData();
    }
    
    private String getSelectedTime() {
        String startHour = startHourCombo.getValue();
        String startMinute = startMinuteCombo.getValue();
        String endHour = endHourCombo.getValue();
        String endMinute = endMinuteCombo.getValue();
        
        if (startHour != null && startMinute != null && endHour != null && endMinute != null) {
            return startHour + ":" + startMinute + "-" + endHour + ":" + endMinute;
        }
        return "";
    }
    
    private void showDaysSelectionDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Select Days");
        dialog.setHeaderText("Choose days for this group class");
        
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-padding: 20;");
        dialogPane.setPrefSize(300, 350);
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        VBox content = new VBox(15);
        content.setAlignment(Pos.TOP_CENTER);
        
        Button selectAllBtn = new Button("Select All Days");
        selectAllBtn.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;"
        );
        selectAllBtn.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 11));
        
        VBox daysBox = new VBox(8);
        daysBox.setPadding(new Insets(8, 0, 8, 0));
        daysBox.setAlignment(Pos.TOP_LEFT);
        
        CheckBox[] dayCheckBoxes = new CheckBox[WEEK_DAYS.length];
        for (int i = 0; i < WEEK_DAYS.length; i++) {
            dayCheckBoxes[i] = new CheckBox(WEEK_DAYS[i]);
            dayCheckBoxes[i].setFont(Font.font("Segoe UI", 11));
            dayCheckBoxes[i].setSelected(daySelections[i]);
        }
        
        selectAllBtn.setOnAction(e -> {
            boolean selectAll = true;
            for (CheckBox cb : dayCheckBoxes) {
                if (!cb.isSelected()) {
                    selectAll = false;
                    break;
                }
            }
            for (CheckBox cb : dayCheckBoxes) {
                cb.setSelected(!selectAll);
            }
        });
        
        daysBox.getChildren().addAll(dayCheckBoxes);
        
        ScrollPane daysScroll = new ScrollPane(daysBox);
        daysScroll.setFitToWidth(true);
        daysScroll.setPrefHeight(200);
        daysScroll.setStyle("-fx-background: white; -fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-radius: 5;");
        
        content.getChildren().addAll(selectAllBtn, new Separator(), daysScroll);
        dialogPane.setContent(content);
        
        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setText("Confirm");
            okButton.setStyle(
                "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 5;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 5 15 5 15;" +
                "-fx-font-weight: bold;"
            );
        }
        
        Button cancelButton = (Button) dialogPane.lookupButton(ButtonType.CANCEL);
        if (cancelButton != null) {
            cancelButton.setText("Cancel");
            cancelButton.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-color: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-radius: 5;" +
                "-fx-background-radius: 5;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 5 15 5 15;" +
                "-fx-font-weight: bold;"
            );
        }
        
        dialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                StringBuilder selectedDaysBuilder = new StringBuilder();
                for (int i = 0; i < dayCheckBoxes.length; i++) {
                    daySelections[i] = dayCheckBoxes[i].isSelected();
                    if (daySelections[i]) {
                        if (selectedDaysBuilder.length() > 0) selectedDaysBuilder.append(", ");
                        selectedDaysBuilder.append(WEEK_DAYS[i]);
                    }
                }
                selectedDays = selectedDaysBuilder.toString();
                
                if (selectedDays.isEmpty()) {
                    daysDisplayLabel.setText("No days selected");
                    daysDisplayLabel.setTextFill(GRAY_DARK);
                } else {
                    daysDisplayLabel.setText(selectedDays);
                    daysDisplayLabel.setTextFill(Color.BLACK);
                }
                checkUnsavedData();
            }
        });
    }

    private void checkUnsavedData() {
        if (isEditMode && editId > 0) {
            String currentClassName = classNameField.getText().trim();
            int currentTrainerId = getSelectedTrainerId();
            String currentSpecialty = specialtyField.getText().trim();
            double currentPrice = priceField.getText().trim().isEmpty() ? 0.0 : Double.parseDouble(priceField.getText().trim());
            String currentCurrency = currencyCombo.getValue() != null ? currencyCombo.getValue() : "";
            String currentDays = daysDisplayLabel.getText().equals("No days selected") ? "" : daysDisplayLabel.getText();
            String currentTimeRange = getSelectedTime();
            
            boolean classNameChanged = !currentClassName.equals(originalClassName);
            boolean trainerChanged = (currentTrainerId != originalTrainerId);
            boolean specialtyChanged = !currentSpecialty.equals(originalSpecialty);
            boolean priceChanged = (Math.abs(currentPrice - originalPrice) > 0.01);
            boolean currencyChanged = !currentCurrency.equals(originalCurrency);
            boolean daysChanged = !currentDays.equals(originalDays);
            boolean timeChanged = !currentTimeRange.equals(originalTimeRange);
            
            hasUnsavedData = classNameChanged || trainerChanged || specialtyChanged || 
                            priceChanged || currencyChanged || daysChanged || timeChanged;
        } else {
            String selectedTime = getSelectedTime();
            String selectedDaysStr = daysDisplayLabel.getText().equals("No days selected") ? "" : daysDisplayLabel.getText();
            
            hasUnsavedData = !classNameField.getText().trim().isEmpty() ||
                             trainerCombo.getValue() != null ||
                             !specialtyField.getText().trim().isEmpty() ||
                             !priceField.getText().trim().isEmpty() ||
                             !selectedDaysStr.isEmpty() ||
                             !selectedTime.isEmpty();
        }
    }

    private void handleWindowClose(WindowEvent e) {
        if (hasUnsavedData) { e.consume(); showExitConfirmationDialog(); }
    }

    private void showExitConfirmationDialog() {
        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Exit",
            "You have unsaved changes. Are you sure you want to exit without saving?"
        );
        
        if (confirmed) {
            primaryStage.close();
        }
    }

    private boolean validateInputs() {
        if (classNameField.getText().trim().isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Class name is required");
            classNameField.requestFocus(); return false;
        }
        if (trainerCombo.getValue() == null) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select a trainer");
            trainerCombo.requestFocus(); return false;
        }
        if (specialtyField.getText().trim().isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Specialty is required");
            specialtyField.requestFocus(); return false;
        }
        if (priceField.getText().trim().isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Price is required");
            priceField.requestFocus(); return false;
        }
        if (!PRICE_PATTERN.matcher(priceField.getText().trim()).matches()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Price must be a valid number (e.g., 49.99)");
            priceField.requestFocus(); return false;
        }
        if (currencyCombo.getValue() == null) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select currency");
            currencyCombo.requestFocus(); return false;
        }
        
        if (daysDisplayLabel.getText().equals("No days selected")) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select at least one day");
            return false;
        }
        
        if (startHourCombo.getValue() == null || startMinuteCombo.getValue() == null ||
            endHourCombo.getValue() == null || endMinuteCombo.getValue() == null) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select both start and end time");
            return false;
        }
        
        // التحقق من أن وقت النهاية بعد وقت البداية
        int startHour = Integer.parseInt(startHourCombo.getValue());
        int startMinute = Integer.parseInt(startMinuteCombo.getValue());
        int endHour = Integer.parseInt(endHourCombo.getValue());
        int endMinute = Integer.parseInt(endMinuteCombo.getValue());
        
        int startTotal = startHour * 60 + startMinute;
        int endTotal = endHour * 60 + endMinute;
        
        if (endTotal <= startTotal) {
            ErrorDialog.show(primaryStage, "Validation Error", "End time must be after start time");
            return false;
        }
        
        if (currentGymId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Invalid gym ID. Please log in again.");
            return false;
        }
        
        return true;
    }

    // ==================== دوال Supabase ====================

    private JSONObject callRPC(String functionName, JSONObject params) throws Exception {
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
                    }
                }
            }
            return null;
        } catch (Exception e) {
            System.err.println("Error calling RPC " + functionName + ": " + e.getMessage());
            throw e;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private JSONArray callRPCArray(String functionName, JSONObject params) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SUPABASE_URL + "/rest/v1/rpc/" + functionName);
            System.out.println("Calling RPC (array): " + functionName + " with params: " + params.toString());
            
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
            System.out.println("RPC response code for " + functionName + ": " + responseCode);
            
            if (responseCode == 200 || responseCode == 201) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    String responseStr = response.toString();
                    System.out.println("RPC response for " + functionName + ": " + responseStr);
                    
                    if (responseStr != null && !responseStr.isEmpty()) {
                        return new JSONArray(responseStr);
                    }
                }
            }
            return new JSONArray();
        } catch (Exception e) {
            System.err.println("Error calling RPC (array) " + functionName + ": " + e.getMessage());
            throw e;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * تسجيل النشاط في activity_logs
     */
    private void logActivity(String actionType, String targetTable, int targetId, String targetName) {
        try {
            if (currentUserId <= 0) return;
            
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
            
            System.out.println("📝 Logging activity: " + actionType + " - " + targetName);
            
            insertActivityLog(activityLog);
        } catch (Exception e) {
            System.err.println("Error logging activity: " + e.getMessage());
        }
    }

    private void insertActivityLog(JSONObject activityLog) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SUPABASE_URL + "/rest/v1/activity_logs");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("apikey", SUPABASE_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Prefer", "return=minimal");
            conn.setDoOutput(true);
            
            try (OutputStream os = conn.getOutputStream()) {
                os.write(activityLog.toString().getBytes("utf-8"));
                os.flush();
            }
            
            int responseCode = conn.getResponseCode();
            if (responseCode == 201 || responseCode == 204 || responseCode == 200) {
                System.out.println("✅ Activity logged successfully");
            } else {
                System.err.println("⚠️ Failed to log activity, response code: " + responseCode);
            }
        } catch (Exception e) {
            System.err.println("Error inserting activity log: " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // ==================== دوال مساعدة للواجهة ====================

    private Label createLabel(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 11));
        label.setTextFill(GRAY_DARK);
        return label;
    }

    private TextField createTextField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 10; -fx-border-color: #dee2e6; -fx-border-radius: 10; -fx-border-width: 1; -fx-padding: 8; -fx-font-size: 11;");
        return field;
    }

    private Circle createCircle(double x, double y, double r, Color color) {
        Circle c = new Circle(x, y, r);
        c.setFill(color);
        return c;
    }

    private Text createGradientText(String content, int size, Stop[] stops) {
        Text t = new Text(content);
        t.setFont(Font.font("Montserrat", FontWeight.EXTRA_BOLD, size));
        t.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops));
        return t;
    }

    private Button createStyledButton(String text, boolean isPrimary) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        btn.setPrefWidth(150);
        btn.setPrefHeight(35);
        
        if (isPrimary) {
            btn.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand;");
            btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #FFA500; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand;"));
            btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand;"));
        } else {
            btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 2;");
            btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #FFF4E6; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 2;"));
            btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 2;"));
        }
        return btn;
    }

    private String toRgbString(Color color) {
        return String.format("rgb(%d, %d, %d)", 
            (int)(color.getRed() * 255),
            (int)(color.getGreen() * 255), 
            (int)(color.getBlue() * 255));
    }

    public static void main(String[] args) {
        launch(args);
    }
}