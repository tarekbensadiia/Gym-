// ==================== ملف: controller/add_person/add_member.java (معدل) ====================
package controller.add_person;

import controller.dialogs.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.paint.Color;
import javafx.application.Platform;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.Arrays;

public class add_member extends BaseAddPerson {

    // حقول إضافية خاصة بالـ Member
    private TextField guardianPhoneField;
    private Label guardianPhoneLabel;
    
    // المتغيرات الأصلية للتحقق من التغييرات
    private String originalFullName = "";
    private String originalPhone = "";
    private String originalGuardianPhone = "";
    private String originalEmail = "";
    
    // متغيرات تخزين البيانات المسترجعة
    private int loadedSubscriberId = -1;

    @Override
    protected String getTitle() {
        return isEditMode ? "GYM POWER PRO - Edit Member" : "GYM POWER PRO - Add New Member";
    }

    @Override
    protected String getPersonType() {
        return "Member";
    }

    @Override
    protected String getIcon() {
        return "👤";
    }

    @Override
    protected void addSpecificFields(GridPane formGrid, int rowCounter) {
        int row = rowCounter;
        
        // حقل ولي الأمر
        guardianPhoneLabel = new Label("Guardian's Phone Number (Optional)");
        guardianPhoneLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        guardianPhoneLabel.setTextFill(GRAY_DARK);
        
        guardianPhoneField = createTextField("Enter guardian's phone number");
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
    }

    @Override
    protected void addConfirmationDetails(StringBuilder message) {
        String fullName = fullNameField.getText().trim();
        String guardianPhone = guardianPhoneField.getText().trim();
        message.append("• Full Name: ").append(fullName).append("\n");
        message.append("• Guardian Phone: ").append(guardianPhone.isEmpty() ? "Not provided" : guardianPhone).append("\n");
    }

