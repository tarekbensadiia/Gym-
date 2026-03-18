// ==================== ملف: controller/add_person/add_trainer.java (معدل بالكامل) ====================
package controller.add_person;

import controller.dialogs.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.application.Platform;
import org.json.JSONObject;

import java.time.LocalDate;

public class add_trainer extends BaseAddPerson {

    // حقول إضافية خاصة بـ Trainer
    private TextField guardianPhoneField;
    private Label guardianPhoneLabel;
    
    private TextField specialtyField;
    private Label specialtyLabel;
    
    // المتغيرات الأصلية للتحقق من التغييرات
    private String originalFullName = "";
    private String originalPhone = "";
    private String originalGuardianPhone = "";
    private String originalEmail = "";
    private String originalSpecialty = "";
    private String originalCardCode = "";
    
    // Loaded data variables
    private int loadedEmployeeId = -1;
    private int loadedWorkScheduleId = -1;

    @Override
    protected String getTitle() {
        return isEditMode ? "GYM POWER PRO - Edit Trainer" : "GYM POWER PRO - Add New Trainer";
    }

    @Override
    protected String getPersonType() {
        return "Trainer";
    }

    @Override
    protected String getIcon() {
        return "💪";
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

        // Specialty field
        specialtyLabel = new Label("Specialty *");
        specialtyLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        specialtyLabel.setTextFill(GRAY_DARK);
        
        specialtyField = createTextField("Enter specialty (e.g., Cardio, Weights, Yoga)");
        specialtyField.setPrefWidth(580);
        specialtyField.setMinWidth(250);
        specialtyField.setMaxWidth(Double.MAX_VALUE);
        specialtyField.textProperty().addListener((obs, oldVal, newVal) -> checkUnsavedData());

        formGrid.add(specialtyLabel, 0, row, 2, 1);
        formGrid.add(specialtyField, 0, row + 1, 2, 1);
        row += 2;

        // Card Code field - يرث من الأب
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
        String specialty = specialtyField.getText().trim();
        
        message.append("• Full Name: ").append(fullName.isEmpty() ? "Not provided" : fullName).append("\n");
        message.append("• Guardian Phone: ").append(guardianPhone.isEmpty() ? "Not provided" : guardianPhone).append("\n");
        message.append("• Specialty: ").append(specialty).append("\n");
        
        // الأب سيضيف كود البطاقة تلقائياً
    }

