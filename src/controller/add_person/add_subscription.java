// ==================== ملف: controller/add_person/add_subscription.java (معدل مع تسجيل الأحداث بشكل صحيح) ====================
package controller.add_person;

import controller.manager_dashboard;
import controller.dialogs.*;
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
import java.util.ArrayList;
import java.util.List;
import javafx.animation.ScaleTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ParallelTransition;

public class add_subscription extends Application {

    private static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    private static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    private static final Color SUCCESS_GREEN = Color.rgb(40, 167, 69);
    
    // ثوابت Supabase
    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    
    // بيانات المستخدم - نستخدم user_id مباشرة
    private int currentUserId;
    private int currentGymId;
    private String currentUsername;
    
    // متغيرات التعديل - نستقبل فقط ID ونوع العنصر
    private int editId = -1;
    private String editType = "";
    private boolean isEditMode = false;
    
    private Stage primaryStage;
    private boolean hasUnsavedData = false;
    
    // المتغيرات الأصلية للتحقق من التغييرات
    private String originalName = "";
    private String originalDuration = "";
    private String originalPrice = "";
    private String originalCurrency = "";
    private String originalSessions = "";
    private List<Integer> originalTrainerIds = new ArrayList<>();
    private List<Integer> originalMachineIds = new ArrayList<>();
    
    // Regex للتحقق
    private static final String PRICE_REGEX = "^[0-9]+\\.?[0-9]*$";
    private static final Pattern PRICE_PATTERN = Pattern.compile(PRICE_REGEX);
    
    // حقول الإدخال
    private TextField nameField;
    private ComboBox<String> durationCombo;
    private TextField priceField;
    private ComboBox<String> currencyCombo;
    private TextField sessionsField;
    
    // حقول المدربين
    private Button selectTrainersButton;
    private VBox trainersContainer;
    private ObservableList<String> selectedTrainersList;
    private ObservableList<Integer> selectedTrainerIdsList;
    private String selectedTrainers = "";
    
    // حقول الالات
    private Button selectEquipmentButton;
    private VBox equipmentContainer;
    private ObservableList<String> selectedEquipmentList;
    private ObservableList<Integer> selectedEquipmentIdsList;
    private String selectedEquipment = "";
    
    // قوائم البيانات من قاعدة البيانات
    private List<TrainerInfo> trainersFromDB = new ArrayList<>();
    private List<MachineInfo> machinesFromDB = new ArrayList<>();
    
    // خيارات المدة
    private final String[] DURATIONS = {
        "1 Week", "2 Weeks", "1 Month", "3 Months", "6 Months", "1 Year"
    };
    
    // خيارات العملة
    private final String[] CURRENCIES = {
        "USD ($)", "EUR (€)", "DZD (د.ج)"
    };
    
    // كلاس مساعد للمدربين
    private static class TrainerInfo {
        int id;
        String name;
        boolean selected;
        
        TrainerInfo(int id, String name) {
            this.id = id;
            this.name = name;
            this.selected = false;
        }
    }
    
    // كلاس مساعد للآلات
    private static class MachineInfo {
        int id;
        String name;
        boolean selected;
        
        MachineInfo(int id, String name) {
            this.id = id;
            this.name = name;
            this.selected = false;
        }
    }

    public void setUserData(int userId, int gymId, String username) {
        this.currentUserId = userId;
        this.currentGymId = gymId;
        this.currentUsername = username;
    }

    // دالة جديدة لاستقبال ID فقط من dashboard
    public void setEditId(int id, String type) {
        this.editId = id;
        this.editType = type;
        this.isEditMode = true;
        System.out.println("Edit mode activated: ID=" + id + ", Type=" + type);
    }

