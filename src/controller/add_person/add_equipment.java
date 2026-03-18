// ==================== ملف: controller/add_person/add_equipment.java (معدل بالكامل مع إزالة gym_id وتصحيح الحالات) ====================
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class add_equipment extends Application {

    private static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    private static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    private static final Color GRAY_LIGHT = Color.rgb(248, 249, 250);
    private static final Color SUCCESS_GREEN = Color.rgb(40, 167, 69);
    
    // ثوابت Supabase
    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    
    // متغيرات التعديل
    private int editId = -1;
    private String editType = "";
    private boolean isEditMode = false;
    
    // المتغيرات الأصلية للتحقق من التغييرات
    private String originalName = "";
    private String originalStatus = "";
    
    private Stage primaryStage;
    private TextField nameField;
    private ComboBox<String> statusCombo;
    private boolean hasUnsavedData = false;
    
    // بيانات المستخدم
    private int currentUserId;
    private int currentGymId;
    private String currentUsername;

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

    private void loadDataForEdit() {
        try {
            if (editId <= 0) {
                ErrorDialog.show(primaryStage, "Error", "Invalid ID for editing");
                return;
            }

            System.out.println("Loading data for edit: ID=" + editId + ", Type=" + editType);

            if ("machine".equals(editType)) {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_equipment_id", editId);
                
                JSONObject result = callRPC("get_equipment_by_id", rpcParams);
                
                if (result != null && result.has("equipment_id")) {
                    final String name = result.optString("name", "");
                    final String status = result.optString("status", "available");
                    
                    // حفظ القيم الأصلية
                    originalName = name;
                    originalStatus = status;
                    
                    javafx.application.Platform.runLater(() -> {
                        nameField.setText(name);
                        
                        // عرض الحالة
                        statusCombo.setValue(status);
                        
                        System.out.println("Data loaded successfully: EquipmentID=" + editId);
                    });
                } else {
                    String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Could not find equipment with ID: " + editId;
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            ErrorDialog.show(primaryStage, "Error", "Failed to load data: " + e.getMessage());
        }
    }

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle(isEditMode ? "GYM POWER PRO - Edit Equipment" : "GYM POWER PRO - Add Equipment");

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
            createCircle(400, 200, 180, Color.rgb(54, 162, 235, 0.03))
        );
        root.getChildren().add(backgroundPane);

        // المحتوى الرئيسي
        VBox contentBox = new VBox(20);
        contentBox.setAlignment(Pos.TOP_CENTER);
        contentBox.setPadding(new Insets(20));
        contentBox.prefWidthProperty().bind(root.widthProperty());

        // الهيدر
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
        
        Text equipmentIcon = new Text("🏋️");
        equipmentIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 30));
        equipmentIcon.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
            new Stop[] { new Stop(0, Color.rgb(255,100,0)), new Stop(1, Color.rgb(255,200,0)) }));
        applyIconAnimation(equipmentIcon);

        logoContainer.getChildren().addAll(gymText, powerText, equipmentIcon);

        Text pageTitle = new Text(isEditMode ? "Edit Equipment" : "Add New Equipment");
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        pageTitle.setFill(ORANGE_PRIMARY);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        headerBox.getChildren().addAll(logoContainer, spacer, pageTitle);

        // بطاقة المحتوى
        VBox card = new VBox(20);
        card.setAlignment(Pos.TOP_CENTER);
        card.setMaxWidth(500);
        card.setPadding(new Insets(30, 40, 40, 40));
        card.prefWidthProperty().bind(contentBox.widthProperty().subtract(100));
        
        DropShadow cardShadow = new DropShadow();
        cardShadow.setColor(Color.rgb(0, 0, 0, 0.08));
        cardShadow.setRadius(20);
        cardShadow.setOffsetY(8);
        card.setEffect(cardShadow);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 25; -fx-border-color: rgba(255,107,53,0.2); -fx-border-radius: 25; -fx-border-width: 1;");

        // حقول الإدخال
        GridPane formGrid = new GridPane();
        formGrid.setHgap(20);
        formGrid.setVgap(15);
        formGrid.setAlignment(Pos.CENTER);
        formGrid.setPadding(new Insets(20, 0, 20, 0));
        formGrid.prefWidthProperty().bind(card.widthProperty());

        // اسم المعدة
        Label nameLabel = new Label("Equipment Name *");
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        nameLabel.setTextFill(GRAY_DARK);

        nameField = new TextField();
        nameField.setPromptText("Enter equipment name");
        nameField.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 10; -fx-border-color: #dee2e6; -fx-border-radius: 10; -fx-border-width: 1; -fx-padding: 10; -fx-font-size: 13;");
        nameField.prefWidthProperty().bind(formGrid.widthProperty());
        nameField.textProperty().addListener((obs, old, nw) -> checkUnsavedData());

        // الحالة - فقط available و maintenance
        Label statusLabel = new Label("Status *");
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        statusLabel.setTextFill(GRAY_DARK);

        statusCombo = new ComboBox<>();
        statusCombo.setPromptText("Select status");
        statusCombo.setStyle("-fx-background-color: #f1f3f5; -fx-background-radius: 10; -fx-border-color: #dee2e6; -fx-border-radius: 10;");
        statusCombo.prefWidthProperty().bind(formGrid.widthProperty());
        
        // ✅ الحالتين الصحيحتين فقط: available و maintenance
        statusCombo.setItems(FXCollections.observableArrayList("available", "maintenance"));
        
        statusCombo.valueProperty().addListener((obs, old, nw) -> checkUnsavedData());

        formGrid.add(nameLabel, 0, 0);
        formGrid.add(nameField, 0, 1);
        formGrid.add(statusLabel, 0, 2);
        formGrid.add(statusCombo, 0, 3);

        // الأزرار
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));

        Button saveButton = createStyledButton(isEditMode ? "Update Equipment" : "Save Equipment", true);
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
        helpIcon.setFont(Font.font("Segoe UI Emoji", 12));
        Text helpText = new Text("Fields marked with * are required");
        helpText.setFont(Font.font("Segoe UI", FontWeight.LIGHT, 11));
        helpText.setFill(Color.rgb(140, 140, 140));
        helpBox.getChildren().addAll(helpIcon, helpText);

        // Footer
        HBox footerBox = new HBox();
        footerBox.setAlignment(Pos.CENTER);
        footerBox.setPadding(new Insets(10, 0, 0, 0));
        Text footerText = new Text("GYM POWER PRO © 2024 - Equipment Management");
        footerText.setFont(Font.font("Segoe UI", 11));
        footerText.setFill(Color.rgb(173, 181, 189));
        footerBox.getChildren().add(footerText);

        card.getChildren().addAll(formGrid, buttonBox, helpBox);
        contentBox.getChildren().addAll(headerBox, card, footerBox);
        VBox.setVgrow(card, Priority.ALWAYS);
        root.setCenter(contentBox);

        // إضافة اختصارات لوحة المفاتيح
        Scene scene = new Scene(root, 650, 550);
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
                        "Ctrl+Enter : Save the equipment\n" +
                        "Escape : Cancel/Exit\n" +
                        "F1 : Show this help");
                    break;
            }
        });

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(150);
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

    private void showConfirmationDialog() {
        String name = nameField.getText().trim();
        String status = statusCombo.getValue();
        String statusDisplay = status != null ? status : "Not selected";
        
        StringBuilder message = new StringBuilder();
        message.append("📋 Equipment Details:\n\n");
        message.append("• Name: ").append(name).append("\n");
        message.append("• Status: ").append(statusDisplay).append("\n\n");
        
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
        btn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        btn.setPrefWidth(180);
        btn.setPrefHeight(45);
        
        if (isPrimary) {
            btn.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 10; -fx-cursor: hand;");
            btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #FFA500; -fx-text-fill: white; -fx-background-radius: 10; -fx-cursor: hand;"));
            btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 10; -fx-cursor: hand;"));
        } else {
            btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 10; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-width: 2;");
            btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #FFF4E6; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 10; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-width: 2;"));
            btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 10; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-width: 2;"));
        }
        return btn;
    }

    private void applyIconAnimation(Text icon) {
        ScaleTransition st = new ScaleTransition(Duration.seconds(1.2), icon);
        st.setToX(1.1); st.setToY(1.1); st.setCycleCount(ScaleTransition.INDEFINITE); st.setAutoReverse(true);
        RotateTransition rt = new RotateTransition(Duration.seconds(1.5), icon);
        rt.setByAngle(5); rt.setCycleCount(RotateTransition.INDEFINITE); rt.setAutoReverse(true);
        new ParallelTransition(icon, st, rt).play();
    }

    private void checkUnsavedData() {
        if (isEditMode && editId > 0) {
            String currentName = nameField.getText().trim();
            String currentStatus = statusCombo.getValue();
            
            boolean nameChanged = !currentName.equals(originalName);
            boolean statusChanged = currentStatus != null && !currentStatus.equals(originalStatus);
            
            hasUnsavedData = nameChanged || statusChanged;
        } else {
            hasUnsavedData = !nameField.getText().trim().isEmpty() || statusCombo.getValue() != null;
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

    private void saveToDatabase() {
        String name = nameField.getText().trim();
        String status = statusCombo.getValue();

        final String finalName = name;
        final String finalStatus = status;

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Saving...");
        loadingAlert.setHeaderText(null);
        loadingAlert.setGraphic(loadingIndicator);
        loadingAlert.setContentText(isEditMode ? "Updating equipment..." : "Adding new equipment...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                if (isEditMode) {
                    updateEquipment(finalName, finalStatus, loadingAlert);
                } else {
                    addNewEquipment(finalName, finalStatus, loadingAlert);
                }
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    loadingAlert.close();
                    
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("duplicate")) {
                        ErrorDialog.show(primaryStage, "Duplicate Error", 
                            "This equipment name already exists.\nPlease choose a different name.");
                    } else {
                        ErrorDialog.show(primaryStage, "Database Error", "Failed to save: " + errorMessage);
                    }
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void addNewEquipment(String name, String status, Alert loadingAlert) throws Exception {
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_gym_id", currentGymId);
        rpcParams.put("p_name", name);
        rpcParams.put("p_status", status);
        rpcParams.put("p_created_by", currentUserId);
        
        JSONObject result = callRPC("add_new_equipment", rpcParams);
        
        if (result != null && result.has("equipment_id")) {
            int newId = result.getInt("equipment_id");
            
            // ✅ تسجيل النشاط بعد النجاح - بدون gym_id
            logActivity("ADD_EQUIPMENT", "machines", newId, name);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Equipment added successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to add equipment: " + errorMsg);
        }
    }

    private void updateEquipment(String name, String status, Alert loadingAlert) throws Exception {
        
        if (editId <= 0) {
            throw new Exception("No equipment ID found for update. Please try reloading the data.");
        }
        
        System.out.println("Updating equipment with ID: " + editId);
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_equipment_id", editId);
        rpcParams.put("p_name", name);
        rpcParams.put("p_status", status);
        rpcParams.put("p_updated_by", currentUserId);
        
        JSONObject result = callRPC("update_equipment", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            
            // ✅ تسجيل النشاط بعد النجاح - بدون gym_id
            logActivity("EDIT_EQUIPMENT", "machines", editId, name);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Equipment updated successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to update equipment: " + errorMsg);
        }
    }

    /**
     * تسجيل النشاط في activity_logs - بدون gym_id
     */
    private void logActivity(String actionType, String targetTable, int targetId, String targetName) {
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
            // ❌ تم إزالة gym_id لأنه غير موجود في جدول activity_logs
            activityLog.put("action_type", actionType);
            activityLog.put("target_table", targetTable);
            activityLog.put("target_id", targetId);
            activityLog.put("target_name", targetName);
            activityLog.put("action_time", formattedTime);
            
            System.out.println("📝 Logging activity: " + actionType + " - " + targetName + " (ID: " + targetId + ")");
            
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

    private boolean validateInputs() {
        if (nameField.getText().trim().isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Equipment name is required");
            nameField.requestFocus(); 
            return false;
        }
        if (statusCombo.getValue() == null) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select equipment status");
            statusCombo.requestFocus(); 
            return false;
        }
        if (currentGymId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Invalid gym ID. Please log in again.");
            return false;
        }
        return true;
    }

    private void showAlert(String title, String content) {
        ErrorDialog.show(primaryStage, title, content);
    }

    private void showSuccessDialog(String msg) {
        InfoDialog.show(primaryStage, "Success", msg);
        primaryStage.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}