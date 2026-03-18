// ==================== ملف: controller/add_person/add_receptionist.java (معدل) ====================
package controller.add_person;

import controller.dialogs.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.paint.Color;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.application.Platform;
import org.json.JSONObject;
import org.json.JSONArray;
import java.time.LocalDate;
import java.util.Arrays;

public class add_receptionist extends BaseAddPerson {

    // حقول إضافية خاصة بـ Receptionist
    private TextField guardianPhoneField;
    private Label guardianPhoneLabel;
    
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField passwordVisibleField;
    private CheckBox showPasswordCheck;
    private Label usernameLabel, passwordLabel;
    
    // Work hours fields
    private ComboBox<String> startHourCombo;
    private ComboBox<String> endHourCombo;
    
    // Work days selection
    private Button selectDaysButton;
    private TextField workDaysField;
    private String selectedDays = "";
    
    // المتغيرات الأصلية للتحقق من التغييرات
    private String originalFullName = "";
    private String originalPhone = "";
    private String originalEmail = "";
    private String originalGuardianPhone = "";
    private String originalUsername = "";
    private String originalPassword = "";
    private String originalWorkDays = "";
    private String originalWorkHours = "";
    private String originalCardCode = "";
    
    // Loaded data variables
    private int loadedUserId = -1;
    private int loadedPersonId = -1;
    private int loadedWorkScheduleId = -1;
    
    // Week days
    private final String[] WEEK_DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
    private boolean[] daySelections = new boolean[7];
    
    // Work hours (from 00:00 to 23:00)
    private final String[] HOURS = {
        "00:00", "01:00", "02:00", "03:00", "04:00", "05:00", "06:00", "07:00", "08:00", "09:00",
        "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00",
        "20:00", "21:00", "22:00", "23:00"
    };

    @Override
    protected String getTitle() {
        return isEditMode ? "GYM POWER PRO - Edit Receptionist" : "GYM POWER PRO - Add New Receptionist";
    }

    @Override
    protected String getPersonType() {
        return "Receptionist";
    }

    @Override
    protected String getIcon() {
        return "👤";
    }

