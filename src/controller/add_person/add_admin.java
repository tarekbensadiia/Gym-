// ==================== ملف: controller/add_person/add_admin.java (معدل ليتوافق مع BaseAddPerson) ====================
package controller.add_person;

import controller.dialogs.*;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.paint.Color;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class add_admin extends BaseAddPerson {

    // حقول إضافية خاصة بالـ Admin
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField passwordVisibleField;
    private CheckBox showPasswordCheck;
    private Label usernameLabel, passwordLabel;
    
    // متغيرات تخزين البيانات المسترجعة
    private int loadedUserId = -1;
    
    // المتغيرات الأصلية للتحقق من التغييرات
    private String originalFullName = "";
    private String originalPhone = "";
    private String originalEmail = "";
    private String originalUsername = "";
    private String originalPassword = "";

    @Override
    protected String getTitle() {
        return isEditMode ? "GYM POWER PRO - Edit Admin" : "GYM POWER PRO - Add New Admin";
    }

    @Override
    protected String getPersonType() {
        return "Admin";
    }

    @Override
    protected String getIcon() {
        return "👤";
    }

    @Override
    protected void addSpecificFields(GridPane formGrid, int rowCounter) {
        int row = rowCounter;
        
        // تسميات الحقول
        usernameLabel = new Label("Username *");
        usernameLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        usernameLabel.setTextFill(GRAY_DARK);
        
        passwordLabel = new Label("Password *");
        passwordLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        passwordLabel.setTextFill(GRAY_DARK);

        // حقل اسم المستخدم (بدون @)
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
        
        // حقل كلمة المرور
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

        // حقل كلمة المرور المرئي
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

        // CheckBox لإظهار كلمة المرور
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

        // إضافة الحقول إلى GridPane
        formGrid.add(usernameLabel, 0, row);
        formGrid.add(usernameField, 0, row + 1);
        formGrid.add(passwordLabel, 1, row);
        formGrid.add(passwordField, 1, row + 1);
        formGrid.add(passwordVisibleField, 1, row + 1);
        
        // CheckBox يمتد على عمودين
        HBox checkBoxBox = new HBox(showPasswordCheck);
        checkBoxBox.setAlignment(Pos.CENTER_LEFT);
        formGrid.add(checkBoxBox, 0, row + 2, 2, 1);
    }

    @Override
    protected void addConfirmationDetails(StringBuilder message) {
        String fullName = fullNameField.getText().trim();
        String username = usernameField.getText().trim();
        String password = getPassword().trim().replaceAll(".", "*");
        message.append("• Full Name: ").append(fullName).append("\n");
        message.append("• Username: ").append(username).append("\n");
        message.append("• Password: ").append(password).append("\n");
        message.append("• Role: admin\n");
    }

    @Override
    protected boolean validateSpecificFields() {
        // التحقق من اسم المستخدم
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
        
        // التحقق من كلمة المرور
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
    protected void loadDataForEdit() {
        try {
            if (editId <= 0) {
                ErrorDialog.show(primaryStage, "Error", "Invalid ID for editing");
                return;
            }

            System.out.println("Loading data for edit: ID=" + editId + ", Type=" + editType);

            if ("user".equals(editType)) {
                // استخدام RPC لجلب بيانات المستخدم
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_user_id", editId);
                
                JSONObject result = callRPC("get_admin_by_id", rpcParams);
                
                if (result != null && result.has("user_id")) {
                    loadedUserId = result.getInt("user_id");
                    
                    if (result.has("person_id") && !result.isNull("person_id")) {
                        loadedPersonId = result.getInt("person_id");
                    }
                    
                    // ========== استخدام full_name بدلاً من first_name و last_name ==========
                    String fullName = result.optString("full_name", "");
                    String birthDateStr = result.optString("birth_date", null);
                    String phone = result.optString("phone", "");
                    String email = result.optString("email", "");
                    String username = result.optString("username", "");
                    String password = result.optString("password", "");
                    
                    // حفظ القيم الأصلية للتحقق من التغييرات
                    originalFullName = fullName;
                    originalPhone = phone;
                    originalEmail = email;
                    originalUsername = username;
                    originalPassword = password;
                    
                    final String finalFullName = fullName;
                    final String finalBirthDateStr = birthDateStr;
                    final String finalPhone = phone;
                    final String finalEmail = email;
                    final String finalUsername = username;
                    final String finalPassword = password;
                    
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
                        // التأكد من أن حقل الهاتف قابل للكتابة
                        phoneField.setEditable(true);
                        phoneField.setDisable(false);
                        
                        emailField.setText(finalEmail);
                        
                        usernameField.setText(finalUsername);
                        
                        passwordField.setText(finalPassword);
                        
                        System.out.println("Data loaded successfully: PersonID=" + loadedPersonId + ", UserID=" + loadedUserId);
                    });
                } else {
                    String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Could not find user with ID: " + editId;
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
        String email = emailField.getText().trim();
        String username = usernameField.getText().trim();
        String password = getPassword().trim();

        if (currentUserId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Could not identify current user.");
            return;
        }

        final String finalFullName = fullName;
        final LocalDate finalBirthDate = birthDate;
        final String finalPhone = phone;
        final String finalEmail = email;
        final String finalUsername = username;
        final String finalPassword = password;

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Saving...");
        loadingAlert.setHeaderText(null);
        loadingAlert.setGraphic(loadingIndicator);
        loadingAlert.setContentText(isEditMode ? "Updating admin..." : "Adding new admin...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                if (isEditMode) {
                    updateAdmin(finalFullName, finalBirthDate, finalPhone, finalEmail, finalUsername, finalPassword, loadingAlert);
                } else {
                    addNewAdmin(finalFullName, finalBirthDate, finalPhone, finalEmail, finalUsername, finalPassword, loadingAlert);
                }
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    loadingAlert.close();
                    
                    // التحقق من نوع الخطأ - إذا كان اسم المستخدم مكرراً
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("Username already exists")) {
                        // عرض رسالة خطأ مخصصة لاسم المستخدم المكرر
                        ErrorDialog.show(primaryStage, "Username Error", 
                            "This username is already taken by another user.\nPlease choose a different username.");
                        
                        // إعادة التركيز إلى حقل اسم المستخدم
                        usernameField.requestFocus();
                    } else {
                        // عرض الخطأ العام
                        ErrorDialog.show(primaryStage, "Database Error", "Failed to save admin: " + errorMessage);
                    }
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void addNewAdmin(String fullName, LocalDate birthDate, 
                            String phone, String email, String username, String password, Alert loadingAlert) throws Exception {
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", JSONObject.NULL);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_gym_id", currentGymId);
        rpcParams.put("p_username", username);
        rpcParams.put("p_password", password);
        rpcParams.put("p_created_by", currentUserId);
        
        JSONObject result = callRPC("add_new_admin", rpcParams);
        
        if (result != null && result.has("user_id")) {
            int userId = result.getInt("user_id");
            
            // ✅ تسجيل العملية بعد النجاح باستخدام دالة الأب
            logActivity("ADD_ADMIN", "users", userId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Admin added successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception(errorMsg);
        }
    }

    private void updateAdmin(String fullName, LocalDate birthDate,
                            String phone, String email, String username, String password, Alert loadingAlert) throws Exception {
        
        if (loadedPersonId <= 0 || loadedUserId <= 0) {
            throw new Exception("No person ID found for update. Please try reloading the data.");
        }
        
        System.out.println("Updating admin with PersonID: " + loadedPersonId + ", UserID: " + loadedUserId);
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_user_id", loadedUserId);
        rpcParams.put("p_person_id", loadedPersonId);
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", JSONObject.NULL);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_username", username);
        rpcParams.put("p_password", password);
        rpcParams.put("p_updated_by", currentUserId);
        
        JSONObject result = callRPC("update_admin", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            
            // ✅ تسجيل العملية بعد النجاح باستخدام دالة الأب
            logActivity("EDIT_ADMIN", "users", loadedUserId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Admin updated successfully!");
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

    @Override
    protected void checkUnsavedData() {
        if (isEditMode && loadedPersonId > 0) {
            hasUnsavedData = !fullNameField.getText().trim().equals(originalFullName) ||
                             !phoneField.getText().trim().equals(originalPhone) ||
                             !emailField.getText().trim().equals(originalEmail) ||
                             !usernameField.getText().trim().equals(originalUsername) ||
                             !getPassword().equals(originalPassword);
        } else {
            hasUnsavedData = !fullNameField.getText().trim().isEmpty() ||
                             yearCombo.getValue() != null ||
                             monthCombo.getValue() != null ||
                             dayCombo.getValue() != null ||
                             !phoneField.getText().trim().isEmpty() ||
                             !emailField.getText().trim().isEmpty() ||
                             !usernameField.getText().trim().isEmpty() ||
                             !getPassword().isEmpty();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}