    // دالة جلب بيانات الاشتراك من قاعدة البيانات للتعديل
    private void loadDataForEdit() {
        try {
            if (editId <= 0) {
                ErrorDialog.show(primaryStage, "Error", "Invalid ID for editing");
                return;
            }

            System.out.println("Loading data for edit: ID=" + editId + ", Type=" + editType);

            if ("subscription".equals(editType)) {
                // استخدام RPC لجلب بيانات الاشتراك مع التفاصيل
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_subscription_id", editId);
                
                JSONObject result = callRPC("get_subscription_by_id", rpcParams);
                
                if (result != null && result.has("subscription_id")) {
                    final String name = result.optString("name", "");
                    final int durationDays = result.optInt("duration", 0);
                    final int sessionCount = result.optInt("session_count", 0);
                    final double price = result.optDouble("price", 0.0);
                    final String currency = result.optString("currency", "USD ($)");
                    
                    // حفظ القيم الأصلية
                    originalName = name;
                    originalDuration = convertDaysToDuration(durationDays);
                    originalSessions = String.valueOf(sessionCount);
                    originalPrice = String.valueOf(price);
                    originalCurrency = currency;
                    
                    // جلب المدربين المرتبطين
                    JSONArray trainerIds = result.optJSONArray("trainer_ids");
                    originalTrainerIds.clear();
                    if (trainerIds != null) {
                        for (int i = 0; i < trainerIds.length(); i++) {
                            originalTrainerIds.add(trainerIds.getInt(i));
                        }
                    }
                    
                    // جلب الآلات المرتبطة
                    JSONArray machineIds = result.optJSONArray("machine_ids");
                    originalMachineIds.clear();
                    if (machineIds != null) {
                        for (int i = 0; i < machineIds.length(); i++) {
                            originalMachineIds.add(machineIds.getInt(i));
                        }
                    }
                    
                    final String finalDurationStr = convertDaysToDuration(durationDays);
                    final String finalPriceStr = String.valueOf(price);
                    final String finalSessionsStr = String.valueOf(sessionCount);
                    
                    // تعبئة الحقول
                    javafx.application.Platform.runLater(() -> {
                        nameField.setText(name);
                        sessionsField.setText(finalSessionsStr);
                        durationCombo.setValue(finalDurationStr);
                        priceField.setText(finalPriceStr);
                        currencyCombo.setValue(currency);
                        
                        // تعبئة المدربين
                        selectedTrainerIdsList.clear();
                        selectedTrainersList.clear();
                        for (Integer trainerId : originalTrainerIds) {
                            for (TrainerInfo t : trainersFromDB) {
                                if (t.id == trainerId) {
                                    t.selected = true;
                                    selectedTrainersList.add(t.name);
                                    selectedTrainerIdsList.add(t.id);
                                    break;
                                }
                            }
                        }
                        updateTrainersContainer();
                        
                        // تعبئة الآلات
                        selectedEquipmentIdsList.clear();
                        selectedEquipmentList.clear();
                        for (Integer machineId : originalMachineIds) {
                            for (MachineInfo m : machinesFromDB) {
                                if (m.id == machineId) {
                                    m.selected = true;
                                    selectedEquipmentList.add(m.name);
                                    selectedEquipmentIdsList.add(m.id);
                                    break;
                                }
                            }
                        }
                        updateEquipmentContainer();
                    });
                    
                    System.out.println("Data loaded successfully: SubscriptionID=" + editId);
                } else {
                    String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Could not find subscription with ID: " + editId;
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            ErrorDialog.show(primaryStage, "Error", "Failed to load data: " + e.getMessage());
        }
    }

    private String convertDaysToDuration(int days) {
        if (days <= 7) return "1 Week";
        if (days <= 14) return "2 Weeks";
        if (days <= 30) return "1 Month";
        if (days <= 90) return "3 Months";
        if (days <= 180) return "6 Months";
        if (days <= 365) return "1 Year";
        return "1 Month";
    }

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        
        // تحميل البيانات من قاعدة البيانات أولاً باستخدام RPC
        loadTrainersFromDatabase();
        loadMachinesFromDatabase();
        
        stage.setTitle(isEditMode ? "GYM POWER PRO - Edit Subscription" : "GYM POWER PRO - Add Subscription");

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

        // الهيدر - تعديل: إزالة معلومات المستخدم
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setMaxWidth(900);
        headerBox.prefWidthProperty().bind(contentBox.widthProperty());

        HBox logoContainer = new HBox(8);
        logoContainer.setAlignment(Pos.CENTER_LEFT);
        
        Text gymText = createGradientText("GYM", 24, 
            new Stop[] { new Stop(0, Color.rgb(40,40,40)), new Stop(1, Color.rgb(80,80,80)) });
        Text powerText = createGradientText("POWER", 24,
            new Stop[] { new Stop(0, Color.rgb(255,100,0)), new Stop(0.5, Color.rgb(255,150,0)), new Stop(1, Color.rgb(255,200,0)) });
        
        Text muscleIcon = new Text("💪");
        muscleIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 30));
        muscleIcon.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
            new Stop[] { new Stop(0, Color.rgb(255,100,0)), new Stop(1, Color.rgb(255,200,0)) }));
        applyMuscleAnimation(muscleIcon);

        logoContainer.getChildren().addAll(gymText, powerText, muscleIcon);

        Text pageTitle = new Text(isEditMode ? "Edit Subscription" : "Add New Subscription");
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        pageTitle.setFill(ORANGE_PRIMARY);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        headerBox.getChildren().addAll(logoContainer, spacer, pageTitle);

        // بطاقة المحتوى
        VBox card = new VBox(20);
        card.setAlignment(Pos.TOP_CENTER);
        card.setPrefWidth(700);
        card.setMinWidth(700);
        card.setMaxWidth(700);
        card.setPadding(new Insets(30, 40, 40, 40));
        
        DropShadow cardShadow = new DropShadow();
        cardShadow.setColor(Color.rgb(0, 0, 0, 0.08));
        cardShadow.setRadius(20);
        cardShadow.setOffsetY(8);
        card.setEffect(cardShadow);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 25; -fx-border-color: rgba(255,107,53,0.2); -fx-border-radius: 25; -fx-border-width: 1;");

        // GridPane
        GridPane formGrid = new GridPane();
        formGrid.setHgap(15);
        formGrid.setVgap(15);
        formGrid.setAlignment(Pos.CENTER);
        formGrid.setPadding(new Insets(10, 0, 10, 0));
        formGrid.setPrefWidth(620);
        formGrid.setMinWidth(620);

        // ========== الصف 1: اسم الاشتراك والمدة ==========
        nameField = createTextField("Subscription Name");
        nameField.textProperty().addListener((obs, old, nw) -> checkUnsavedData());
        nameField.setPrefWidth(300);
        
        durationCombo = new ComboBox<>();
        durationCombo.setPromptText("Select Duration");
        durationCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 10; -fx-border-color: #dee2e6; -fx-border-radius: 10; -fx-padding: 0 10;");
        durationCombo.setItems(FXCollections.observableArrayList(DURATIONS));
        durationCombo.setPrefWidth(300);
        durationCombo.valueProperty().addListener((obs, old, nw) -> checkUnsavedData());

        formGrid.add(createLabel("Name *"), 0, 0);
        formGrid.add(nameField, 0, 1);
        formGrid.add(createLabel("Duration *"), 1, 0);
        formGrid.add(durationCombo, 1, 1);

        // ========== الصف 2: السعر والعملة ==========
        priceField = createTextField("Price");
        priceField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.isEmpty() && !PRICE_PATTERN.matcher(newValue).matches()) {
                priceField.setText(oldValue);
            }
            checkUnsavedData();
        });
        priceField.setPrefWidth(300);
        
        currencyCombo = new ComboBox<>();
        currencyCombo.setPromptText("Currency");
        currencyCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 10; -fx-border-color: #dee2e6; -fx-border-radius: 10; -fx-padding: 0 10;");
        currencyCombo.setItems(FXCollections.observableArrayList(CURRENCIES));
        currencyCombo.setPrefWidth(300);
        currencyCombo.setValue("USD ($)");
        currencyCombo.valueProperty().addListener((obs, old, nw) -> checkUnsavedData());

        formGrid.add(createLabel("Price *"), 0, 2);
        formGrid.add(priceField, 0, 3);
        formGrid.add(createLabel("Currency *"), 1, 2);
        formGrid.add(currencyCombo, 1, 3);

        // ========== الصف 3: عدد الجلسات ==========
        sessionsField = createTextField("Number of Sessions (e.g., 12, 36, 144)");
        sessionsField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.isEmpty() && !newValue.matches("^[0-9]*$")) {
                sessionsField.setText(oldValue);
            }
            checkUnsavedData();
        });
        sessionsField.setPrefWidth(620);
        
        formGrid.add(createLabel("Sessions *"), 0, 4);
        formGrid.add(sessionsField, 0, 5, 2, 1);

        // ========== الصف 4: القائمتين بجانب بعض (المدربين والالات) ==========
        HBox listsBox = new HBox(20);
        listsBox.setAlignment(Pos.CENTER_LEFT);
        listsBox.setPrefWidth(620);
        listsBox.setMinWidth(620);
        listsBox.setMaxWidth(620);

        // قسم المدربين
        VBox trainersSection = new VBox(10);
        trainersSection.setAlignment(Pos.TOP_LEFT);
        trainersSection.setPrefWidth(300);
        trainersSection.setMinWidth(300);
        trainersSection.setMaxWidth(300);
        
        HBox trainersButtonBox = new HBox(10);
        trainersButtonBox.setAlignment(Pos.CENTER_LEFT);
        
        selectTrainersButton = new Button("Select Trainers");
        selectTrainersButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;"
        );
        selectTrainersButton.setOnAction(e -> showTrainersSelectionDialog());
        
        trainersButtonBox.getChildren().add(selectTrainersButton);
        
        selectedTrainersList = FXCollections.observableArrayList();
        selectedTrainerIdsList = FXCollections.observableArrayList();
        trainersContainer = new VBox(3);
        trainersContainer.setPadding(new Insets(8));
        trainersContainer.setStyle(
            "-fx-background-color: #f8f9fa;" +
            "-fx-background-radius: 10;"
        );
        
        ScrollPane trainersScroll = new ScrollPane(trainersContainer);
        trainersScroll.setFitToWidth(true);
        trainersScroll.setPrefHeight(100);
        trainersScroll.setMinHeight(100);
        trainersScroll.setMaxHeight(100);
        trainersScroll.setPrefWidth(300);
        trainersScroll.setMinWidth(300);
        trainersScroll.setMaxWidth(300);
        trainersScroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: #dee2e6; -fx-border-radius: 10;");
        
        trainersSection.getChildren().addAll(createLabel("Trainers"), trainersButtonBox, trainersScroll);

        // قسم الالات
        VBox equipmentSection = new VBox(10);
        equipmentSection.setAlignment(Pos.TOP_LEFT);
        equipmentSection.setPrefWidth(300);
        equipmentSection.setMinWidth(300);
        equipmentSection.setMaxWidth(300);
        
        HBox equipmentButtonBox = new HBox(10);
        equipmentButtonBox.setAlignment(Pos.CENTER_LEFT);
        
        selectEquipmentButton = new Button("Select Equipment");
        selectEquipmentButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;"
        );
        selectEquipmentButton.setOnAction(e -> showEquipmentSelectionDialog());
        
        equipmentButtonBox.getChildren().add(selectEquipmentButton);
        
        selectedEquipmentList = FXCollections.observableArrayList();
        selectedEquipmentIdsList = FXCollections.observableArrayList();
        equipmentContainer = new VBox(3);
        equipmentContainer.setPadding(new Insets(8));
        equipmentContainer.setStyle(
            "-fx-background-color: #f8f9fa;" +
            "-fx-background-radius: 10;"
        );
        
        ScrollPane equipmentScroll = new ScrollPane(equipmentContainer);
        equipmentScroll.setFitToWidth(true);
        equipmentScroll.setPrefHeight(100);
        equipmentScroll.setMinHeight(100);
        equipmentScroll.setMaxHeight(100);
        equipmentScroll.setPrefWidth(300);
        equipmentScroll.setMinWidth(300);
        equipmentScroll.setMaxWidth(300);
        equipmentScroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: #dee2e6; -fx-border-radius: 10;");
        
        equipmentSection.getChildren().addAll(createLabel("Equipment"), equipmentButtonBox, equipmentScroll);

        listsBox.getChildren().addAll(trainersSection, equipmentSection);
        formGrid.add(listsBox, 0, 6, 2, 1);

        // ========== إضافة اختصارات لوحة المفاتيح ==========
        Scene scene = new Scene(root, 800, 650);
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
                    showHelpDialog();
                    break;
            }
        });

        // الأزرار
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));

        Button saveButton = createStyledButton(isEditMode ? "Update Subscription" : "Save Subscription", true);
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
        HBox footerBox = new HBox();
        footerBox.setAlignment(Pos.CENTER);
        footerBox.setPadding(new Insets(10, 0, 20, 0));
        Text footerText = new Text("GYM POWER PRO © 2024 - Subscription Management");
        footerText.setFont(Font.font("Segoe UI", 10));
        footerText.setFill(Color.rgb(173, 181, 189));
        footerBox.getChildren().add(footerText);

        card.getChildren().addAll(formGrid, buttonBox, helpBox);
        contentBox.getChildren().addAll(headerBox, card, footerBox);
        VBox.setVgrow(card, Priority.ALWAYS);

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(200);
        primaryStage.setMinHeight(100);
        primaryStage.setOnCloseRequest(this::handleWindowClose);
        primaryStage.show();

        // بعد عرض النافذة، إذا كان في وضع التعديل، قم بتحميل البيانات
        javafx.application.Platform.runLater(() -> {
            if (isEditMode) {
                loadDataForEdit();
            }
        });

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), root);
        fadeIn.setFromValue(0); fadeIn.setToValue(1); fadeIn.play();
    }

    private void showHelpDialog() {
        InfoDialog.show(primaryStage, "Help - Keyboard Shortcuts", 
            "Ctrl+Enter : Save the form\n" +
            "Escape : Cancel/Exit\n" +
            "F1 : Show this help");
    }

    /**
     * دالة عرض نافذة تأكيد قبل الحفظ باستخدام ConfirmationDialog
     */
    private void showConfirmationDialog() {
        // جمع معلومات الاشتراك
        String name = nameField.getText().trim();
        String duration = durationCombo.getValue();
        String price = priceField.getText().trim();
        String currency = currencyCombo.getValue();
        String sessions = sessionsField.getText().trim();
        
        String trainersText = selectedTrainersList.isEmpty() ? "None" : String.join(", ", selectedTrainersList);
        String equipmentText = selectedEquipmentList.isEmpty() ? "None" : String.join(", ", selectedEquipmentList);
        
        // إنشاء رسالة التأكيد
        StringBuilder message = new StringBuilder();
        message.append("📋 Subscription Details:\n\n");
        message.append("• Name: ").append(name).append("\n");
        message.append("• Duration: ").append(duration).append("\n");
        message.append("• Price: ").append(price).append(" ").append(currency).append("\n");
        message.append("• Sessions: ").append(sessions).append(" sessions\n");
        message.append("• Trainers: ").append(trainersText).append("\n");
        message.append("• Equipment: ").append(equipmentText).append("\n\n");
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        message.append("🕐 Time: ").append(LocalDateTime.now().format(formatter));
        
        String title = isEditMode ? "Confirm Update" : "Confirm Addition";
        String confirmText = isEditMode ? "Update" : "Add";
        
        // استخدام ConfirmationDialog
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

    private void loadTrainersFromDatabase() {
        trainersFromDB.clear();
        try {
            // استخدام RPC لجلب المدربين
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_gym_id", currentGymId);
            
            JSONArray results = callRPCArray("get_trainers_with_details", rpcParams);
            
            if (results != null) {
                for (int i = 0; i < results.length(); i++) {
                    JSONObject trainer = results.getJSONObject(i);
                    
                    int id = trainer.getInt("id");
                    String firstName = trainer.optString("first_name", "");
                    String lastName = trainer.optString("last_name", "");
                    String name = firstName + " " + lastName;
                    
                    trainersFromDB.add(new TrainerInfo(id, name));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadMachinesFromDatabase() {
        machinesFromDB.clear();
        try {
            // استخدام RPC لجلب الآلات
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_gym_id", currentGymId);
            
            JSONArray results = callRPCArray("get_machines_by_gym", rpcParams);
            
            if (results != null) {
                for (int i = 0; i < results.length(); i++) {
                    JSONObject machine = results.getJSONObject(i);
                    
                    int id = machine.getInt("id");
                    String name = machine.optString("name", "");
                    
                    machinesFromDB.add(new MachineInfo(id, name));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void saveToDatabase() {
        String name = nameField.getText().trim();
        String durationStr = durationCombo.getValue();
        int duration = parseDuration(durationStr);
        int sessionCount = Integer.parseInt(sessionsField.getText().trim());
        double price = Double.parseDouble(priceField.getText().trim());
        String currency = currencyCombo.getValue();
        if (currency == null) currency = "USD ($)";

        // إنشاء متغيرات final للاستخدام داخل lambda
        final String finalName = name;
        final int finalDuration = duration;
        final int finalSessionCount = sessionCount;
        final double finalPrice = price;
        final String finalCurrency = currency;

        // إظهار مؤشر التحميل
        ProgressIndicator loadingIndicator = new ProgressIndicator();
        loadingIndicator.setMaxSize(30, 30);
        
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Saving...");
        loadingAlert.setHeaderText(null);
        loadingAlert.setGraphic(loadingIndicator);
        loadingAlert.setContentText(isEditMode ? "Updating subscription..." : "Adding new subscription...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                if (isEditMode) {
                    updateSubscription(finalName, finalDuration, finalSessionCount, finalPrice, finalCurrency, loadingAlert);
                } else {
                    addNewSubscription(finalName, finalDuration, finalSessionCount, finalPrice, finalCurrency, loadingAlert);
                }
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    loadingAlert.close();
                    
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("duplicate")) {
                        ErrorDialog.show(primaryStage, "Duplicate Error", 
                            "This subscription name already exists.\nPlease choose a different name.");
                    } else {
                        ErrorDialog.show(primaryStage, "Database Error", "Failed to save subscription: " + errorMessage);
                    }
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void addNewSubscription(String name, int duration, int sessionCount, double price, String currency, Alert loadingAlert) throws Exception {
        
        // استخدام RPC لإضافة اشتراك جديد
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_gym_id", currentGymId);
        rpcParams.put("p_name", name);
        rpcParams.put("p_duration", duration);
        rpcParams.put("p_session_count", sessionCount);
        rpcParams.put("p_price", price);
        rpcParams.put("p_currency", currency);
        rpcParams.put("p_created_by", currentUserId);
        
        // تحويل قوائم المدربين والآلات إلى JSON arrays
        JSONArray trainerIdsArray = new JSONArray();
        for (Integer trainerId : selectedTrainerIdsList) {
            trainerIdsArray.put(trainerId);
        }
        rpcParams.put("p_trainer_ids", trainerIdsArray);
        
        JSONArray machineIdsArray = new JSONArray();
        for (Integer machineId : selectedEquipmentIdsList) {
            machineIdsArray.put(machineId);
        }
        rpcParams.put("p_machine_ids", machineIdsArray);
        
        // استدعاء دالة RPC في Supabase
        JSONObject result = callRPC("add_new_subscription", rpcParams);
        
        if (result != null && result.has("subscription_id")) {
            int subscriptionId = result.getInt("subscription_id");
            
            // ✅ تسجيل النشاط بعد النجاح مع اسم الاشتراك
            logActivity("ADD_SUBSCRIPTION", "subscriptions", subscriptionId, name);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Subscription added successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to create subscription: " + errorMsg);
        }
    }

    private void updateSubscription(String name, int duration, int sessionCount, double price, String currency, Alert loadingAlert) throws Exception {
        
        // التحقق من وجود subscriptionId
        if (editId <= 0) {
            throw new Exception("No subscription ID found for update. Please try reloading the data.");
        }
        
        System.out.println("Updating subscription with ID: " + editId);
        
        // استخدام RPC لتحديث بيانات الاشتراك
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_subscription_id", editId);
        rpcParams.put("p_name", name);
        rpcParams.put("p_duration", duration);
        rpcParams.put("p_session_count", sessionCount);
        rpcParams.put("p_price", price);
        rpcParams.put("p_currency", currency);
        rpcParams.put("p_updated_by", currentUserId);
        
        // تحويل قوائم المدربين والآلات إلى JSON arrays
        JSONArray trainerIdsArray = new JSONArray();
        for (Integer trainerId : selectedTrainerIdsList) {
            trainerIdsArray.put(trainerId);
        }
        rpcParams.put("p_trainer_ids", trainerIdsArray);
        
        JSONArray machineIdsArray = new JSONArray();
        for (Integer machineId : selectedEquipmentIdsList) {
            machineIdsArray.put(machineId);
        }
        rpcParams.put("p_machine_ids", machineIdsArray);
        
        // استدعاء دالة RPC في Supabase
        JSONObject result = callRPC("update_subscription", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            
            // ✅ تسجيل النشاط بعد النجاح مع اسم الاشتراك
            logActivity("EDIT_SUBSCRIPTION", "subscriptions", editId, name);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Subscription updated successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to update subscription: " + errorMsg);
        }
    }

    private int parseDuration(String durationStr) {
        if (durationStr == null) return 0;
        String[] parts = durationStr.split(" ");
        int value = Integer.parseInt(parts[0]);
        String unit = parts[1].toLowerCase();
        
        if (unit.startsWith("week")) return value * 7;
        if (unit.startsWith("month")) return value * 30;
        if (unit.startsWith("year")) return value * 365;
        return value;
    }

    /**
     * تسجيل النشاط مباشرة في activity_logs مع اسم العنصر
     */
    private void logActivity(String actionType, String targetTable, int targetId, String targetName) {
        try {
            if (currentUserId <= 0) {
                System.out.println("User ID " + currentUserId + " not found.");
                return;
            }
            
            // تنسيق التاريخ
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS");
            String formattedTime = now.format(formatter);
            
            JSONObject activityLog = new JSONObject();
            activityLog.put("user_id", currentUserId);
            activityLog.put("action_type", actionType);
            activityLog.put("target_table", targetTable);
            activityLog.put("target_id", targetId);
            activityLog.put("target_name", targetName); // هذا السطر مهم جداً
            activityLog.put("action_time", formattedTime);
            
            System.out.println("📝 Inserting activity: " + actionType + " - " + targetName + " (ID: " + targetId + ")");
            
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

    /**
     * إدراج سجل النشاط مباشرة في جدول activity_logs
     */
    private boolean insertActivityLog(JSONObject activityLog) {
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

    /**
     * استدعاء دالة RPC في Supabase (ترجع JSONObject)
     */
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
                    } else {
                        JSONObject emptyResult = new JSONObject();
                        emptyResult.put("success", true);
                        return emptyResult;
                    }
                }
            } else {
                // قراءة خطأ الاستجابة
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

    /**
     * استدعاء دالة RPC في Supabase (ترجع JSONArray)
     */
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
                    } else {
                        return new JSONArray();
                    }
                }
            } else {
                // قراءة خطأ الاستجابة
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    System.err.println("RPC error response for " + functionName + ": " + response.toString());
                }
                return null;
            }
            
        } catch (Exception e) {
            System.err.println("Error calling RPC (array) " + functionName + ": " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void updateTrainersContainer() {
        trainersContainer.getChildren().clear();
        for (String trainer : selectedTrainersList) {
            Label nameLabel = new Label("• " + trainer);
            nameLabel.setFont(Font.font("Segoe UI", 10));
            nameLabel.setTextFill(Color.rgb(50, 50, 50));
            nameLabel.setPadding(new Insets(2, 0, 2, 0));
            trainersContainer.getChildren().add(nameLabel);
        }
        
        if (selectedTrainersList.isEmpty()) {
            Label emptyLabel = new Label("No trainers selected");
            emptyLabel.setFont(Font.font("Segoe UI", FontWeight.LIGHT, 10));
            emptyLabel.setTextFill(GRAY_DARK);
            emptyLabel.setPadding(new Insets(2, 0, 2, 0));
            trainersContainer.getChildren().add(emptyLabel);
        }
    }
    
    private void updateEquipmentContainer() {
        equipmentContainer.getChildren().clear();
        for (String item : selectedEquipmentList) {
            Label nameLabel = new Label("• " + item);
            nameLabel.setFont(Font.font("Segoe UI", 10));
            nameLabel.setTextFill(Color.rgb(50, 50, 50));
            nameLabel.setPadding(new Insets(2, 0, 2, 0));
            equipmentContainer.getChildren().add(nameLabel);
        }
        
        if (selectedEquipmentList.isEmpty()) {
            Label emptyLabel = new Label("No equipment selected");
            emptyLabel.setFont(Font.font("Segoe UI", FontWeight.LIGHT, 10));
            emptyLabel.setTextFill(GRAY_DARK);
            emptyLabel.setPadding(new Insets(2, 0, 2, 0));
            equipmentContainer.getChildren().add(emptyLabel);
        }
    }
    
    private void showTrainersSelectionDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Select Trainers");
        dialog.setHeaderText("Choose trainers for this subscription");
        
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-padding: 20;");
        dialogPane.setPrefSize(400, 500);
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        VBox content = new VBox(15);
        content.setAlignment(Pos.TOP_CENTER);
        content.setStyle("-fx-text-fill: black; -fx-background-color: white;");
        
        Button selectAllBtn = new Button("Select All Trainers");
        selectAllBtn.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;"
        );
        selectAllBtn.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 11));
        
        VBox trainersBox = new VBox(8);
        trainersBox.setPadding(new Insets(8, 0, 8, 0));
        trainersBox.setAlignment(Pos.TOP_LEFT);
        trainersBox.setStyle("-fx-background-color: white;");
        
        CheckBox[] trainerCheckBoxes = new CheckBox[trainersFromDB.size()];
        for (int i = 0; i < trainersFromDB.size(); i++) {
            TrainerInfo trainer = trainersFromDB.get(i);
            trainerCheckBoxes[i] = new CheckBox(trainer.name);
            trainerCheckBoxes[i].setFont(Font.font("Segoe UI", 11));
            trainerCheckBoxes[i].setSelected(trainer.selected);
            trainerCheckBoxes[i].setStyle("-fx-text-fill: black;");
        }
        
        selectAllBtn.setOnAction(e -> {
            boolean selectAll = true;
            for (CheckBox cb : trainerCheckBoxes) {
                if (!cb.isSelected()) {
                    selectAll = false;
                    break;
                }
            }
            for (CheckBox cb : trainerCheckBoxes) {
                cb.setSelected(!selectAll);
            }
        });
        
        trainersBox.getChildren().addAll(trainerCheckBoxes);
        
        ScrollPane trainersScroll = new ScrollPane(trainersBox);
        trainersScroll.setFitToWidth(true);
        trainersScroll.setPrefHeight(300);
        trainersScroll.setStyle("-fx-background: white; -fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-radius: 5;");
        
        content.getChildren().addAll(selectAllBtn, new Separator(), trainersScroll);
        
        dialogPane.setContent(content);
        
        // تخصيص أزرار الحوار
        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setText("Confirm");
            BaseDialog.styleButton(okButton, ORANGE_PRIMARY);
            okButton.setPrefWidth(90);
        }
        
        Button cancelButton = (Button) dialogPane.lookupButton(ButtonType.CANCEL);
        if (cancelButton != null) {
            cancelButton.setText("Cancel");
            cancelButton.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-color: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-radius: 5;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 8 20 8 20;" +
                "-fx-font-weight: bold;"
            );
            cancelButton.setPrefWidth(90);
        }
        
        dialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                StringBuilder selected = new StringBuilder();
                selectedTrainersList.clear();
                selectedTrainerIdsList.clear();
                for (int i = 0; i < trainerCheckBoxes.length; i++) {
                    trainersFromDB.get(i).selected = trainerCheckBoxes[i].isSelected();
                    if (trainersFromDB.get(i).selected) {
                        if (selected.length() > 0) selected.append(", ");
                        selected.append(trainersFromDB.get(i).name);
                        selectedTrainersList.add(trainersFromDB.get(i).name);
                        selectedTrainerIdsList.add(trainersFromDB.get(i).id);
                    }
                }
                selectedTrainers = selected.toString();
                updateTrainersContainer();
                checkUnsavedData();
            }
        });
    }
    
    private void showEquipmentSelectionDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Select Equipment");
        dialog.setHeaderText("Choose equipment included in this subscription");
        
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-padding: 20;");
        dialogPane.setPrefSize(450, 550);
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        VBox content = new VBox(15);
        content.setAlignment(Pos.TOP_CENTER);
        content.setStyle("-fx-text-fill: black; -fx-background-color: white;");
        
        Button selectAllBtn = new Button("Select All Equipment");
        selectAllBtn.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;"
        );
        selectAllBtn.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 11));
        
        VBox equipmentBox = new VBox(8);
        equipmentBox.setPadding(new Insets(8, 0, 8, 0));
        equipmentBox.setAlignment(Pos.TOP_LEFT);
        equipmentBox.setStyle("-fx-background-color: white;");
        
        CheckBox[] equipmentCheckBoxes = new CheckBox[machinesFromDB.size()];
        for (int i = 0; i < machinesFromDB.size(); i++) {
            MachineInfo machine = machinesFromDB.get(i);
            equipmentCheckBoxes[i] = new CheckBox(machine.name);
            equipmentCheckBoxes[i].setFont(Font.font("Segoe UI", 11));
            equipmentCheckBoxes[i].setSelected(machine.selected);
            equipmentCheckBoxes[i].setStyle("-fx-text-fill: black;");
        }
        
        selectAllBtn.setOnAction(e -> {
            boolean selectAll = true;
            for (CheckBox cb : equipmentCheckBoxes) {
                if (!cb.isSelected()) {
                    selectAll = false;
                    break;
                }
            }
            for (CheckBox cb : equipmentCheckBoxes) {
                cb.setSelected(!selectAll);
            }
        });
        
        equipmentBox.getChildren().addAll(equipmentCheckBoxes);
        
        ScrollPane equipmentScroll = new ScrollPane(equipmentBox);
        equipmentScroll.setFitToWidth(true);
        equipmentScroll.setPrefHeight(350);
        equipmentScroll.setStyle("-fx-background: white; -fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-radius: 5;");
        
        content.getChildren().addAll(selectAllBtn, new Separator(), equipmentScroll);
        
        dialogPane.setContent(content);
        
        // تخصيص أزرار الحوار
        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setText("Confirm");
            BaseDialog.styleButton(okButton, ORANGE_PRIMARY);
            okButton.setPrefWidth(90);
        }
        
        Button cancelButton = (Button) dialogPane.lookupButton(ButtonType.CANCEL);
        if (cancelButton != null) {
            cancelButton.setText("Cancel");
            cancelButton.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-color: " + toRgbString(GRAY_DARK) + ";" +
                "-fx-border-radius: 5;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 8 20 8 20;" +
                "-fx-font-weight: bold;"
            );
            cancelButton.setPrefWidth(90);
        }
        
        dialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                StringBuilder selected = new StringBuilder();
                selectedEquipmentList.clear();
                selectedEquipmentIdsList.clear();
                for (int i = 0; i < equipmentCheckBoxes.length; i++) {
                    machinesFromDB.get(i).selected = equipmentCheckBoxes[i].isSelected();
                    if (machinesFromDB.get(i).selected) {
                        if (selected.length() > 0) selected.append(", ");
                        selected.append(machinesFromDB.get(i).name);
                        selectedEquipmentList.add(machinesFromDB.get(i).name);
                        selectedEquipmentIdsList.add(machinesFromDB.get(i).id);
                    }
                }
                selectedEquipment = selected.toString();
                updateEquipmentContainer();
                checkUnsavedData();
            }
        });
    }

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

    private void applyMuscleAnimation(Text muscleIcon) {
        ScaleTransition st = new ScaleTransition(Duration.seconds(1.2), muscleIcon);
        st.setToX(1.1); st.setToY(1.1); st.setCycleCount(ScaleTransition.INDEFINITE); st.setAutoReverse(true);
        RotateTransition rt = new RotateTransition(Duration.seconds(1.5), muscleIcon);
        rt.setByAngle(5); rt.setCycleCount(RotateTransition.INDEFINITE); rt.setAutoReverse(true);
        new ParallelTransition(muscleIcon, st, rt).play();
    }

    private void checkUnsavedData() {
        if (isEditMode && editId > 0) {
            // التحقق من التغييرات في وضع التعديل
            String currentName = nameField.getText().trim();
            String currentDuration = durationCombo.getValue();
            String currentPrice = priceField.getText().trim();
            String currentCurrency = currencyCombo.getValue();
            String currentSessions = sessionsField.getText().trim();
            
            boolean nameChanged = !currentName.equals(originalName);
            boolean durationChanged = !currentDuration.equals(originalDuration);
            boolean priceChanged = !currentPrice.equals(originalPrice);
            boolean currencyChanged = !currentCurrency.equals(originalCurrency);
            boolean sessionsChanged = !currentSessions.equals(originalSessions);
            
            boolean trainersChanged = !selectedTrainerIdsList.equals(originalTrainerIds);
            boolean machinesChanged = !selectedEquipmentIdsList.equals(originalMachineIds);
            
            hasUnsavedData = nameChanged || durationChanged || priceChanged || 
                            currencyChanged || sessionsChanged || trainersChanged || machinesChanged;
        } else {
            // التحقق من وجود بيانات في وضع الإضافة
            hasUnsavedData = !nameField.getText().trim().isEmpty() ||
                             durationCombo.getValue() != null ||
                             !priceField.getText().trim().isEmpty() ||
                             currencyCombo.getValue() != null ||
                             !sessionsField.getText().trim().isEmpty() ||
                             !selectedTrainersList.isEmpty() ||
                             !selectedEquipmentList.isEmpty();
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
        if (nameField.getText().trim().isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Subscription name is required");
            nameField.requestFocus(); return false;
        }
        if (durationCombo.getValue() == null) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select subscription duration");
            durationCombo.requestFocus(); return false;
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
        if (sessionsField.getText().trim().isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Number of sessions is required");
            sessionsField.requestFocus(); return false;
        }
        if (!sessionsField.getText().trim().matches("^[0-9]+$")) {
            ErrorDialog.show(primaryStage, "Validation Error", "Number of sessions must be a valid number");
            sessionsField.requestFocus(); return false;
        }
        if (currentGymId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Invalid gym ID. Please log in again.");
            return false;
        }
        return true;
    }

    private void showErrorAlert(String title, String content) {
        ErrorDialog.show(primaryStage, title, content);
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