    @Override
    protected void addSpecificFields(GridPane formGrid, int rowCounter) {
        int row = rowCounter;
        
        // Guardian phone field
        guardianPhoneLabel = new Label("Guardian Phone (Optional)");
        guardianPhoneLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        guardianPhoneLabel.setTextFill(GRAY_DARK);
        
        guardianPhoneField = createTextField("Enter guardian phone (optional)");
        guardianPhoneField.setPrefWidth(580);
        guardianPhoneField.setMinWidth(250);
        guardianPhoneField.setMaxWidth(Double.MAX_VALUE);
        guardianPhoneField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.isEmpty() && !newValue.matches("^\\+?[0-9]*$")) {
                guardianPhoneField.setText(oldValue);
            }
            checkUnsavedData();
        });

        formGrid.add(guardianPhoneLabel, 0, row, 2, 1);
        formGrid.add(guardianPhoneField, 0, row + 1, 2, 1);
        row += 2;

        // Username field
        usernameLabel = new Label("Username *");
        usernameLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        usernameLabel.setTextFill(GRAY_DARK);
        
        VBox usernameContainer = new VBox(3);
        
        usernameField = new TextField();
        usernameField.setPromptText("Enter username");
        usernameField.setPrefWidth(280);
        usernameField.setMinWidth(150);
        usernameField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 10;" +
            "-fx-font-size: 13;"
        );
        
        usernameField.textProperty().addListener((observable, oldValue, newValue) -> {
            checkUnsavedData();
        });
        
        usernameContainer.getChildren().addAll(usernameField);

        // Password field
        passwordLabel = new Label("Password *");
        passwordLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        passwordLabel.setTextFill(GRAY_DARK);
        
        passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");
        passwordField.setPrefWidth(280);
        passwordField.setMinWidth(150);
        passwordField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 10;" +
            "-fx-font-size: 13;"
        );
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> checkUnsavedData());

        // Visible password field
        passwordVisibleField = new TextField();
        passwordVisibleField.setPromptText("Enter password");
        passwordVisibleField.setPrefWidth(280);
        passwordVisibleField.setMinWidth(150);
        passwordVisibleField.setManaged(false);
        passwordVisibleField.setVisible(false);
        passwordVisibleField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 10;" +
            "-fx-font-size: 13;"
        );
        passwordVisibleField.textProperty().addListener((obs, oldVal, newVal) -> checkUnsavedData());

        // Show password checkbox
        showPasswordCheck = new CheckBox("Show Password");
        showPasswordCheck.setFont(Font.font("Segoe UI", 12));
        showPasswordCheck.setTextFill(GRAY_DARK);
        showPasswordCheck.setOnAction(e -> {
            if (showPasswordCheck.isSelected()) {
                passwordVisibleField.setText(passwordField.getText());
                passwordVisibleField.setManaged(true);
                passwordVisibleField.setVisible(true);
                passwordField.setManaged(false);
                passwordField.setVisible(false);
            } else {
                passwordField.setText(passwordVisibleField.getText());
                passwordField.setManaged(true);
                passwordField.setVisible(true);
                passwordVisibleField.setManaged(false);
                passwordVisibleField.setVisible(false);
            }
            checkUnsavedData();
        });

        formGrid.add(usernameLabel, 0, row);
        formGrid.add(usernameContainer, 0, row + 1);
        formGrid.add(passwordLabel, 1, row);
        formGrid.add(passwordField, 1, row + 1);
        formGrid.add(passwordVisibleField, 1, row + 1);
        
        HBox checkBoxBox = new HBox(showPasswordCheck);
        checkBoxBox.setAlignment(Pos.CENTER_LEFT);
        formGrid.add(checkBoxBox, 0, row + 2, 2, 1);
        row += 3;

        // Work days selection
        HBox workDaysBox = new HBox(10);
        workDaysBox.setAlignment(Pos.CENTER_LEFT);
        workDaysBox.setPrefWidth(580);
        workDaysBox.setMinWidth(250);
        HBox.setHgrow(workDaysBox, Priority.ALWAYS);
        
        workDaysField = new TextField();
        workDaysField.setPromptText("Selected days will appear here");
        workDaysField.setEditable(false);
        workDaysField.setPrefWidth(450);
        workDaysField.setMinWidth(200);
        workDaysField.setMaxWidth(Double.MAX_VALUE);
        workDaysField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 10;" +
            "-fx-font-size: 13;"
        );
        
        selectDaysButton = new Button("📅 Select Days");
        selectDaysButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;" +
            "-fx-font-size: 13;"
        );
        selectDaysButton.setOnAction(e -> showDaysSelectionDialog());
        
        HBox.setHgrow(workDaysField, Priority.ALWAYS);
        workDaysBox.getChildren().addAll(workDaysField, selectDaysButton);
        
        Label workDaysLabel = new Label("Work Days");
        workDaysLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        workDaysLabel.setTextFill(GRAY_DARK);
        
        formGrid.add(workDaysLabel, 0, row, 2, 1);
        formGrid.add(workDaysBox, 0, row + 1, 2, 1);
        row += 2;

        // Work hours
        HBox hoursBox = new HBox(10);
        hoursBox.setAlignment(Pos.CENTER_LEFT);
        hoursBox.setPrefWidth(580);
        hoursBox.setMinWidth(250);
        HBox.setHgrow(hoursBox, Priority.ALWAYS);
        
        // Start hour combo
        startHourCombo = new ComboBox<>();
        startHourCombo.setPromptText("Start Hour");
        startHourCombo.setPrefWidth(200);
        startHourCombo.setMinWidth(100);
        startHourCombo.setMaxWidth(Double.MAX_VALUE);
        startHourCombo.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;"
        );
        startHourCombo.setItems(FXCollections.observableArrayList(HOURS));
        startHourCombo.valueProperty().addListener((obs, old, nw) -> {
            checkUnsavedData();
            validateHours();
        });
        
        // End hour combo
        endHourCombo = new ComboBox<>();
        endHourCombo.setPromptText("End Hour");
        endHourCombo.setPrefWidth(200);
        endHourCombo.setMinWidth(100);
        endHourCombo.setMaxWidth(Double.MAX_VALUE);
        endHourCombo.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 10;"
        );
        endHourCombo.setItems(FXCollections.observableArrayList(HOURS));
        endHourCombo.valueProperty().addListener((obs, old, nw) -> {
            checkUnsavedData();
            validateHours();
        });
        
        Label toLabel = new Label("to");
        toLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        toLabel.setTextFill(GRAY_DARK);
        
        HBox.setHgrow(startHourCombo, Priority.ALWAYS);
        HBox.setHgrow(endHourCombo, Priority.ALWAYS);
        
        hoursBox.getChildren().addAll(startHourCombo, toLabel, endHourCombo);
        
        Label workHoursLabel = new Label("Work Hours");
        workHoursLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        workHoursLabel.setTextFill(GRAY_DARK);
        
        formGrid.add(workHoursLabel, 0, row, 2, 1);
        formGrid.add(hoursBox, 0, row + 1, 2, 1);
        row += 2;

        // Card Code field - استخدام دالة الأب مع تمرير النص
        Label cardLabel = new Label("Access Card (Optional)");
        cardLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        cardLabel.setTextFill(GRAY_DARK);
        
        HBox cardBox = createCardField("Access Card (Optional)");
        
        formGrid.add(cardLabel, 0, row, 2, 1);
        formGrid.add(cardBox, 0, row + 1, 2, 1);
    }

    @Override
    protected void addConfirmationDetails(StringBuilder message) {
        String fullName = fullNameField.getText().trim();
        String guardianPhone = guardianPhoneField.getText().trim();
        String username = usernameField.getText().trim();
        String password = getPassword().trim().replaceAll(".", "*");
        String workDays = selectedDays.isEmpty() ? "None" : selectedDays;
        String workHours = "";
        String cardCode = cardCodeField.getText().trim();
        
        if (startHourCombo.getValue() != null && endHourCombo.getValue() != null) {
            workHours = startHourCombo.getValue() + " - " + endHourCombo.getValue();
        } else {
            workHours = "Not set";
        }
        
        message.append("• Full Name: ").append(fullName).append("\n");
        message.append("• Guardian Phone: ").append(guardianPhone.isEmpty() ? "Not provided" : guardianPhone).append("\n");
        message.append("• Username: ").append(username).append("\n");
        message.append("• Password: ").append(password).append("\n");
        message.append("• Work Days: ").append(workDays).append("\n");
        message.append("• Work Hours: ").append(workHours).append("\n");
        message.append("• Access Card: ").append(cardCode.isEmpty() ? "Not provided" : cardCode).append("\n");
        message.append("• Role: receptionist\n");
    }

    // ======================================================
    // تجاوز دالة التحقق من وجود كود البطاقة لاستخدام loadedUserId
    // ======================================================
    @Override
    protected boolean isCardCodeExists(String cardCode) {
        try {
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_card_code", cardCode);
            
            if (isEditMode && loadedUserId > 0) {
                rpcParams.put("p_exclude_user_id", loadedUserId);
                rpcParams.put("p_exclude_employee_id", JSONObject.NULL);
            } else {
                rpcParams.put("p_exclude_user_id", JSONObject.NULL);
                rpcParams.put("p_exclude_employee_id", JSONObject.NULL);
            }
            
            JSONObject result = callRPC("check_card_code_exists", rpcParams);
            return result != null && result.optBoolean("exists", false);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    protected boolean validateSpecificFields() {
        // Validate guardian phone (optional)
        String guardianPhone = guardianPhoneField.getText().trim();
        if (!guardianPhone.isEmpty() && !PHONE_PATTERN.matcher(guardianPhone).matches()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Guardian phone must contain only numbers and can start with +");
            guardianPhoneField.requestFocus();
            return false;
        }
        
        // Validate username
        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Username is required");
            usernameField.requestFocus();
            return false;
        }
        
        if (!username.matches("^[a-zA-Z0-9_]+$")) {
            ErrorDialog.show(primaryStage, "Validation Error", "Username must contain only letters, numbers, and underscores");
            usernameField.requestFocus();
            return false;
        }
        
        // Validate password
        String password = getPassword().trim();
        if (password.isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Password is required");
            if (showPasswordCheck.isSelected()) {
                passwordVisibleField.requestFocus();
            } else {
                passwordField.requestFocus();
            }
            return false;
        }
        
        return true;
    }

    @Override
    protected boolean validateCommonFields() {
        if (!super.validateCommonFields()) {
            return false;
        }
        return true;
    }

    @Override
    protected void loadDataForEdit() {
        try {
            if (editId <= 0) {
                ErrorDialog.show(primaryStage, "Error", "Invalid ID for editing");
                return;
            }

            System.out.println("Loading data for edit: ID=" + editId + ", Type=" + editType);

            if ("receptionist".equals(editType)) {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_user_id", editId);
                
                JSONObject result = callRPC("get_receptionist_with_schedule", rpcParams);
                
                if (result != null && result.has("user_id")) {
                    loadedUserId = result.getInt("user_id");
                    
                    if (result.has("person_id") && !result.isNull("person_id")) {
                        loadedPersonId = result.getInt("person_id");
                    }
                    
                    if (result.has("work_schedule_id") && !result.isNull("work_schedule_id")) {
                        loadedWorkScheduleId = result.getInt("work_schedule_id");
                    }
                    
                    // ========== استخدام full_name بدلاً من first_name و last_name ==========
                    String fullName = result.optString("full_name", "");
                    String birthDateStr = result.optString("birth_date", null);
                    String phone = result.optString("phone", "");
                    String guardianPhone = result.optString("parent_phone", "");
                    String email = result.optString("email", "");
                    String username = result.optString("username", "");
                    String password = result.optString("password", "");
                    String workDays = result.optString("work_days", "");
                    String workHours = result.optString("work_hours", "");
                    String cardCode = result.optString("card_code", "");
                    
                    originalFullName = fullName;
                    originalPhone = phone;
                    originalEmail = email;
                    originalGuardianPhone = guardianPhone;
                    originalUsername = username;
                    originalPassword = password;
                    originalWorkDays = workDays;
                    originalWorkHours = workHours;
                    originalCardCode = cardCode;
                    
                    final String finalFullName = fullName;
                    final String finalBirthDateStr = birthDateStr;
                    final String finalPhone = phone;
                    final String finalGuardianPhone = guardianPhone;
                    final String finalEmail = email;
                    final String finalUsername = username;
                    final String finalPassword = password;
                    final String finalWorkDays = workDays;
                    final String finalWorkHours = workHours;
                    final String finalCardCode = cardCode;
                    
                    javafx.application.Platform.runLater(() -> {
                        fullNameField.setText(finalFullName);
                        
                        if (finalBirthDateStr != null && !finalBirthDateStr.equals("null") && !finalBirthDateStr.isEmpty()) {
                            try {
                                LocalDate birthDate = LocalDate.parse(finalBirthDateStr);
                                yearCombo.setValue(birthDate.getYear());
                                monthCombo.setValue(MONTHS[birthDate.getMonthValue() - 1]);
                                dayCombo.setValue(birthDate.getDayOfMonth());
                            } catch (Exception e) {
                                System.err.println("Error parsing birth date: " + e.getMessage());
                            }
                        }
                        
                        phoneField.setText(finalPhone);
                        phoneField.setEditable(true);
                        phoneField.setDisable(false);
                        
                        guardianPhoneField.setText(finalGuardianPhone);
                        guardianPhoneField.setEditable(true);
                        guardianPhoneField.setDisable(false);
                        
                        emailField.setText(finalEmail);
                        usernameField.setText(finalUsername);
                        passwordField.setText(finalPassword);
                        
                        if (finalWorkDays != null && !finalWorkDays.isEmpty() && !finalWorkDays.equals("null")) {
                            workDaysField.setText(finalWorkDays);
                            selectedDays = finalWorkDays;
                            String[] days = finalWorkDays.split(", ");
                            Arrays.fill(daySelections, false);
                            for (String day : days) {
                                for (int i = 0; i < WEEK_DAYS.length; i++) {
                                    if (WEEK_DAYS[i].equals(day)) {
                                        daySelections[i] = true;
                                        break;
                                    }
                                }
                            }
                        }
                        
                        if (finalWorkHours != null && finalWorkHours.contains("-") && !finalWorkHours.equals("null")) {
                            String[] hours = finalWorkHours.split("-");
                            if (hours.length == 2) {
                                startHourCombo.setValue(hours[0].trim());
                                endHourCombo.setValue(hours[1].trim());
                            }
                        }
                        
                        if (finalCardCode != null && !finalCardCode.isEmpty() && !finalCardCode.equals("null")) {
                            cardCodeField.setText(finalCardCode);
                        }
                        
                        System.out.println("Data loaded successfully: PersonID=" + loadedPersonId + 
                                         ", UserID=" + loadedUserId +
                                         ", WorkScheduleID=" + loadedWorkScheduleId);
                    });
                } else {
                    String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Could not find receptionist with ID: " + editId;
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            ErrorDialog.show(primaryStage, "Error", "Failed to load data: " + e.getMessage());
        }
    }

    @Override
    protected void saveToDatabase() {
        String fullName = fullNameField.getText().trim();
        LocalDate birthDate = getSelectedDate();
        String phone = phoneField.getText().trim();
        String guardianPhone = guardianPhoneField.getText().trim();
        String email = emailField.getText().trim();
        String username = usernameField.getText().trim();
        String password = getPassword().trim();
        String workDays = selectedDays;
        String cardCode = cardCodeField.getText().trim();
        String workHours = "";
        
        if (startHourCombo.getValue() != null && endHourCombo.getValue() != null) {
            workHours = startHourCombo.getValue() + "-" + endHourCombo.getValue();
        }

        if (currentUserId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Could not identify current user.");
            return;
        }

        final String finalFullName = fullName;
        final LocalDate finalBirthDate = birthDate;
        final String finalPhone = phone;
        final String finalGuardianPhone = guardianPhone;
        final String finalEmail = email;
        final String finalUsername = username;
        final String finalPassword = password;
        final String finalWorkDays = workDays;
        final String finalWorkHours = workHours;
        final String finalCardCode = cardCode;

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Saving...");
        loadingAlert.setHeaderText(null);
        loadingAlert.setGraphic(loadingIndicator);
        loadingAlert.setContentText(isEditMode ? "Updating receptionist..." : "Adding new receptionist...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                if (isEditMode) {
                    updateReceptionist(finalFullName, finalBirthDate, finalPhone, finalGuardianPhone, 
                                      finalEmail, finalUsername, finalPassword, finalWorkDays, finalWorkHours, finalCardCode, loadingAlert);
                } else {
                    addNewReceptionist(finalFullName, finalBirthDate, finalPhone, finalGuardianPhone, 
                                      finalEmail, finalUsername, finalPassword, finalWorkDays, finalWorkHours, finalCardCode, loadingAlert);
                }
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    loadingAlert.close();
                    
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("duplicate")) {
                        if (errorMessage.contains("card_code")) {
                            ErrorDialog.show(primaryStage, "Duplicate Card", 
                                "This card code is already in use. Please scan a different card.");
                        } else if (errorMessage.contains("username")) {
                            ErrorDialog.show(primaryStage, "Username Error", 
                                "This username is already taken by another user.\nPlease choose a different username.");
                            usernameField.requestFocus();
                        } else {
                            ErrorDialog.show(primaryStage, "Duplicate Error", 
                                "This information already exists in the system.\nPlease check phone number or email.");
                        }
                    } else {
                        ErrorDialog.show(primaryStage, "Database Error", "Failed to save receptionist: " + errorMessage);
                    }
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void addNewReceptionist(String fullName, LocalDate birthDate,
                                   String phone, String guardianPhone, String email,
                                   String username, String password, String workDays, String workHours, 
                                   String cardCode,
                                   Alert loadingAlert) throws Exception {
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", guardianPhone.isEmpty() ? JSONObject.NULL : guardianPhone);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_gym_id", currentGymId);
        rpcParams.put("p_username", username);
        rpcParams.put("p_password", password);
        rpcParams.put("p_role", "receptionist");
        
        JSONArray workDaysArray = new JSONArray();
        if (!workDays.isEmpty()) {
            String[] days = workDays.split(", ");
            for (String day : days) {
                workDaysArray.put(day);
            }
        }
        
        rpcParams.put("p_work_days", workDaysArray);
        rpcParams.put("p_work_time", workHours.isEmpty() ? JSONObject.NULL : workHours);
        rpcParams.put("p_card_code", cardCode.isEmpty() ? JSONObject.NULL : cardCode);
        rpcParams.put("p_created_by", currentUserId);
        
        JSONObject result = callRPC("add_receptionist_with_schedule", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            int userId = result.getInt("user_id");
            logActivity("Add Receptionist", "users", userId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Receptionist added successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception(errorMsg);
        }
    }

    private void updateReceptionist(String fullName, LocalDate birthDate,
                                   String phone, String guardianPhone, String email,
                                   String username, String password, String workDays, String workHours,
                                   String cardCode,
                                   Alert loadingAlert) throws Exception {
        
        if (loadedPersonId <= 0 || loadedUserId <= 0) {
            throw new Exception("No person ID found for update. Please try reloading the data.");
        }
        
        System.out.println("Updating receptionist with PersonID: " + loadedPersonId + 
                         ", UserID: " + loadedUserId +
                         ", WorkScheduleID: " + loadedWorkScheduleId);
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_user_id", loadedUserId);
        rpcParams.put("p_person_id", loadedPersonId);
        rpcParams.put("p_work_schedule_id", loadedWorkScheduleId > 0 ? loadedWorkScheduleId : JSONObject.NULL);
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", guardianPhone.isEmpty() ? JSONObject.NULL : guardianPhone);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_username", username);
        rpcParams.put("p_password", password);
        rpcParams.put("p_role", "receptionist");
        
        JSONArray workDaysArray = new JSONArray();
        if (!workDays.isEmpty()) {
            String[] days = workDays.split(", ");
            for (String day : days) {
                workDaysArray.put(day);
            }
        }
        
        rpcParams.put("p_work_days", workDaysArray);
        rpcParams.put("p_work_time", workHours.isEmpty() ? JSONObject.NULL : workHours);
        rpcParams.put("p_card_code", cardCode.isEmpty() ? JSONObject.NULL : cardCode);
        rpcParams.put("p_updated_by", currentUserId);
        
        JSONObject result = callRPC("update_receptionist_with_schedule", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            logActivity("Edit Receptionist", "users", loadedUserId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Receptionist updated successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception(errorMsg);
        }
    }

    private String getPassword() {
        return showPasswordCheck.isSelected() ? passwordVisibleField.getText() : passwordField.getText();
    }

    private void validateHours() {
        String start = startHourCombo.getValue();
        String end = endHourCombo.getValue();
        
        if (start != null && end != null) {
            int startIndex = Arrays.asList(HOURS).indexOf(start);
            int endIndex = Arrays.asList(HOURS).indexOf(end);
            
            if (endIndex <= startIndex) {
                ErrorDialog.show(primaryStage, "Invalid Hours", "End hour must be after start hour");
                javafx.application.Platform.runLater(() -> endHourCombo.setValue(null));
            }
        }
    }
    
    private void showDaysSelectionDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Select Work Days");
        dialog.setHeaderText("Choose the receptionist's working days");
        
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-padding: 20;");
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        VBox content = new VBox(15);
        content.setAlignment(Pos.CENTER_LEFT);
        
        Button selectAllBtn = new Button("Select All Days");
        selectAllBtn.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15;"
        );
        
        VBox daysBox = new VBox(10);
        daysBox.setPadding(new Insets(10, 0, 10, 0));
        
        CheckBox[] dayCheckBoxes = new CheckBox[7];
        for (int i = 0; i < WEEK_DAYS.length; i++) {
            dayCheckBoxes[i] = new CheckBox(WEEK_DAYS[i]);
            dayCheckBoxes[i].setFont(Font.font("Segoe UI", 13));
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
        content.getChildren().addAll(selectAllBtn, new Separator(), daysBox);
        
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
                StringBuilder selected = new StringBuilder();
                for (int i = 0; i < dayCheckBoxes.length; i++) {
                    daySelections[i] = dayCheckBoxes[i].isSelected();
                    if (daySelections[i]) {
                        if (selected.length() > 0) selected.append(", ");
                        selected.append(WEEK_DAYS[i]);
                    }
                }
                selectedDays = selected.toString();
                workDaysField.setText(selectedDays);
                checkUnsavedData();
            }
        });
    }

    @Override
    protected void checkUnsavedData() {
        String currentFullName = fullNameField.getText().trim();
        String currentPhone = phoneField.getText().trim();
        String currentGuardianPhone = guardianPhoneField.getText().trim();
        String currentEmail = emailField.getText().trim();
        String currentUsername = usernameField.getText().trim();
        String currentPassword = getPassword();
        String currentWorkHours = (startHourCombo.getValue() != null && endHourCombo.getValue() != null) ? 
                                 startHourCombo.getValue() + "-" + endHourCombo.getValue() : "";
        String currentCardCode = cardCodeField.getText().trim();
        
        if (isEditMode && loadedPersonId > 0) {
            hasUnsavedData = !currentFullName.equals(originalFullName) ||
                             !currentPhone.equals(originalPhone) ||
                             !currentGuardianPhone.equals(originalGuardianPhone) ||
                             !currentEmail.equals(originalEmail) ||
                             !currentUsername.equals(originalUsername) ||
                             !currentPassword.equals(originalPassword) ||
                             !selectedDays.equals(originalWorkDays) ||
                             !currentWorkHours.equals(originalWorkHours) ||
                             !currentCardCode.equals(originalCardCode);
        } else {
            hasUnsavedData = !currentFullName.isEmpty() ||
                             yearCombo.getValue() != null ||
                             monthCombo.getValue() != null ||
                             dayCombo.getValue() != null ||
                             !currentPhone.isEmpty() ||
                             !currentGuardianPhone.isEmpty() ||
                             !currentEmail.isEmpty() ||
                             !currentUsername.isEmpty() ||
                             !currentPassword.isEmpty() ||
                             !selectedDays.isEmpty() ||
                             startHourCombo.getValue() != null ||
                             endHourCombo.getValue() != null ||
                             !currentCardCode.isEmpty();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}