    @Override
    protected boolean validateSpecificFields() {
        // Validate full name
        String fullName = fullNameField.getText().trim();
        if (fullName.isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Full name is required");
            fullNameField.requestFocus();
            return false;
        }
        
        // Validate guardian phone (optional)
        String guardianPhone = guardianPhoneField.getText().trim();
        if (!guardianPhone.isEmpty() && !PHONE_PATTERN.matcher(guardianPhone).matches()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Guardian phone must contain only numbers and can start with +");
            guardianPhoneField.requestFocus();
            return false;
        }
        
        // Validate specialty
        String specialty = specialtyField.getText().trim();
        if (specialty.isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Specialty is required");
            specialtyField.requestFocus();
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

            if ("employee".equals(editType)) {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_employee_id", editId);
                
                JSONObject result = callRPC("get_employee_with_schedule", rpcParams);
                
                if (result != null && result.has("employee_id")) {
                    loadedEmployeeId = result.getInt("employee_id");
                    
                    if (result.has("person_id") && !result.isNull("person_id")) {
                        loadedPersonId = result.getInt("person_id");
                    }
                    
                    if (result.has("work_schedule_id") && !result.isNull("work_schedule_id")) {
                        loadedWorkScheduleId = result.getInt("work_schedule_id");
                    }
                    
                    // ========== التعديل الأساسي: استخدام full_name مباشرة ==========
                    String fullName = result.optString("full_name", "");
                    String birthDateStr = result.optString("birth_date", null);
                    String phone = result.optString("phone", "");
                    String guardianPhone = result.optString("parent_phone", "");
                    String email = result.optString("email", "");
                    String specialty = result.optString("specialty", "");
                    String cardCode = result.optString("card_code", "");
                    
                    // حفظ القيم الأصلية للتحقق من التغييرات
                    originalFullName = fullName;
                    originalPhone = phone;
                    originalGuardianPhone = guardianPhone;
                    originalEmail = email;
                    originalSpecialty = specialty;
                    originalCardCode = cardCode;
                    
                    final String finalFullName = fullName;
                    final String finalBirthDateStr = birthDateStr;
                    final String finalPhone = phone;
                    final String finalGuardianPhone = guardianPhone;
                    final String finalEmail = email;
                    final String finalSpecialty = specialty;
                    final String finalCardCode = cardCode;
                    
                    javafx.application.Platform.runLater(() -> {
                        // تعبئة حقل الاسم الكامل مباشرة
                        fullNameField.setText(finalFullName);
                        
                        // تعبئة تاريخ الميلاد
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
                        
                        // تعبئة باقي الحقول
                        phoneField.setText(finalPhone);
                        phoneField.setEditable(true);
                        phoneField.setDisable(false);
                        
                        guardianPhoneField.setText(finalGuardianPhone);
                        guardianPhoneField.setEditable(true);
                        guardianPhoneField.setDisable(false);
                        
                        emailField.setText(finalEmail);
                        emailField.setEditable(true);
                        emailField.setDisable(false);
                        
                        specialtyField.setText(finalSpecialty);
                        
                        // تعبئة كود البطاقة
                        if (finalCardCode != null && !finalCardCode.isEmpty() && !finalCardCode.equals("null")) {
                            cardCodeField.setText(finalCardCode);
                        }
                        
                        System.out.println("Data loaded successfully: PersonID=" + loadedPersonId + 
                                         ", EmployeeID=" + loadedEmployeeId + 
                                         ", WorkScheduleID=" + loadedWorkScheduleId);
                    });
                } else {
                    String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Could not find trainer with ID: " + editId;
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
        String specialty = specialtyField.getText().trim();
        String cardCode = cardCodeField.getText().trim();

        if (currentUserId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Could not identify current user.");
            return;
        }

        final String finalFullName = fullName;
        final LocalDate finalBirthDate = birthDate;
        final String finalPhone = phone;
        final String finalGuardianPhone = guardianPhone;
        final String finalEmail = email;
        final String finalSpecialty = specialty;
        final String finalCardCode = cardCode;

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Saving...");
        loadingAlert.setHeaderText(null);
        loadingAlert.setGraphic(loadingIndicator);
        loadingAlert.setContentText(isEditMode ? "Updating trainer..." : "Adding new trainer...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                if (isEditMode) {
                    updateTrainer(finalFullName, finalBirthDate, finalPhone, finalGuardianPhone, 
                                 finalEmail, finalSpecialty, finalCardCode, loadingAlert);
                } else {
                    addNewTrainer(finalFullName, finalBirthDate, finalPhone, finalGuardianPhone, 
                                 finalEmail, finalSpecialty, finalCardCode, loadingAlert);
                }
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    loadingAlert.close();
                    
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("duplicate")) {
                        if (errorMessage.contains("card_code")) {
                            ErrorDialog.show(primaryStage, "Duplicate Card", 
                                "This card code is already in use. Please scan a different card.");
                        } else {
                            ErrorDialog.show(primaryStage, "Duplicate Error", 
                                "This information already exists in the system.\nPlease check phone number or email.");
                        }
                    } else {
                        ErrorDialog.show(primaryStage, "Database Error", "Failed to save trainer: " + errorMessage);
                    }
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void addNewTrainer(String fullName, LocalDate birthDate,
                              String phone, String guardianPhone, String email, String specialty,
                              String cardCode, Alert loadingAlert) throws Exception {
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", guardianPhone.isEmpty() ? JSONObject.NULL : guardianPhone);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_gym_id", currentGymId);
        rpcParams.put("p_job_type", "trainer");
        rpcParams.put("p_specialty", specialty);
        rpcParams.put("p_card_code", cardCode.isEmpty() ? JSONObject.NULL : cardCode);
        rpcParams.put("p_created_by", currentUserId);
        
        JSONObject result = callRPC("add_trainer", rpcParams);
        
        if (result != null && result.has("employee_id")) {
            int employeeId = result.getInt("employee_id");
            
            logActivity("Add Trainer", "employees", employeeId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Trainer added successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to create trainer: " + errorMsg);
        }
    }

    private void updateTrainer(String fullName, LocalDate birthDate,
                              String phone, String guardianPhone, String email, String specialty,
                              String cardCode, Alert loadingAlert) throws Exception {
        
        if (loadedPersonId <= 0 || loadedEmployeeId <= 0) {
            throw new Exception("No person ID found for update. Please try reloading the data.");
        }
        
        System.out.println("Updating trainer with PersonID: " + loadedPersonId + 
                         ", EmployeeID: " + loadedEmployeeId +
                         ", WorkScheduleID: " + loadedWorkScheduleId);
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_employee_id", loadedEmployeeId);
        rpcParams.put("p_person_id", loadedPersonId);
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", guardianPhone.isEmpty() ? JSONObject.NULL : guardianPhone);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_job_type", "trainer");
        rpcParams.put("p_specialty", specialty);
        rpcParams.put("p_card_code", cardCode.isEmpty() ? JSONObject.NULL : cardCode);
        rpcParams.put("p_updated_by", currentUserId);
        
        JSONObject result = callRPC("update_employee", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            
            logActivity("Edit Trainer", "employees", loadedEmployeeId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Trainer updated successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to update trainer: " + errorMsg);
        }
    }

    @Override
    protected void checkUnsavedData() {
        if (isEditMode && loadedPersonId > 0) {
            String currentFullName = fullNameField.getText().trim();
            String currentPhone = phoneField.getText().trim();
            String currentGuardianPhone = guardianPhoneField.getText().trim();
            String currentEmail = emailField.getText().trim();
            String currentSpecialty = specialtyField.getText().trim();
            String currentCardCode = cardCodeField.getText().trim();
            
            hasUnsavedData = !currentFullName.equals(originalFullName) ||
                             !currentPhone.equals(originalPhone) ||
                             !currentGuardianPhone.equals(originalGuardianPhone) ||
                             !currentEmail.equals(originalEmail) ||
                             !currentSpecialty.equals(originalSpecialty) ||
                             !currentCardCode.equals(originalCardCode);
        } else {
            hasUnsavedData = !fullNameField.getText().trim().isEmpty() ||
                             yearCombo.getValue() != null ||
                             monthCombo.getValue() != null ||
                             dayCombo.getValue() != null ||
                             !phoneField.getText().trim().isEmpty() ||
                             !guardianPhoneField.getText().trim().isEmpty() ||
                             !emailField.getText().trim().isEmpty() ||
                             !specialtyField.getText().trim().isEmpty() ||
                             !cardCodeField.getText().trim().isEmpty();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}