    @Override
    protected boolean validateSpecificFields() {
        // التحقق من رقم هاتف ولي الأمر (اختياري)
        String guardianPhone = guardianPhoneField.getText().trim();
        if (!guardianPhone.isEmpty() && !PHONE_PATTERN.matcher(guardianPhone).matches()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Guardian phone number must contain only numbers and can start with +");
            guardianPhoneField.requestFocus();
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

            if ("subscriber".equals(editType)) {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_subscriber_id", editId);
                
                JSONObject result = callRPC("get_subscriber_by_id", rpcParams);
                
                if (result != null && result.has("subscriber_id")) {
                    loadedSubscriberId = result.getInt("subscriber_id");
                    
                    if (result.has("person_id") && !result.isNull("person_id")) {
                        loadedPersonId = result.getInt("person_id");
                    }
                    
                    // ========== استخدام full_name بدلاً من first_name و last_name ==========
                    String fullName = result.optString("full_name", "");
                    String birthDateStr = result.optString("birth_date", null);
                    String phone = result.optString("phone", "");
                    String guardianPhone = result.optString("parent_phone", "");
                    String email = result.optString("email", "");
                    
                    // حفظ القيم الأصلية للتحقق من التغييرات
                    originalFullName = fullName;
                    originalPhone = phone;
                    originalGuardianPhone = guardianPhone;
                    originalEmail = email;
                    
                    final String finalFullName = fullName;
                    final String finalBirthDateStr = birthDateStr;
                    final String finalPhone = phone;
                    final String finalGuardianPhone = guardianPhone;
                    final String finalEmail = email;
                    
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
                        emailField.setEditable(true);
                        emailField.setDisable(false);
                        
                        System.out.println("Data loaded successfully: PersonID=" + loadedPersonId + 
                                         ", SubscriberID=" + loadedSubscriberId);
                    });
                } else {
                    String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Could not find subscriber with ID: " + editId;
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

        if (currentUserId <= 0) {
            ErrorDialog.show(primaryStage, "Error", "Could not identify current user.");
            return;
        }

        final String finalFullName = fullName;
        final LocalDate finalBirthDate = birthDate;
        final String finalPhone = phone;
        final String finalGuardianPhone = guardianPhone;
        final String finalEmail = email;

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Processing...");
        loadingAlert.setHeaderText(null);
        loadingAlert.setGraphic(loadingIndicator);
        loadingAlert.setContentText(isEditMode ? "Updating member..." : "Adding new member...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                if (isEditMode) {
                    updateMember(finalFullName, finalBirthDate, finalPhone, 
                                finalGuardianPhone, finalEmail, loadingAlert);
                } else {
                    addNewMember(finalFullName, finalBirthDate, finalPhone, 
                                finalGuardianPhone, finalEmail, loadingAlert);
                }
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    loadingAlert.close();
                    
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("duplicate")) {
                        ErrorDialog.show(primaryStage, "Duplicate Error", 
                            "This information already exists in the system.\nPlease check phone number or email.");
                    } else {
                        ErrorDialog.show(primaryStage, "Database Error", "Failed to save member: " + errorMessage);
                    }
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void addNewMember(String fullName, LocalDate birthDate,
                              String phone, String guardianPhone, String email, 
                              Alert loadingAlert) throws Exception {
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", guardianPhone.isEmpty() ? JSONObject.NULL : guardianPhone);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_gym_id", currentGymId);
        rpcParams.put("p_created_by", currentUserId);
        
        JSONObject result = callRPC("add_new_subscriber", rpcParams);
        
        if (result != null && result.has("subscriber_id")) {
            int subscriberId = result.getInt("subscriber_id");
            
            logActivity("Add Member", "subscribers", subscriberId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Member added successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to add member: " + errorMsg);
        }
    }

    private void updateMember(String fullName, LocalDate birthDate,
                              String phone, String guardianPhone, String email, 
                              Alert loadingAlert) throws Exception {
        
        if (loadedPersonId <= 0 || loadedSubscriberId <= 0) {
            throw new Exception("No person ID found for update. Please try reloading the data.");
        }
        
        System.out.println("Updating member with PersonID: " + loadedPersonId + 
                         ", SubscriberID: " + loadedSubscriberId);
        
        JSONObject rpcParams = new JSONObject();
        rpcParams.put("p_subscriber_id", loadedSubscriberId);
        rpcParams.put("p_person_id", loadedPersonId);
        rpcParams.put("p_full_name", fullName);
        rpcParams.put("p_birth_date", birthDate != null ? birthDate.toString() : JSONObject.NULL);
        rpcParams.put("p_phone", phone.isEmpty() ? JSONObject.NULL : phone);
        rpcParams.put("p_parent_phone", guardianPhone.isEmpty() ? JSONObject.NULL : guardianPhone);
        rpcParams.put("p_email", email.isEmpty() ? JSONObject.NULL : email);
        rpcParams.put("p_updated_by", currentUserId);
        
        JSONObject result = callRPC("update_subscriber", rpcParams);
        
        if (result != null && result.has("success") && result.getBoolean("success")) {
            
            logActivity("Edit Member", "subscribers", loadedSubscriberId, fullName);
            
            javafx.application.Platform.runLater(() -> {
                loadingAlert.close();
                InfoDialog.show(primaryStage, "Success", "Member updated successfully!");
                primaryStage.close();
            });
        } else {
            String errorMsg = (result != null && result.has("error")) ? result.getString("error") : "Unknown error";
            throw new Exception("Failed to update member: " + errorMsg);
        }
    }

    @Override
    protected void checkUnsavedData() {
        String currentFullName = fullNameField.getText().trim();
        String currentPhone = phoneField.getText().trim();
        String currentGuardianPhone = guardianPhoneField.getText().trim();
        String currentEmail = emailField.getText().trim();
        
        if (isEditMode && loadedPersonId > 0) {
            hasUnsavedData = !currentFullName.equals(originalFullName) ||
                             !currentPhone.equals(originalPhone) ||
                             !currentGuardianPhone.equals(originalGuardianPhone) ||
                             !currentEmail.equals(originalEmail);
        } else {
            hasUnsavedData = !currentFullName.isEmpty() ||
                             yearCombo.getValue() != null ||
                             monthCombo.getValue() != null ||
                             dayCombo.getValue() != null ||
                             !currentPhone.isEmpty() ||
                             !currentGuardianPhone.isEmpty() ||
                             !currentEmail.isEmpty();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}