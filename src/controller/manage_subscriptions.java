// ==================== ملف: controller/manage_subscriptions.java (معدل بالكامل مع إصلاح مشكلة نافذة التأكيد) ====================
package controller;

import controller.dialogs.*;
import util.SupabaseConnection;

import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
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
import javafx.stage.StageStyle;
import javafx.stage.Modality;
import javafx.util.Callback;
import javafx.animation.FadeTransition;
import javafx.animation.RotateTransition;
import javafx.util.Duration;

import javax.smartcardio.*;
import java.util.List;
import java.util.concurrent.Future;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class manage_subscriptions extends Application {

    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    
    private static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    private static final Color ORANGE_DARK = Color.rgb(255, 140, 0);
    private static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    private static final Color GREEN_SUCCESS = Color.rgb(40, 167, 69);
    private static final Color ORANGE_WARNING = Color.rgb(255, 193, 7);
    private static final Color BLUE_INFO = Color.rgb(23, 162, 184);
    private static final Color RED_DANGER = Color.rgb(220, 53, 69);
    
    // للتعامل مع قارئ البطاقات
    private ExecutorService cardReaderExecutor;
    private volatile boolean isScanning = false;
    private Future<?> cardReadingFuture;
    
    public static class Subscription {
        private int dbId;
        private final SimpleStringProperty name;
        private final SimpleStringProperty startDate;
        private final SimpleStringProperty endDate;
        private final SimpleStringProperty status;
        private final SimpleStringProperty duration;
        private final SimpleStringProperty price;
        private final SimpleStringProperty sessionsTotal;
        private final SimpleStringProperty sessionsUsed;
        private final SimpleStringProperty sessionsDisplay;
        private final SimpleStringProperty freezeStartDate;
        private final SimpleStringProperty originalEndDate;
        private final SimpleStringProperty memberName;
        private final SimpleStringProperty memberId;
        private final SimpleStringProperty machines;
        private final SimpleStringProperty cardCode;
        private int subscriberId;
        private int subscriptionTypeId;
        private double priceValue;
        private String currency;
        private int sessionUsedValue;
        private int sessionTotalValue;
        
        public Subscription(JSONObject json) {
            this.dbId = -1;
            this.subscriberId = -1;
            this.subscriptionTypeId = -1;
            this.name = new SimpleStringProperty("");
            this.startDate = new SimpleStringProperty("");
            this.endDate = new SimpleStringProperty("");
            this.status = new SimpleStringProperty("Unknown");
            this.duration = new SimpleStringProperty("");
            this.price = new SimpleStringProperty("");
            this.sessionsTotal = new SimpleStringProperty("0");
            this.sessionsUsed = new SimpleStringProperty("0");
            this.sessionsDisplay = new SimpleStringProperty("0/0");
            this.freezeStartDate = new SimpleStringProperty("");
            this.originalEndDate = new SimpleStringProperty("");
            this.memberName = new SimpleStringProperty("");
            this.memberId = new SimpleStringProperty("");
            this.machines = new SimpleStringProperty("");
            this.cardCode = new SimpleStringProperty("");
            this.priceValue = 0.0;
            this.currency = "DZD";
            this.sessionUsedValue = 0;
            this.sessionTotalValue = 0;
            
            try {
                if (json != null) {
                    this.dbId = json.optInt("id", -1);
                    this.subscriberId = json.optInt("subscriber_id", -1);
                    this.subscriptionTypeId = json.optInt("subscription_id", -1);
                    this.name.set(json.optString("subscription_name", ""));
                    this.startDate.set(formatDate(json.optString("start_date", "")));
                    this.endDate.set(formatDate(json.optString("end_date", "")));
                    this.cardCode.set(json.optString("card_code", ""));
                    
                    // قراءة عدد الحصص
                    this.sessionTotalValue = json.optInt("session_count", 0);
                    this.sessionUsedValue = json.optInt("session_used", 0);
                    
                    this.sessionsTotal.set(String.valueOf(sessionTotalValue));
                    this.sessionsUsed.set(String.valueOf(sessionUsedValue));
                    
                    // تحديث عرض الحصص
                    updateSessionsDisplay();
                    
                    String status = determineStatus(json);
                    this.status.set(status);
                    
                    int durationDays = json.optInt("duration", 30);
                    this.duration.set(durationDays + " days");
                    
                    this.currency = json.optString("currency", "DZD");
                    this.priceValue = json.optDouble("price", 0.0);
                    this.price.set(currency + " " + String.format("%.2f", priceValue));
                    
                    this.freezeStartDate.set(formatDate(json.optString("freeze_date", "")));
                    this.originalEndDate.set(formatDate(json.optString("original_end_date", "")));
                    this.memberName.set(json.optString("member_name", ""));
                    this.memberId.set(String.valueOf(json.optInt("subscriber_id", -1)));
                    this.machines.set(json.optString("machines", ""));
                }
            } catch (Exception e) {
                System.err.println("Error creating Subscription from JSON: " + e.getMessage());
            }
        }
        
        private void updateSessionsDisplay() {
            if (sessionTotalValue == 0) {
                sessionsDisplay.set("Unlimited");
            } else {
                sessionsDisplay.set(sessionUsedValue + "/" + sessionTotalValue);
            }
        }
        
        private static String formatDate(String dateStr) {
            if (dateStr == null || dateStr.isEmpty() || dateStr.equals("null")) {
                return "";
            }
            try {
                return LocalDate.parse(dateStr).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            } catch (Exception e) {
                return dateStr;
            }
        }
        
        private String determineStatus(JSONObject json) {
            // التحقق من وجود freeze_date أولاً
            if (json.has("freeze_date") && !json.isNull("freeze_date") && !json.optString("freeze_date", "").isEmpty()) {
                return "Frozen";
            }
            
            String dbStatus = json.optString("status", "active");
            LocalDate today = LocalDate.now();
            
            try {
                // التحقق من انتهاء الحصص
                if (sessionTotalValue > 0 && sessionUsedValue >= sessionTotalValue) {
                    return "Expired (Sessions finished)";
                }
                
                // التحقق من انتهاء التاريخ
                if (json.has("end_date") && !json.isNull("end_date")) {
                    LocalDate endDate = LocalDate.parse(json.optString("end_date"));
                    if (today.isAfter(endDate)) {
                        return "Expired (Date passed)";
                    }
                }
                
                if ("expired".equalsIgnoreCase(dbStatus)) {
                    return "Expired";
                }
                
                return "Active";
            } catch (Exception e) {
                return dbStatus;
            }
        }
        
        public int getDbId() { return dbId; }
        public int getSubscriberId() { return subscriberId; }
        public double getPriceValue() { return priceValue; }
        public String getCurrency() { return currency; }
        public int getSessionUsed() { return sessionUsedValue; }
        public int getSessionTotal() { return sessionTotalValue; }
        
        public String getName() { return name.get(); }
        public String getStartDate() { return startDate.get(); }
        public String getEndDate() { return endDate.get(); }
        public String getStatus() { return status.get(); }
        public String getDuration() { return duration.get(); }
        public String getPrice() { return price.get(); }
        public String getSessionsTotal() { return sessionsTotal.get(); }
        public String getSessionsUsed() { return sessionsUsed.get(); }
        public String getSessionsDisplay() { return sessionsDisplay.get(); }
        public String getFreezeStartDate() { return freezeStartDate.get(); }
        public String getOriginalEndDate() { return originalEndDate.get(); }
        public String getMemberName() { return memberName.get(); }
        public String getMemberId() { return memberId.get(); }
        public String getMachines() { return machines.get(); }
        public String getCardCode() { return cardCode.get(); }
    }
    
    public static class SelectableSubscription {
        private int dbId;
        private final SimpleStringProperty name;
        private final SimpleStringProperty duration;
        private final SimpleStringProperty price;
        private final SimpleStringProperty sessions;
        private final SimpleStringProperty machines;
        private int durationDays;
        private double priceValue;
        private String currency;
        
        public SelectableSubscription(JSONObject json) {
            this.dbId = json.optInt("id", -1);
            this.name = new SimpleStringProperty(json.optString("name", ""));
            this.durationDays = json.optInt("duration", 30);
            this.duration = new SimpleStringProperty(durationDays + " days");
            
            this.priceValue = json.optDouble("price", 0.0);
            this.currency = json.optString("currency", "DZD");
            this.price = new SimpleStringProperty(currency + " " + String.format("%.2f", priceValue));
            
            this.sessions = new SimpleStringProperty(String.valueOf(json.optInt("session_count", 0)));
            this.machines = new SimpleStringProperty(json.optString("machines", ""));
        }
        
        public int getDbId() { return dbId; }
        public String getName() { return name.get(); }
        public String getDuration() { return duration.get(); }
        public String getPrice() { return price.get(); }
        public String getSessions() { return sessions.get(); }
        public String getMachines() { return machines.get(); }
        public int getDurationDays() { return durationDays; }
        public double getPriceValue() { return priceValue; }
        public String getCurrency() { return currency; }
    }
    
    private ObservableList<Subscription> subscriptions = FXCollections.observableArrayList();
    private ObservableList<SelectableSubscription> availableSubscriptions = FXCollections.observableArrayList();
    
    private TableView<Subscription> tableView;
    private Stage primaryStage;
    private DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private DateTimeFormatter dbDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    private controller.manager_dashboard.Member managerMember = null;
    private controller.receptionist_dashboard.Member receptionistMember = null;
    
    private int currentUserId;
    private int currentGymId;
    private SelectableSubscription selectedSubscriptionForAdd = null;

    public void setMemberData(controller.manager_dashboard.Member member, int gymId, int userId) {
        this.managerMember = member;
        this.receptionistMember = null;
        this.currentGymId = gymId;
        this.currentUserId = userId;
    }
    
    public void setMemberData(controller.receptionist_dashboard.Member member, int gymId, int userId) {
        this.receptionistMember = member;
        this.managerMember = null;
        this.currentGymId = gymId;
        this.currentUserId = userId;
    }
    
    private String getCurrentMemberName() {
        if (managerMember != null) {
            return managerMember.getFullName();
        } else if (receptionistMember != null) {
            return receptionistMember.getFullName();
        }
        return "";
    }
    
    private int getCurrentMemberId() {
        if (managerMember != null) {
            return managerMember.getId();
        } else if (receptionistMember != null) {
            return receptionistMember.getId();
        }
        return -1;
    }
    
    private JSONObject callRPC(String functionName, JSONObject params) throws Exception {
        String url = SUPABASE_URL + "/rest/v1/rpc/" + functionName;
        System.out.println("Calling RPC: " + functionName + " with params: " + params);
        
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("apikey", SUPABASE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        
        try (OutputStream os = conn.getOutputStream()) {
            os.write(params.toString().getBytes());
            os.flush();
        }
        
        int responseCode = conn.getResponseCode();
        System.out.println("RPC response code: " + responseCode);
        
        if (responseCode == 200 || responseCode == 201) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
                String responseStr = response.toString();
                System.out.println("RPC response: " + responseStr);
                
                if (responseStr.startsWith("{")) {
                    return new JSONObject(responseStr);
                } else {
                    JSONObject result = new JSONObject();
                    result.put("success", true);
                    result.put("data", responseStr);
                    return result;
                }
            }
        } else {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream()))) {
                StringBuilder error = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    error.append(line);
                }
                throw new Exception("RPC call failed with code " + responseCode + ": " + error.toString());
            }
        }
    }
    
    private JSONArray callRPCArray(String functionName, JSONObject params) throws Exception {
        String url = SUPABASE_URL + "/rest/v1/rpc/" + functionName;
        System.out.println("Calling RPC (array): " + functionName + " with params: " + params);
        
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("apikey", SUPABASE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        
        try (OutputStream os = conn.getOutputStream()) {
            os.write(params.toString().getBytes());
            os.flush();
        }
        
        int responseCode = conn.getResponseCode();
        System.out.println("RPC response code for " + functionName + ": " + responseCode);
        
        if (responseCode == 200 || responseCode == 201) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
                String responseStr = response.toString();
                System.out.println("RPC response for " + functionName + ": " + responseStr);
                
                return new JSONArray(responseStr);
            }
        } else {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream()))) {
                StringBuilder error = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    error.append(line);
                }
                throw new Exception("RPC call failed with code " + responseCode + ": " + error.toString());
            }
        }
    }
    
    private void loadAvailableSubscriptions() {
        try {
            JSONObject params = new JSONObject();
            params.put("p_gym_id", currentGymId);
            
            JSONArray results = callRPCArray("get_available_subscriptions", params);
            
            availableSubscriptions.clear();
            for (int i = 0; i < results.length(); i++) {
                JSONObject row = results.getJSONObject(i);
                availableSubscriptions.add(new SelectableSubscription(row));
            }
            
            System.out.println("Loaded " + availableSubscriptions.size() + " available subscriptions");
        } catch (Exception e) {
            System.err.println("Error loading available subscriptions: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void loadMemberSubscriptions() {
        try {
            int memberId = getCurrentMemberId();
            
            if (memberId <= 0) {
                return;
            }
            
            JSONObject params = new JSONObject();
            params.put("p_subscriber_id", memberId);
            
            JSONArray results = callRPCArray("get_member_subscriptions", params);
            
            subscriptions.clear();
            for (int i = 0; i < results.length(); i++) {
                try {
                    JSONObject row = results.getJSONObject(i);
                    
                    if (!row.has("id") || !row.has("subscription_name")) {
                        System.err.println("Skipping invalid subscription row");
                        continue;
                    }
                    
                    if (!row.has("currency") || row.isNull("currency")) {
                        row.put("currency", "DZD");
                    }
                    
                    subscriptions.add(new Subscription(row));
                } catch (Exception e) {
                    System.err.println("Error parsing subscription row: " + e.getMessage());
                }
            }
            
            System.out.println("Loaded " + subscriptions.size() + " member subscriptions");
        } catch (Exception e) {
            System.err.println("Error loading member subscriptions: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ==================== دالة تسجيل العمليات ====================
    
    private void logActivity(String actionType, String targetTable, int targetId, String targetName) {
        System.out.println("===== محاولة تسجيل عملية في السجل =====");
        System.out.println("actionType: " + actionType);
        System.out.println("targetTable: " + targetTable);
        System.out.println("targetId: " + targetId);
        System.out.println("targetName: " + targetName);
        System.out.println("currentUserId: " + currentUserId);
        
        try {
            JSONObject logData = new JSONObject();
            logData.put("user_id", currentUserId);
            logData.put("action_type", actionType);
            logData.put("target_table", targetTable);
            logData.put("target_id", targetId);
            logData.put("target_name", targetName);
            logData.put("action_time", LocalDateTime.now().toString());
            
            System.out.println("بيانات السجل: " + logData.toString(2));
            
            String url = SUPABASE_URL + "/rest/v1/activity_logs";
            System.out.println("إرسال إلى URL: " + url);
            
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("apikey", SUPABASE_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Prefer", "return=minimal");
            conn.setDoOutput(true);
            
            try (OutputStream os = conn.getOutputStream()) {
                os.write(logData.toString().getBytes());
                os.flush();
            }
            
            int responseCode = conn.getResponseCode();
            System.out.println("رمز الاستجابة من Supabase: " + responseCode);
            
            if (responseCode == 201) {
                System.out.println("✅ تم تسجيل العملية بنجاح: " + actionType + " - " + targetName);
            } else {
                System.err.println("❌ فشل تسجيل العملية. رمز الاستجابة: " + responseCode);
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream()))) {
                    StringBuilder error = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        error.append(line);
                    }
                    System.err.println("رسالة الخطأ: " + error.toString());
                }
            }
        } catch (Exception e) {
            System.err.println("❌ خطأ في تسجيل العملية: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("===== انتهاء محاولة التسجيل =====\n");
    }
    
    private void logIncome(int subscriberId, int subscriptionId, double price, String currency) {
        try {
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_subscriber_id", subscriberId);
            rpcParams.put("p_subscription_id", subscriptionId);
            rpcParams.put("p_price", price);
            rpcParams.put("p_payment_date", LocalDate.now().toString());
            rpcParams.put("p_currency", currency);
            
            JSONObject result = callRPC("add_income", rpcParams);
            
            if (result != null && result.optBoolean("success", false)) {
                System.out.println("Income logged successfully");
            } else {
                System.err.println("Error logging income");
            }
        } catch (Exception e) {
            System.err.println("Error logging income: " + e.getMessage());
        }
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        
        loadAvailableSubscriptions();
        loadMemberSubscriptions();
        
        String memberName = getCurrentMemberName();
        if (!memberName.isEmpty()) {
            primaryStage.setTitle("GYM POWER PRO - Subscriptions for " + memberName);
        } else {
            primaryStage.setTitle("GYM POWER PRO - Manage Subscriptions");
        }

        BorderPane root = new BorderPane();
        
        Stop[] stops = new Stop[] {
            new Stop(0, Color.rgb(248, 249, 250)),
            new Stop(1, Color.rgb(255, 255, 255))
        };
        LinearGradient gradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops);
        root.setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, Insets.EMPTY)));

        Pane backgroundPane = new Pane();
        Circle circle1 = new Circle(80, 80, 120);
        circle1.setFill(Color.rgb(255, 107, 53, 0.03));
        Circle circle2 = new Circle(650, 400, 200);
        circle2.setFill(Color.rgb(54, 162, 235, 0.03));
        backgroundPane.getChildren().addAll(circle1, circle2);
        root.getChildren().add(backgroundPane);

        VBox contentBox = new VBox(15);
        contentBox.setAlignment(Pos.TOP_CENTER);
        contentBox.setPadding(new Insets(15));

        HBox headerBox = createHeader();
        VBox subscriptionCard = createSubscriptionCard();

        contentBox.getChildren().addAll(headerBox, subscriptionCard);
        VBox.setVgrow(subscriptionCard, Priority.ALWAYS);
        
        root.setCenter(contentBox);

        Scene scene = new Scene(root, 1000, 700);
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(650);
        primaryStage.show();

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), root);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        // اختبار التسجيل عند بدء التشغيل
        System.out.println("\n========== بدء اختبار تسجيل العمليات ==========");
        logActivity("TEST_STARTUP", "test_table", 999, "اختبار بدء التشغيل");
        System.out.println("========== انتهاء اختبار التسجيل ==========\n");
    }

    @Override
    public void stop() throws Exception {
        super.stop();
        if (cardReaderExecutor != null && !cardReaderExecutor.isShutdown()) {
            cardReaderExecutor.shutdownNow();
        }
    }

    private HBox createHeader() {
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setPadding(new Insets(0, 0, 5, 0));
        headerBox.setMaxWidth(950);

        HBox logoContainer = new HBox(5);
        logoContainer.setAlignment(Pos.CENTER_LEFT);

        Text gymText = new Text("GYM");
        gymText.setFont(Font.font("Montserrat", FontWeight.EXTRA_BOLD, 20));
        
        Stop[] gymStops = new Stop[] {
            new Stop(0, Color.rgb(40, 40, 40)),
            new Stop(1, Color.rgb(80, 80, 80))
        };
        LinearGradient gymGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, gymStops);
        gymText.setFill(gymGradient);

        Text powerText = new Text("POWER");
        powerText.setFont(Font.font("Montserrat", FontWeight.BLACK, 20));
        
        Stop[] fireStops = new Stop[] {
            new Stop(0, Color.rgb(255, 100, 0)),
            new Stop(0.5, Color.rgb(255, 150, 0)),
            new Stop(1, Color.rgb(255, 200, 0))
        };
        LinearGradient fireGradient = new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, fireStops);
        powerText.setFill(fireGradient);

        Text muscleIcon = new Text("💪");
        muscleIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 26));
        
        Stop[] muscleStops = new Stop[] {
            new Stop(0, Color.rgb(255, 100, 0)),
            new Stop(0.5, Color.rgb(255, 150, 0)),
            new Stop(1, Color.rgb(255, 200, 0))
        };
        LinearGradient muscleGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, muscleStops);
        muscleIcon.setFill(muscleGradient);

        logoContainer.getChildren().addAll(gymText, powerText, muscleIcon);

        Text pageTitle;
        String memberName = getCurrentMemberName();
        if (!memberName.isEmpty()) {
            pageTitle = new Text("Subscriptions for " + memberName);
        } else {
            pageTitle = new Text("Manage Subscriptions");
        }
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        pageTitle.setFill(ORANGE_PRIMARY);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        headerBox.getChildren().addAll(logoContainer, spacer, pageTitle);
        
        return headerBox;
    }

    private VBox createSubscriptionCard() {
        VBox card = new VBox(15);
        card.setAlignment(Pos.TOP_CENTER);
        card.setMaxWidth(950);
        card.setPadding(new Insets(20, 30, 30, 30));
        
        DropShadow cardShadow = new DropShadow();
        cardShadow.setColor(Color.rgb(0, 0, 0, 0.08));
        cardShadow.setRadius(15);
        cardShadow.setOffsetY(5);
        card.setEffect(cardShadow);
        
        card.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 20;" +
            "-fx-border-color: rgba(255, 107, 53, 0.2);" +
            "-fx-border-radius: 20;" +
            "-fx-border-width: 1;"
        );

        HBox topBar = new HBox(20);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(0, 0, 15, 0));

        TextField searchField = new TextField();
        searchField.setPromptText("Search subscriptions...");
        searchField.setPrefWidth(250);
        searchField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 15;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 15;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-size: 13px;"
        );

        Label searchIcon = new Label("🔍");
        searchIcon.setFont(Font.font("Segoe UI Emoji", 14));

        HBox searchBox = new HBox(5, searchIcon, searchField);
        searchBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statsLabel = new Label();
        statsLabel.setFont(Font.font("Segoe UI", 12));
        statsLabel.setTextFill(GRAY_DARK);
        updateStats(statsLabel);

        topBar.getChildren().addAll(searchBox, spacer, statsLabel);

        Label tableTitle = new Label("Subscriptions List");
        tableTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        tableTitle.setTextFill(ORANGE_DARK);
        tableTitle.setPadding(new Insets(0, 0, 10, 0));

        tableView = new TableView<>();
        tableView.setItems(subscriptions);
        tableView.setPrefHeight(350);
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tableView.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;"
        );

        tableView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Subscription selected = tableView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    showSubscriptionDetails(selected);
                }
            }
        });

        TableColumn<Subscription, String> nameCol = new TableColumn<>("Subscription Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(200);

        TableColumn<Subscription, String> startDateCol = new TableColumn<>("Start Date");
        startDateCol.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        startDateCol.setPrefWidth(90);

        TableColumn<Subscription, String> endDateCol = new TableColumn<>("End Date");
        endDateCol.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        endDateCol.setPrefWidth(90);

        TableColumn<Subscription, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(130);
        
        // ✅ عمود الحصص بشكل كسر
        TableColumn<Subscription, String> sessionsCol = new TableColumn<>("Sessions");
        sessionsCol.setCellValueFactory(new PropertyValueFactory<>("sessionsDisplay"));
        sessionsCol.setPrefWidth(100);
        
        // ✅ إضافة تنسيق خاص لعمود الحصص (ProgressBar)
        sessionsCol.setCellFactory(column -> new TableCell<Subscription, String>() {
            private final HBox container = new HBox(5);
            private final ProgressBar progressBar = new ProgressBar();
            private final Label sessionsLabel = new Label();
            
            {
                container.setAlignment(Pos.CENTER_LEFT);
                progressBar.setPrefWidth(60);
                progressBar.setPrefHeight(8);
                container.getChildren().addAll(progressBar, sessionsLabel);
            }
            
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Subscription subscription = getTableView().getItems().get(getIndex());
                    int total = subscription.getSessionTotal();
                    int used = subscription.getSessionUsed();
                    
                    if (total == 0) {
                        // اشتراك غير محدود
                        setGraphic(null);
                        setText("Unlimited");
                    } else {
                        double progress = (double) used / total;
                        progressBar.setProgress(progress);
                        sessionsLabel.setText(used + "/" + total);
                        
                        if (progress >= 1.0) {
                            progressBar.setStyle("-fx-accent: " + toRgbString(GRAY_DARK) + ";");
                        } else if (progress >= 0.7) {
                            progressBar.setStyle("-fx-accent: " + toRgbString(ORANGE_WARNING) + ";");
                        } else {
                            progressBar.setStyle("-fx-accent: " + toRgbString(GREEN_SUCCESS) + ";");
                        }
                        
                        setGraphic(container);
                    }
                }
            }
        });
        
        statusCol.setCellFactory(new Callback<TableColumn<Subscription, String>, TableCell<Subscription, String>>() {
            @Override
            public TableCell<Subscription, String> call(TableColumn<Subscription, String> param) {
                return new TableCell<Subscription, String>() {
                    private final HBox container = new HBox(5);
                    private final Circle statusDot = new Circle(5);
                    private final Label statusText = new Label();
                    
                    {
                        container.setAlignment(Pos.CENTER_LEFT);
                        container.getChildren().addAll(statusDot, statusText);
                    }
                    
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        
                        if (empty || item == null) {
                            setGraphic(null);
                            setText(null);
                        } else {
                            statusText.setText(item);
                            statusText.setTextFill(Color.BLACK);
                            
                            if (item.startsWith("Frozen")) {
                                statusDot.setFill(BLUE_INFO);
                            } else if (item.startsWith("Active")) {
                                Subscription subscription = getTableView().getItems().get(getIndex());
                                try {
                                    LocalDate endDate = LocalDate.parse(subscription.getEndDate(), dateFormatter);
                                    LocalDate today = LocalDate.now();
                                    long daysLeft = ChronoUnit.DAYS.between(today, endDate);
                                    
                                    if (daysLeft <= 3 && daysLeft >= 0) {
                                        statusDot.setFill(ORANGE_WARNING);
                                    } else {
                                        statusDot.setFill(GREEN_SUCCESS);
                                    }
                                } catch (Exception e) {
                                    statusDot.setFill(GREEN_SUCCESS);
                                }
                            } else if (item.startsWith("Expired")) {
                                statusDot.setFill(GRAY_DARK);
                            } else {
                                statusDot.setFill(GRAY_DARK);
                            }
                            
                            setGraphic(container);
                        }
                    }
                };
            }
        });

        tableView.getColumns().addAll(nameCol, startDateCol, endDateCol, statusCol, sessionsCol);

        tableView.setRowFactory(tv -> {
            TableRow<Subscription> row = new TableRow<>();
            row.setOnContextMenuRequested(event -> {
                if (!row.isEmpty()) {
                    Subscription selected = row.getItem();
                    tableView.getSelectionModel().select(selected);
                    
                    ContextMenu contextMenu = createContextMenuForSubscription(selected);
                    contextMenu.show(row, event.getScreenX(), event.getScreenY());
                }
            });
            return row;
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isEmpty()) {
                tableView.setItems(subscriptions);
            } else {
                ObservableList<Subscription> filtered = FXCollections.observableArrayList();
                String lowerSearch = newVal.toLowerCase();
                for (Subscription sub : subscriptions) {
                    if (sub.getName().toLowerCase().contains(lowerSearch) ||
                        sub.getStatus().toLowerCase().contains(lowerSearch) ||
                        sub.getDuration().toLowerCase().contains(lowerSearch) ||
                        sub.getPrice().toLowerCase().contains(lowerSearch)) {
                        filtered.add(sub);
                    }
                }
                tableView.setItems(filtered);
            }
        });

        subscriptions.addListener((ListChangeListener<Subscription>) change -> {
            updateStats(statsLabel);
        });

        HBox bottomBox = new HBox(20);
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setPadding(new Insets(20, 0, 10, 0));

        Button addButton = new Button("➕ Add Subscription");
        addButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        addButton.setPrefWidth(180);
        addButton.setPrefHeight(40);
        addButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-border: none;"
        );

        DropShadow addButtonShadow = new DropShadow();
        addButtonShadow.setColor(Color.rgb(255, 140, 0, 0.5));
        addButtonShadow.setRadius(6);
        addButtonShadow.setOffsetY(3);
        addButton.setEffect(addButtonShadow);

        addButton.setOnMouseEntered(e -> {
            addButton.setStyle("-fx-background-color: #FFA500; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(Color.rgb(255, 140, 0, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            addButton.setEffect(hoverShadow);
        });

        addButton.setOnMouseExited(e -> {
            addButton.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand;");
            addButton.setEffect(addButtonShadow);
        });

        addButton.setOnAction(e -> showAddSubscriptionDialog());

        String memberName = getCurrentMemberName();
        if (!memberName.isEmpty()) {
            Button backButton = new Button("← Back");
            backButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            backButton.setPrefWidth(150);
            backButton.setPrefHeight(40);
            backButton.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: #FF8C00;" +
                "-fx-border-color: #FF8C00;" +
                "-fx-border-radius: 8;" +
                "-fx-background-radius: 8;" +
                "-fx-cursor: hand;" +
                "-fx-border-width: 1.5;"
            );

            Button finalBackButton = backButton;
            
            backButton.setOnMouseEntered(e -> {
                finalBackButton.setStyle("-fx-background-color: #FFF4E6; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 1.5;");
            });

            backButton.setOnMouseExited(e -> {
                finalBackButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 1.5;");
            });

            backButton.setOnAction(e -> {
                boolean confirmed = ConfirmationDialog.show(
                    primaryStage,
                    "Confirm Exit",
                    "Are you sure you want to go back?"
                );
                
                if (confirmed) {
                    primaryStage.close();
                }
            });
            
            bottomBox.getChildren().addAll(backButton, addButton);
        } else {
            bottomBox.getChildren().addAll(addButton);
        }

        VBox content = new VBox(10);
        content.getChildren().addAll(topBar, tableTitle, tableView, bottomBox);
        
        card.getChildren().addAll(content);
        
        return card;
    }
    
    private void updateStats(Label statsLabel) {
        long active = 0;
        long expired = 0;
        long frozen = 0;
        
        for (Subscription sub : subscriptions) {
            String status = sub.getStatus();
            if (status.equals("Active")) {
                active++;
            } else if (status.startsWith("Frozen")) {
                frozen++;
            } else if (status.startsWith("Expired")) {
                expired++;
            }
        }
        
        statsLabel.setText("📊 Active: " + active + " | ❄️ Frozen: " + frozen + " | ⏰ Expired: " + expired);
    }
    
    private ContextMenu createContextMenuForSubscription(Subscription subscription) {
        ContextMenu contextMenu = new ContextMenu();
        
        MenuItem detailsItem = new MenuItem("👁️ View Details");
        detailsItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
        detailsItem.setOnAction(e -> showSubscriptionDetails(subscription));
        contextMenu.getItems().add(detailsItem);
        
        contextMenu.getItems().add(new SeparatorMenuItem());
        
        String status = subscription.getStatus();
        
        if (status.equals("Active")) {
            // إضافة خيار تسجيل الحضور للاشتراكات النشطة
            MenuItem attendItem = new MenuItem("✅ Mark Attendance");
            attendItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
            attendItem.setOnAction(e -> markAttendance(subscription));
            contextMenu.getItems().add(attendItem);
            
            MenuItem freezeItem = new MenuItem("❄️ Freeze Subscription");
            freezeItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
            freezeItem.setOnAction(e -> openFreezeDialog(subscription));
            contextMenu.getItems().add(freezeItem);
        }
        else if (status.startsWith("Frozen")) {
            MenuItem unfreezeItem = new MenuItem("🔥 Unfreeze Subscription");
            unfreezeItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
            unfreezeItem.setOnAction(e -> unfreezeSubscription(subscription));
            contextMenu.getItems().add(unfreezeItem);
            
            MenuItem deleteItem = new MenuItem("🗑️ Delete Subscription");
            deleteItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
            deleteItem.setOnAction(e -> deleteSubscription(subscription));
            contextMenu.getItems().add(deleteItem);
        }
        else if (status.startsWith("Expired")) {
            MenuItem renewItem = new MenuItem("🔄 Renew Subscription");
            renewItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
            renewItem.setOnAction(e -> renewSubscription(subscription));
            contextMenu.getItems().add(renewItem);
            
            MenuItem deleteItem = new MenuItem("🗑️ Delete Subscription");
            deleteItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
            deleteItem.setOnAction(e -> deleteSubscription(subscription));
            contextMenu.getItems().add(deleteItem);
        }
        
        return contextMenu;
    }

    private HBox createDialogHeader(String title) {
        HBox headerBox = new HBox(15);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setPadding(new Insets(0, 0, 20, 0));
        
        Text muscleIcon = new Text("💪");
        muscleIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 32));
        
        LinearGradient muscleGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, 
            new Stop(0, ORANGE_PRIMARY), new Stop(0.5, ORANGE_DARK), new Stop(1, Color.rgb(255, 200, 0)));
        muscleIcon.setFill(muscleGradient);
        
        DropShadow muscleShadow = new DropShadow();
        muscleShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.4));
        muscleShadow.setRadius(5);
        muscleShadow.setOffsetX(1);
        muscleShadow.setOffsetY(1);
        muscleIcon.setEffect(muscleShadow);
        
        Text titleText = new Text(title);
        titleText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        
        LinearGradient titleGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, 
            new Stop(0, ORANGE_PRIMARY), new Stop(0.5, ORANGE_DARK), new Stop(1, Color.rgb(255, 200, 0)));
        titleText.setFill(titleGradient);
        
        headerBox.getChildren().addAll(muscleIcon, titleText);
        
        return headerBox;
    }

    private String readCardFromReader() throws Exception {
        TerminalFactory factory = TerminalFactory.getDefault();
        List<CardTerminal> terminals = factory.terminals().list();
        
        if (terminals.isEmpty()) {
            throw new Exception("No card reader found");
        }
        
        CardTerminal terminal = terminals.get(0);
        System.out.println("Using card reader: " + terminal.getName());
        
        terminal.waitForCardPresent(0);
        
        Card card = terminal.connect("*");
        CardChannel channel = card.getBasicChannel();
        
        byte[] uid = card.getATR().getBytes();
        
        StringBuilder uidHex = new StringBuilder();
        for (byte b : uid) {
            uidHex.append(String.format("%02X", b));
        }
        
        card.disconnect(false);
        
        System.out.println("Card UID: " + uidHex.toString());
        return uidHex.toString();
    }

    private void showScannerDialog(TextField targetField) {
        Stage scannerStage = new Stage();
        scannerStage.initModality(Modality.APPLICATION_MODAL);
        scannerStage.initStyle(StageStyle.TRANSPARENT);
        scannerStage.setAlwaysOnTop(true);
        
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
        
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(0, 0, 0, 0.2));
        shadow.setRadius(20);
        container.setEffect(shadow);
        
        Label titleLabel = new Label("📷 RFID Scanner");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(ORANGE_PRIMARY);
        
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
        
        RotateTransition rotateTransition = new RotateTransition(Duration.seconds(2), outerCircle);
        rotateTransition.setByAngle(360);
        rotateTransition.setCycleCount(RotateTransition.INDEFINITE);
        rotateTransition.play();
        
        FadeTransition fadeTransition = new FadeTransition(Duration.seconds(1), innerCircle);
        fadeTransition.setFromValue(0.5);
        fadeTransition.setToValue(1.0);
        fadeTransition.setCycleCount(FadeTransition.INDEFINITE);
        fadeTransition.setAutoReverse(true);
        fadeTransition.play();
        
        Label instructionLabel = new Label("Waiting for card...");
        instructionLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 16));
        instructionLabel.setTextFill(GRAY_DARK);
        
        Label subLabel = new Label("Please tap your card on the reader");
        subLabel.setFont(Font.font("Segoe UI", 14));
        subLabel.setTextFill(GRAY_DARK.deriveColor(0, 1, 1, 0.7));
        
        Label readerStatusLabel = new Label();
        readerStatusLabel.setFont(Font.font("Segoe UI", 12));
        readerStatusLabel.setVisible(false);
        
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
        
        manualField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                String code = manualField.getText().trim();
                if (!code.isEmpty()) {
                    targetField.setText(code);
                    scannerStage.close();
                }
            } else if (event.getCode() == KeyCode.ESCAPE) {
                scannerStage.close();
            }
        });
        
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
        
        scannerStage.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                isScanning = false;
                scannerStage.close();
            }
        });
        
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
        
        scannerStage.setOnShown(e -> {
            scannerStage.setX(primaryStage.getX() + (primaryStage.getWidth() - container.getWidth()) / 2);
            scannerStage.setY(primaryStage.getY() + (primaryStage.getHeight() - container.getHeight()) / 2);
            
            if (!readerStatusLabel.isVisible()) {
                isScanning = true;
                cardReaderExecutor = Executors.newSingleThreadExecutor();
                
                cardReadingFuture = cardReaderExecutor.submit(() -> {
                    try {
                        String cardCode = readCardFromReader();
                        
                        javafx.application.Platform.runLater(() -> {
                            if (isScanning && cardCode != null && !cardCode.isEmpty()) {
                                targetField.setText(cardCode);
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

    private void showAddSubscriptionDialog() {
        if (getCurrentMemberId() <= 0) {
            ErrorDialog.show(primaryStage, "Error", "No member selected");
            return;
        }

        Stage addStage = new Stage();
        addStage.initStyle(StageStyle.UTILITY);
        addStage.setTitle("Add New Subscription");
        addStage.initOwner(primaryStage);
        
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: white;");
        
        VBox content = new VBox(20);
        content.setAlignment(Pos.TOP_CENTER);
        
        HBox headerBox = createDialogHeader("Add New Subscription");
        
        String currentMemberName = getCurrentMemberName();
        if (!currentMemberName.isEmpty()) {
            Label memberLabel = new Label("Member: " + currentMemberName);
            memberLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
            memberLabel.setTextFill(GRAY_DARK);
            content.getChildren().add(memberLabel);
        }
        
        VBox subscriptionTypeBox = new VBox(5);
        Label typeLabel = new Label("Subscription Type *");
        typeLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        typeLabel.setTextFill(GRAY_DARK);
        
        HBox typeSelectionBox = new HBox(10);
        typeSelectionBox.setAlignment(Pos.CENTER_LEFT);
        
        TextField selectedTypeField = new TextField();
        selectedTypeField.setPromptText("Select subscription type");
        selectedTypeField.setPrefWidth(300);
        selectedTypeField.setEditable(false);
        selectedTypeField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 8;" +
            "-fx-font-size: 13;"
        );
        
        Button selectTypeButton = new Button("Choose...");
        selectTypeButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-weight: bold;"
        );
        
        DropShadow selectButtonShadow = new DropShadow();
        selectButtonShadow.setColor(Color.rgb(255, 140, 0, 0.5));
        selectButtonShadow.setRadius(5);
        selectButtonShadow.setOffsetY(2);
        selectTypeButton.setEffect(selectButtonShadow);
        
        selectTypeButton.setOnMouseEntered(e -> {
            selectTypeButton.setStyle("-fx-background-color: #FFA500; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(Color.rgb(255, 140, 0, 0.6));
            hoverShadow.setRadius(6);
            hoverShadow.setOffsetY(3);
            selectTypeButton.setEffect(hoverShadow);
        });

        selectTypeButton.setOnMouseExited(e -> {
            selectTypeButton.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            selectTypeButton.setEffect(selectButtonShadow);
        });
        
        selectTypeButton.setOnAction(e -> showSingleSubscriptionSelectionDialog(selectedTypeField));
        
        typeSelectionBox.getChildren().addAll(selectedTypeField, selectTypeButton);
        subscriptionTypeBox.getChildren().addAll(typeLabel, typeSelectionBox);
        
        VBox cardSection = new VBox(15);
        cardSection.setPadding(new Insets(15, 0, 0, 0));
        
        Label cardLabel = new Label("Card Information");
        cardLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        cardLabel.setTextFill(ORANGE_PRIMARY);
        
        HBox cardInputBox = new HBox(20);
        cardInputBox.setAlignment(Pos.CENTER_LEFT);
        
        TextField cardCodeField = new TextField();
        cardCodeField.setPromptText("Enter card code manually");
        cardCodeField.setPrefWidth(300);
        cardCodeField.setPrefHeight(40);
        cardCodeField.setStyle(
            "-fx-background-color: #f8f9fa;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-size: 14px;"
        );
        
        Button scanButton = new Button("📷 Scan Card");
        scanButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        scanButton.setPrefWidth(150);
        scanButton.setPrefHeight(40);
        scanButton.setStyle(
            "-fx-background-color: " + toRgbString(BLUE_INFO) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-border: none;"
        );
        
        DropShadow scanButtonShadow = new DropShadow();
        scanButtonShadow.setColor(BLUE_INFO.deriveColor(0, 1, 1, 0.5));
        scanButtonShadow.setRadius(6);
        scanButtonShadow.setOffsetY(3);
        scanButton.setEffect(scanButtonShadow);
        
        scanButton.setOnMouseEntered(e -> {
            scanButton.setStyle("-fx-background-color: " + toRgbString(BLUE_INFO.deriveColor(0, -0.1, 1, 1)) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(BLUE_INFO.deriveColor(0, 1, 1, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            scanButton.setEffect(hoverShadow);
        });
        
        scanButton.setOnMouseExited(e -> {
            scanButton.setStyle("-fx-background-color: " + toRgbString(BLUE_INFO) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            scanButton.setEffect(scanButtonShadow);
        });
        
        scanButton.setOnAction(e -> showScannerDialog(cardCodeField));
        
        scanButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                scanButton.fire();
                event.consume();
            }
        });
        
        Region cardSpacer = new Region();
        HBox.setHgrow(cardSpacer, Priority.ALWAYS);
        
        Label cardPreviewLabel = new Label("Card code will appear here");
        cardPreviewLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 14));
        cardPreviewLabel.setTextFill(GRAY_DARK);
        
        cardCodeField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                cardPreviewLabel.setText("✓ Card code: " + newVal);
                cardPreviewLabel.setTextFill(GREEN_SUCCESS);
            } else {
                cardPreviewLabel.setText("Card code will appear here");
                cardPreviewLabel.setTextFill(GRAY_DARK);
            }
        });
        
        cardInputBox.getChildren().addAll(cardCodeField, scanButton, cardSpacer, cardPreviewLabel);
        cardSection.getChildren().addAll(cardLabel, cardInputBox);
        
        GridPane dateGrid = new GridPane();
        dateGrid.setHgap(20);
        dateGrid.setVgap(10);
        dateGrid.setPadding(new Insets(10, 0, 10, 0));
        
        Label startDateLabel = new Label("Start Date *");
        startDateLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        startDateLabel.setTextFill(GRAY_DARK);
        
        DatePicker startDatePicker = new DatePicker(LocalDate.now());
        startDatePicker.setPrefWidth(250);
        startDatePicker.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;"
        );
        
        startDatePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                LocalDate today = LocalDate.now();
                setDisable(empty || date.isBefore(today));
            }
        });
        
        Label endDateLabel = new Label("End Date");
        endDateLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        endDateLabel.setTextFill(GRAY_DARK);
        
        TextField endDateField = new TextField();
        endDateField.setPrefWidth(250);
        endDateField.setEditable(false);
        endDateField.setDisable(true);
        endDateField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 8;" +
            "-fx-font-size: 13;" +
            "-fx-opacity: 0.7;"
        );
        
        Runnable updateEndDate = () -> {
            LocalDate startDate = startDatePicker.getValue();
            if (startDate != null && selectedSubscriptionForAdd != null) {
                int days = selectedSubscriptionForAdd.getDurationDays();
                LocalDate endDate = startDate.plusDays(days);
                endDateField.setText(endDate.format(dateFormatter));
            } else {
                endDateField.setText("");
            }
        };
        
        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> updateEndDate.run());
        
        selectedTypeField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                for (SelectableSubscription sub : availableSubscriptions) {
                    if (sub.getName().equals(newVal)) {
                        selectedSubscriptionForAdd = sub;
                        break;
                    }
                }
            } else {
                selectedSubscriptionForAdd = null;
            }
            updateEndDate.run();
        });
        
        dateGrid.add(startDateLabel, 0, 0);
        dateGrid.add(startDatePicker, 0, 1);
        dateGrid.add(endDateLabel, 1, 0);
        dateGrid.add(endDateField, 1, 1);
        
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));
        
        Button saveButton = new Button("Add Subscription");
        saveButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        saveButton.setPrefWidth(160);
        saveButton.setPrefHeight(40);
        saveButton.setStyle(
            "-fx-background-color: #FF8C00;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-border: none;"
        );
        
        DropShadow saveButtonShadow = new DropShadow();
        saveButtonShadow.setColor(Color.rgb(255, 140, 0, 0.5));
        saveButtonShadow.setRadius(6);
        saveButtonShadow.setOffsetY(3);
        saveButton.setEffect(saveButtonShadow);
        
        saveButton.setOnMouseEntered(e -> {
            saveButton.setStyle("-fx-background-color: #FFA500; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(Color.rgb(255, 140, 0, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            saveButton.setEffect(hoverShadow);
        });

        saveButton.setOnMouseExited(e -> {
            saveButton.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            saveButton.setEffect(saveButtonShadow);
        });
        
        saveButton.setOnAction(e -> {
            if (validateAddSubscription(selectedTypeField.getText(), startDatePicker.getValue())) {
                boolean confirmed = ConfirmationDialog.show(
                    primaryStage,
                    "Confirm Add Subscription",
                    "Are you sure you want to add this subscription?\n\n" +
                    "Subscription: " + selectedTypeField.getText() + "\n" +
                    "Start Date: " + startDatePicker.getValue().format(dateFormatter) + "\n" +
                    "End Date: " + endDateField.getText() + "\n" +
                    (cardCodeField.getText().isEmpty() ? "" : "Card Code: " + cardCodeField.getText())
                );
                
                if (confirmed) {
                    addSubscriptionToDatabase(selectedSubscriptionForAdd, startDatePicker.getValue(), cardCodeField.getText().trim(), addStage);
                }
            }
        });
        
        Button cancelButton = new Button("Cancel");
        cancelButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        cancelButton.setPrefWidth(160);
        cancelButton.setPrefHeight(40);
        cancelButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #FF8C00;" +
            "-fx-border-color: #FF8C00;" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-border-width: 2;"
        );
        
        cancelButton.setOnMouseEntered(e -> {
            cancelButton.setStyle("-fx-background-color: #FFF4E6; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 2;");
        });

        cancelButton.setOnMouseExited(e -> {
            cancelButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 2;");
        });
        
        cancelButton.setOnAction(e -> {
            boolean confirmed = ConfirmationDialog.show(
                primaryStage,
                "Confirm Cancel",
                "Are you sure you want to cancel?"
            );
            
            if (confirmed) {
                addStage.close();
            }
        });
        
        buttonBox.getChildren().addAll(saveButton, cancelButton);
        
        content.getChildren().addAll(headerBox, subscriptionTypeBox, cardSection, dateGrid, buttonBox);
        root.setCenter(content);

        Scene scene = new Scene(root, 550, 600);
        
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                if (saveButton.isFocused() || event.isControlDown()) {
                    saveButton.fire();
                    event.consume();
                }
            } else if (event.getCode() == KeyCode.ESCAPE) {
                cancelButton.fire();
                event.consume();
            }
        });
        
        selectedTypeField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.RIGHT || event.getCode() == KeyCode.DOWN) {
                cardCodeField.requestFocus();
                event.consume();
            }
        });
        
        cardCodeField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.LEFT || event.getCode() == KeyCode.UP) {
                selectedTypeField.requestFocus();
                event.consume();
            } else if (event.getCode() == KeyCode.RIGHT || event.getCode() == KeyCode.DOWN) {
                startDatePicker.requestFocus();
                event.consume();
            }
        });
        
        startDatePicker.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.LEFT || event.getCode() == KeyCode.UP) {
                cardCodeField.requestFocus();
                event.consume();
            } else if (event.getCode() == KeyCode.RIGHT || event.getCode() == KeyCode.DOWN) {
                saveButton.requestFocus();
                event.consume();
            }
        });
        
        saveButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.LEFT || event.getCode() == KeyCode.UP) {
                startDatePicker.requestFocus();
                event.consume();
            } else if (event.getCode() == KeyCode.RIGHT || event.getCode() == KeyCode.DOWN) {
                cancelButton.requestFocus();
                event.consume();
            }
        });
        
        cancelButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.LEFT || event.getCode() == KeyCode.UP) {
                saveButton.requestFocus();
                event.consume();
            }
        });
        
        Tooltip.install(saveButton, new Tooltip("Save (Ctrl+Enter)"));
        Tooltip.install(cancelButton, new Tooltip("Cancel (ESC)"));
        
        addStage.setScene(scene);
        addStage.show();
    }
    
    // ✅ دالة الإضافة (مع تسجيل في السجل)
    private void addSubscriptionToDatabase(SelectableSubscription subscription, LocalDate startDate, String cardCode, Stage addStage) {
        try {
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_subscriber_id", getCurrentMemberId());
            rpcParams.put("p_subscription_id", subscription.getDbId());
            rpcParams.put("p_start_date", startDate.format(dbDateFormatter));
            
            double priceValue = subscription.getPriceValue();
            rpcParams.put("p_price", priceValue);
            
            int sessionCount = 0;
            try {
                sessionCount = Integer.parseInt(subscription.getSessions());
            } catch (Exception e) {
                sessionCount = 0;
            }
            rpcParams.put("p_sessions_count", sessionCount);
            rpcParams.put("p_created_by", currentUserId);
            rpcParams.put("p_gym_id", currentGymId);
            
            if (cardCode != null && !cardCode.isEmpty()) {
                rpcParams.put("p_card_code", cardCode);
            }
            
            System.out.println("Adding subscription with user_id: " + currentUserId);
            System.out.println("RPC Params: " + rpcParams.toString());
            
            JSONObject result = callRPC("add_member_subscription", rpcParams);
            
            if (result != null && result.optBoolean("success", false)) {
                int newSubscriptionId = result.optInt("id", -1);
                String returnedCardCode = result.optString("card_code", "");
                
                String memberFullName = getCurrentMemberName();
                String targetName = memberFullName + " - " + subscription.getName();
                
                // ✅ تسجيل عملية الإضافة
                logActivity("ADD_SUBSCRIPTION", "member_subscriptions", newSubscriptionId, targetName);
                
                logIncome(getCurrentMemberId(), subscription.getDbId(), priceValue, subscription.getCurrency());
                
                loadMemberSubscriptions();
                addStage.close();
                InfoDialog.show(primaryStage, "Success", "Subscription added successfully!");
            } else {
                String errorMsg = result != null ? result.optString("message", "Unknown error") : "Failed to add subscription";
                ErrorDialog.show(primaryStage, "Error", errorMsg);
            }
        } catch (Exception e) {
            e.printStackTrace();
            ErrorDialog.show(primaryStage, "Error", "Could not add subscription: " + e.getMessage());
        }
    }
    
    private boolean validateAddSubscription(String subscriptionType, LocalDate startDate) {
        if (subscriptionType == null || subscriptionType.isEmpty()) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select a subscription type.");
            return false;
        }
        if (startDate == null) {
            ErrorDialog.show(primaryStage, "Validation Error", "Please select a start date.");
            return false;
        }
        return true;
    }
    
    private void showSingleSubscriptionSelectionDialog(TextField selectedTypeField) {
        Stage selectionStage = new Stage();
        selectionStage.initStyle(StageStyle.UTILITY);
        selectionStage.setTitle("Select Subscription Type");
        selectionStage.initOwner(primaryStage);
        
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(15));
        root.setStyle("-fx-background-color: white;");
        
        VBox content = new VBox(10);
        
        HBox headerBox = createDialogHeader("Select Subscription Type");
        
        Label instructionLabel = new Label("Choose a subscription type:");
        instructionLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        
        ListView<SelectableSubscription> subscriptionListView = new ListView<>();
        subscriptionListView.setPrefHeight(300);
        subscriptionListView.setPrefWidth(450);
        subscriptionListView.setItems(availableSubscriptions);
        
        subscriptionListView.setCellFactory(lv -> {
            ListCell<SelectableSubscription> cell = new ListCell<SelectableSubscription>() {
                @Override
                protected void updateItem(SelectableSubscription item, boolean empty) {
                    super.updateItem(item, empty);
                    
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item.getName() + " - " + item.getDuration() + " - " + item.getPrice());
                        setTextFill(Color.BLACK);
                        
                        ContextMenu cellContextMenu = new ContextMenu();
                        MenuItem infoItem = new MenuItem("📋 Subscription Information");
                        infoItem.setStyle("-fx-text-fill: " + toRgbString(Color.BLACK) + ";");
                        
                        infoItem.setOnAction(e -> {
                            if (item != null) {
                                showSubscriptionInfo(item);
                            }
                        });
                        
                        cellContextMenu.getItems().add(infoItem);
                        setContextMenu(cellContextMenu);
                    }
                }
            };
            return cell;
        });
        
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));
        
        Button okButton = new Button("Select");
        okButton.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 5;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 30 8 30;" +
            "-fx-font-weight: bold;"
        );
        
        Button cancelButton = new Button("Cancel");
        cancelButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + toRgbString(GRAY_DARK) + ";" +
            "-fx-border-color: " + toRgbString(GRAY_DARK) + ";" +
            "-fx-border-radius: 5;" +
            "-fx-background-radius: 5;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 30 8 30;"
        );
        
        okButton.setOnAction(e -> {
            SelectableSubscription selected = subscriptionListView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                selectedTypeField.setText(selected.getName());
                selectionStage.close();
            } else {
                WarningDialog.show(primaryStage, "No Selection", "Please select a subscription type.");
            }
        });
        
        cancelButton.setOnAction(e -> selectionStage.close());
        
        buttonBox.getChildren().addAll(okButton, cancelButton);
        
        content.getChildren().addAll(headerBox, instructionLabel, subscriptionListView, buttonBox);
        root.setCenter(content);

        Scene scene = new Scene(root, 500, 500);
        
        subscriptionListView.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                SelectableSubscription selected = subscriptionListView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    okButton.fire();
                }
                event.consume();
            }
        });
        
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                if (okButton.isFocused() || event.isControlDown()) {
                    SelectableSubscription selected = subscriptionListView.getSelectionModel().getSelectedItem();
                    if (selected != null) {
                        selectedTypeField.setText(selected.getName());
                        selectionStage.close();
                    } else {
                        WarningDialog.show(primaryStage, "No Selection", "Please select a subscription type.");
                    }
                    event.consume();
                }
            } else if (event.getCode() == KeyCode.ESCAPE) {
                cancelButton.fire();
                event.consume();
            }
        });
        
        subscriptionListView.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal && subscriptionListView.getSelectionModel().getSelectedItem() == null) {
                subscriptionListView.getSelectionModel().selectFirst();
            }
        });
        
        okButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.LEFT || event.getCode() == KeyCode.UP) {
                subscriptionListView.requestFocus();
                event.consume();
            }
        });
        
        cancelButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.RIGHT || event.getCode() == KeyCode.DOWN) {
                subscriptionListView.requestFocus();
                event.consume();
            }
        });
        
        Tooltip.install(okButton, new Tooltip("Select (Enter)"));
        Tooltip.install(cancelButton, new Tooltip("Cancel (ESC)"));
        
        selectionStage.setScene(scene);
        selectionStage.show();
    }
    
    private void showSubscriptionInfo(SelectableSubscription subscription) {
        Stage infoStage = new Stage();
        infoStage.initStyle(StageStyle.UTILITY);
        infoStage.setTitle("Subscription Information");
        infoStage.initOwner(primaryStage);
        
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: white;");
        
        VBox content = new VBox(15);
        content.setAlignment(Pos.TOP_LEFT);
        
        HBox headerBox = createDialogHeader("Subscription Information");
        
        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(20);
        infoGrid.setVgap(10);
        infoGrid.setPadding(new Insets(10, 0, 10, 0));
        
        int row = 0;
        addInfoRow(infoGrid, row++, "Name:", subscription.getName());
        addInfoRow(infoGrid, row++, "Duration:", subscription.getDuration());
        addInfoRow(infoGrid, row++, "Price:", subscription.getPrice());
        addInfoRow(infoGrid, row++, "Sessions:", subscription.getSessions());
        addInfoRow(infoGrid, row++, "Machines:", subscription.getMachines());
        
        Button closeButton = new Button("Close");
        closeButton.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 5;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 30 8 30;" +
            "-fx-font-weight: bold;"
        );
        closeButton.setOnAction(e -> infoStage.close());
        
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().add(closeButton);
        
        content.getChildren().addAll(headerBox, infoGrid, buttonBox);
        root.setCenter(content);
        
        Scene scene = new Scene(root, 450, 350);
        infoStage.setScene(scene);
        infoStage.show();
    }

    private void openFreezeDialog(Subscription subscription) {
        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Freeze",
            "Are you sure you want to freeze this subscription?\n\n" +
            "Subscription: " + subscription.getName() + "\n" +
            "The subscription will be frozen from today (" + LocalDate.now().format(dateFormatter) + ").\n" +
            "When you unfreeze it later, the end date will be extended automatically."
        );
        
        if (confirmed) {
            freezeSubscriptionInDatabase(subscription);
        }
    }
    
    // ✅ دالة التجميد (مع تسجيل في السجل)
    private void freezeSubscriptionInDatabase(Subscription subscription) {
        try {
            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_subscription_id", subscription.getDbId());
            
            System.out.println("Calling freeze_subscription with params: " + rpcParams.toString());
            JSONObject result = callRPC("freeze_subscription", rpcParams);
            
            if (result != null && result.optBoolean("success", false)) {
                String memberFullName = getCurrentMemberName();
                String targetName = memberFullName + " - " + subscription.getName();
                
                // ✅ تسجيل عملية التجميد
                logActivity("FREEZE_SUBSCRIPTION", "member_subscriptions", subscription.getDbId(), targetName);
                
                loadMemberSubscriptions();
                InfoDialog.show(primaryStage, "Success", 
                    "Subscription frozen successfully from today!\n" +
                    "You can unfreeze it anytime.");
            } else {
                String errorMsg = result != null ? result.optString("message", "Unknown error") : "Failed to freeze subscription";
                System.out.println("Freeze failed: " + errorMsg);
                ErrorDialog.show(primaryStage, "Error", errorMsg);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Exception in freezeSubscriptionInDatabase: " + e.getMessage());
            ErrorDialog.show(primaryStage, "Error", "Could not freeze subscription: " + e.getMessage());
        }
    }

    // ✅ دالة إلغاء التجميد (مع تسجيل في السجل)
    private void unfreezeSubscription(Subscription subscription) {
        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Unfreeze",
            "Are you sure you want to unfreeze this subscription?\n\n" +
            "Subscription: " + subscription.getName() + "\n" +
            "Frozen since: " + subscription.getFreezeStartDate()
        );
        
        if (confirmed) {
            try {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_subscription_id", subscription.getDbId());
                
                JSONObject result = callRPC("unfreeze_subscription", rpcParams);
                
                if (result != null && result.optBoolean("success", false)) {
                    int freezeDays = result.optInt("freeze_days", 0);
                    
                    String memberFullName = getCurrentMemberName();
                    String targetName = memberFullName + " - " + subscription.getName();
                    
                    // ✅ تسجيل عملية إلغاء التجميد
                    logActivity("UNFREEZE_SUBSCRIPTION", "member_subscriptions", subscription.getDbId(), targetName);
                    
                    loadMemberSubscriptions();
                    InfoDialog.show(primaryStage, "Success", 
                        "Subscription unfrozen successfully!\n" +
                        "End date extended by " + freezeDays + " days.");
                } else {
                    String errorMsg = result != null ? result.optString("message", "Unknown error") : "Failed to unfreeze subscription";
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            } catch (Exception e) {
                e.printStackTrace();
                ErrorDialog.show(primaryStage, "Error", "Could not unfreeze subscription: " + e.getMessage());
            }
        }
    }

    private void showSubscriptionDetails(Subscription subscription) {
        Stage detailsStage = new Stage();
        detailsStage.initStyle(StageStyle.UTILITY);
        detailsStage.setTitle("Subscription Details");
        detailsStage.initOwner(primaryStage);
        
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: white;");
        
        VBox content = new VBox(15);
        content.setAlignment(Pos.TOP_LEFT);
        
        HBox headerBox = createDialogHeader("Subscription Details");
        
        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(20);
        infoGrid.setVgap(10);
        infoGrid.setPadding(new Insets(10, 0, 10, 0));
        
        int row = 0;
        
        addInfoRow(infoGrid, row++, "Name:", subscription.getName());
        addInfoRow(infoGrid, row++, "Start Date:", subscription.getStartDate());
        addInfoRow(infoGrid, row++, "End Date:", subscription.getEndDate());
        addInfoRow(infoGrid, row++, "Status:", subscription.getStatus());
        addInfoRow(infoGrid, row++, "Duration:", subscription.getDuration());
        addInfoRow(infoGrid, row++, "Price:", subscription.getPrice());
        addInfoRow(infoGrid, row++, "Sessions:", subscription.getSessionsDisplay());
        addInfoRow(infoGrid, row++, "Machines:", subscription.getMachines());
        
        if (!subscription.getMemberName().isEmpty()) {
            addInfoRow(infoGrid, row++, "Member:", subscription.getMemberName());
            addInfoRow(infoGrid, row++, "Member ID:", subscription.getMemberId());
        }
        
        if (!subscription.getFreezeStartDate().isEmpty()) {
            addInfoRow(infoGrid, row++, "Frozen Since:", subscription.getFreezeStartDate());
            if (!subscription.getOriginalEndDate().isEmpty()) {
                addInfoRow(infoGrid, row++, "Original End Date:", subscription.getOriginalEndDate());
            }
        }
        
        try {
            if (!subscription.getEndDate().isEmpty() && !subscription.getStatus().startsWith("Frozen")) {
                LocalDate endDate = LocalDate.parse(subscription.getEndDate(), dateFormatter);
                LocalDate today = LocalDate.now();
                long daysLeft = ChronoUnit.DAYS.between(today, endDate);
                
                Label daysLeftLabel = new Label("Days Remaining: " + daysLeft);
                daysLeftLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
                
                if (daysLeft < 0) {
                    daysLeftLabel.setTextFill(GRAY_DARK);
                    daysLeftLabel.setText("Expired " + Math.abs(daysLeft) + " days ago");
                } else if (daysLeft < 7) {
                    daysLeftLabel.setTextFill(ORANGE_WARNING);
                    daysLeftLabel.setText("⚠️ " + daysLeft + " days remaining (expiring soon)");
                } else {
                    daysLeftLabel.setTextFill(GREEN_SUCCESS);
                    daysLeftLabel.setText("✓ " + daysLeft + " days remaining");
                }
                
                infoGrid.add(daysLeftLabel, 0, row, 2, 1);
            }
        } catch (Exception e) {
            // Ignore
        }
        
        Button closeButton = new Button("Close");
        closeButton.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 5;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 30 8 30;" +
            "-fx-font-weight: bold;"
        );
        closeButton.setOnAction(e -> detailsStage.close());
        
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().add(closeButton);
        
        content.getChildren().addAll(headerBox, infoGrid, buttonBox);
        root.setCenter(content);
        
        Scene scene = new Scene(root, 550, 600);
        
        detailsStage.setScene(scene);
        detailsStage.show();
    }

    private void addInfoRow(GridPane grid, int row, String label, String value) {
        Label labelField = new Label(label);
        labelField.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        labelField.setTextFill(GRAY_DARK);
        
        Label valueField = new Label(value);
        valueField.setFont(Font.font("Segoe UI", 12));
        valueField.setTextFill(Color.BLACK);
        
        grid.add(labelField, 0, row);
        grid.add(valueField, 1, row);
    }

    // ✅ دالة التجديد (مع تسجيل في السجل)
    private void renewSubscription(Subscription subscription) {
        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Renewal",
            "Are you sure you want to renew this subscription?\n\n" +
            "Subscription: " + subscription.getName() + "\n" +
            "Start date will be set to today, and end date will be extended by the subscription duration."
        );
        
        if (confirmed) {
            try {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_subscription_id", subscription.getDbId());
                rpcParams.put("p_months", 1);
                
                JSONObject result = callRPC("renew_subscription", rpcParams);
                
                if (result != null && result.optBoolean("success", false)) {
                    String memberFullName = getCurrentMemberName();
                    String targetName = memberFullName + " - " + subscription.getName();
                    
                    // ✅ تسجيل عملية التجديد
                    logActivity("RENEW_SUBSCRIPTION", "member_subscriptions", subscription.getDbId(), targetName);
                    
                    loadMemberSubscriptions();
                    InfoDialog.show(primaryStage, "Success", "Subscription renewed successfully!");
                    
                    if (tableView != null) {
                        tableView.refresh();
                    }
                } else {
                    String errorMsg = result != null ? result.optString("message", "Unknown error") : "Failed to renew subscription";
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            } catch (Exception e) {
                e.printStackTrace();
                ErrorDialog.show(primaryStage, "Error", "Could not renew subscription: " + e.getMessage());
            }
        }
    }
    
    // ✅ دالة الحذف (مع تسجيل في السجل)
    private void deleteSubscription(Subscription subscription) {
        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Delete",
            "Are you sure you want to delete this subscription?\n\n" +
            "Subscription: " + subscription.getName() + "\n" +
            "This action cannot be undone."
        );
        
        if (confirmed) {
            try {
                String memberFullName = getCurrentMemberName();
                String targetName = memberFullName + " - " + subscription.getName();
                
                // ✅ تسجيل عملية الحذف أولاً
                logActivity("DELETE_SUBSCRIPTION", "member_subscriptions", subscription.getDbId(), targetName);
                
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_subscription_id", subscription.getDbId());
                
                JSONObject result = callRPC("delete_member_subscription", rpcParams);
                
                if (result != null && result.optBoolean("success", false)) {
                    loadMemberSubscriptions();
                    InfoDialog.show(primaryStage, "Success", "Subscription deleted successfully!");
                    
                    if (tableView != null) {
                        tableView.refresh();
                    }
                } else {
                    String errorMsg = result != null ? result.optString("message", "Unknown error") : "Failed to delete subscription";
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            } catch (Exception e) {
                e.printStackTrace();
                ErrorDialog.show(primaryStage, "Error", "Could not delete subscription: " + e.getMessage());
            }
        }
    }
    
    // ✅ دالة تسجيل الحضور (بدون تسجيل في السجل)
    private void markAttendance(Subscription subscription) {
        // التحقق من أن الاشتراك نشط
        if (!subscription.getStatus().equals("Active")) {
            ErrorDialog.show(primaryStage, "Error", "Cannot mark attendance: Subscription is " + subscription.getStatus());
            return;
        }

        // التحقق من وجود جلسات متبقية
        int remaining = subscription.getSessionTotal() - subscription.getSessionUsed();
        if (remaining <= 0 && subscription.getSessionTotal() > 0) {
            ErrorDialog.show(primaryStage, "Error", "No sessions remaining for this subscription");
            return;
        }

        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Attendance",
            "Are you sure you want to mark attendance for this subscription?\n\n" +
            "Member: " + subscription.getMemberName() + "\n" +
            "Subscription: " + subscription.getName() + "\n" +
            "Sessions: " + subscription.getSessionUsed() + "/" + subscription.getSessionTotal() + "\n" +
            "Remaining: " + remaining
        );

        if (confirmed) {
            try {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_subscription_id", subscription.getDbId());
                
                // استدعاء RPC لتسجيل الحضور (هذا يخصم حصة واحدة)
                JSONObject result = callRPC("mark_attendance", rpcParams);
                
                if (result != null && result.optBoolean("success", false)) {
                    int newSessionUsed = result.optInt("session_used", subscription.getSessionUsed() + 1);
                    
                    // ❌ لا يتم تسجيل الحضور في سجل العمليات - فقط يتم تحديث قاعدة البيانات
                    
                    // تحديث البيانات
                    loadMemberSubscriptions();
                    
                    InfoDialog.show(primaryStage, "Success", 
                        "Attendance marked successfully!\n" +
                        "Sessions used: " + newSessionUsed + "/" + subscription.getSessionTotal());
                } else {
                    String errorMsg = result != null ? result.optString("message", "Unknown error") : "Failed to mark attendance";
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            } catch (Exception e) {
                e.printStackTrace();
                ErrorDialog.show(primaryStage, "Error", "Could not mark attendance: " + e.getMessage());
            }
        }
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