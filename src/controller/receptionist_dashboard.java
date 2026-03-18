// ==================== ملف: controller/receptionist_dashboard.java (الكود الكامل المتوافق مع BaseDashboard) ====================
package controller;

import controller.add_person.add_member;
import controller.dialogs.*;
import controller.manage_group_classes;

import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.text.Text;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.paint.Color;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Glow;
import javafx.scene.effect.InnerShadow;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.HPos;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.util.Duration;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class receptionist_dashboard extends BaseDashboard {

    // ==================== ثوابت الاتصال ====================
    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    private static final String SUPABASE_WEBSOCKET_URL = "wss://kbtxuiuxlkmqfrzybbma.supabase.co/realtime/v1";

    // ==================== WebSocket ====================
    private SupabaseWebSocketClient webSocketClient;
    private boolean isWebSocketConnected = false;
    private ScheduledExecutorService webSocketReconnectScheduler;
    private ScheduledExecutorService connectionChecker;
    
    // ✅ متغير لتتبع الجدول الحالي المعروض
    private String currentView = "attendance";
    
    // ==================== Observable Lists ====================
    private ObservableList<Member> members = FXCollections.observableArrayList();
    private FilteredList<Member> filteredMembers;
    private TableView<Member> membersTable;
    
    private ObservableList<GymSubscription> subscriptions = FXCollections.observableArrayList();
    private FilteredList<GymSubscription> filteredSubscriptions;
    private TableView<GymSubscription> subscriptionsTable;
    
    private ObservableList<Equipment> equipments = FXCollections.observableArrayList();
    private FilteredList<Equipment> filteredEquipments;
    private TableView<Equipment> equipmentsTable;
    
    private ObservableList<GroupClass> groupClasses = FXCollections.observableArrayList();
    private FilteredList<GroupClass> filteredGroupClasses;
    private TableView<GroupClass> groupClassesTable;
    
    private ObservableList<Report> reports = FXCollections.observableArrayList();
    private FilteredList<Report> filteredReports;
    private TableView<Report> reportsTable;
    
    private ObservableList<MemberAttendance> attendances = FXCollections.observableArrayList();
    private FilteredList<MemberAttendance> filteredAttendances;
    private TableView<MemberAttendance> attendanceTable;
    
    private Map<String, Member> memberMap = new HashMap<>();

    // ========== Inner Data Classes ==========

    public static class Member {
        private int id; 
        private String fullName;
        private LocalDate birthDate; 
        private String phone; 
        private String guardianPhone; 
        private String email;
        private Timestamp updatedAt;
        
        public Member(int id, String fullName, LocalDate birthDate, String phone, String guardianPhone, String email, Timestamp updatedAt) {
            this.id = id; 
            this.fullName = fullName; 
            this.birthDate = birthDate;
            this.phone = phone; 
            this.guardianPhone = guardianPhone; 
            this.email = email;
            this.updatedAt = updatedAt;
        }
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public String getFirstName() { 
            String[] parts = fullName.split(" ");
            return parts.length > 0 ? parts[0] : "";
        }
        public String getLastName() { 
            String[] parts = fullName.split(" ");
            if (parts.length > 1) {
                StringBuilder lastName = new StringBuilder();
                for (int i = 1; i < parts.length; i++) {
                    if (i > 1) lastName.append(" ");
                    lastName.append(parts[i]);
                }
                return lastName.toString();
            }
            return "";
        }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getGuardianPhone() { return guardianPhone; }
        public String getEmail() { return email; }
        public Timestamp getUpdatedAt() { return updatedAt; }
    }

    public static class GymSubscription {
        private int id; 
        private String name; 
        private String duration; 
        private String price; 
        private String sessions;
        private String currency;
        
        public GymSubscription(int id, String name, String duration, double price, String sessions, String currency) {
            this.id = id; 
            this.name = name; 
            this.duration = duration; 
            this.price = price + " " + currency; 
            this.sessions = sessions;
            this.currency = currency;
        }
        public int getId() { return id; }
        public String getName() { return name; }
        public String getDuration() { return duration; }
        public String getPrice() { return price; }
        public String getSessions() { return sessions; }
    }

    public static class Equipment {
        private int id; 
        private String name; 
        private String status;
        public Equipment(int id, String name, String status) {
            this.id = id; 
            this.name = name; 
            this.status = status;
        }
        public int getId() { return id; }
        public String getName() { return name; }
        public String getStatus() { return status; }
    }

    public static class GroupClass {
        private int id; 
        private String className; 
        private String trainerName; 
        private String specialty;
        private String price; 
        private String days; 
        private String time;
        private String currency;
        
        public GroupClass(int id, String className, String trainerName, String specialty, 
                         double price, String days, String time, String currency) {
            this.id = id; 
            this.className = className; 
            this.trainerName = trainerName; 
            this.specialty = specialty;
            this.price = price + " " + currency; 
            this.days = days; 
            this.time = time;
            this.currency = currency;
        }
        public int getId() { return id; }
        public String getClassName() { return className; }
        public String getTrainerName() { return trainerName; }
        public String getSpecialty() { return specialty; }
        public String getPrice() { return price; }
        public String getDays() { return days; }
        public String getTime() { return time; }
    }

    public static class Report {
        private int id; 
        private LocalDate date; 
        private String subject; 
        private String description;
        private String reporterName;
        private int reporterId;
        private boolean isRead;
        
        public Report(int id, LocalDate date, String subject, String description, String reporterName, int reporterId, boolean isRead) {
            this.id = id; 
            this.date = date; 
            this.subject = subject; 
            this.description = description;
            this.reporterName = reporterName;
            this.reporterId = reporterId;
            this.isRead = isRead;
        }
        public int getId() { return id; }
        public LocalDate getDate() { return date; }
        public String getSubject() { return subject; }
        public String getDescription() { return description; }
        public String getReporterName() { return reporterName; }
        public int getReporterId() { return reporterId; }
        public boolean isRead() { return isRead; }
    }

    public static class MemberAttendance {
        private int id; 
        private String name; 
        private String entryTime; 
        private String exitTime; 
        private boolean stillPresent;
        private LocalDate date;
        
        public MemberAttendance(int id, String name, String entryTime, String exitTime, boolean stillPresent, LocalDate date) {
            this.id = id; 
            this.name = name; 
            this.entryTime = entryTime; 
            this.exitTime = exitTime; 
            this.stillPresent = stillPresent;
            this.date = date;
        }
        public int getId() { return id; }
        public String getName() { return name; }
        public String getEntryTime() { return entryTime; }
        public String getExitTime() { return exitTime; }
        public boolean isStillPresent() { return stillPresent; }
        public LocalDate getDate() { return date; }
    }

    // ========== WebSocket Client Class ==========
    
    private class SupabaseWebSocketClient extends WebSocketClient {
        
        public SupabaseWebSocketClient(URI serverUri) {
            super(serverUri);
        }
        
        @Override
        public void onOpen(ServerHandshake handshakedata) {
            System.out.println("✅ WebSocket connected to Supabase");
            isWebSocketConnected = true;
            
            JSONObject authMsg = new JSONObject();
            authMsg.put("topic", "phoenix");
            authMsg.put("event", "phx_join");
            authMsg.put("payload", new JSONObject());
            authMsg.put("ref", "0");
            send(authMsg.toString());
            
            new Thread(() -> {
                try {
                    Thread.sleep(1000);
                    subscribeToAllTables();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();
        }
        
        private void subscribeToAllTables() {
            String[] tables = {
                "subscribers", "employees", "users", "group_sessions", "machines", 
                "subscriptions", "activity_logs", "member_subscription", "member_group_sessions",
                "persons",
                "attendance",
                "payments",
                "reports"
            };
            
            for (String table : tables) {
                subscribeToTable(table);
            }
        }
        
        private void subscribeToTable(String table) {
            JSONObject subscribeMsg = new JSONObject();
            subscribeMsg.put("topic", "realtime:public:" + table);
            subscribeMsg.put("event", "phx_join");
            
            JSONObject payload = new JSONObject();
            JSONObject config = new JSONObject();
            
            JSONArray postgresChanges = new JSONArray();
            JSONObject changeConfig = new JSONObject();
            changeConfig.put("event", "*");
            changeConfig.put("schema", "public");
            changeConfig.put("table", table);
            postgresChanges.put(changeConfig);
            
            config.put("postgres_changes", postgresChanges);
            payload.put("config", config);
            subscribeMsg.put("payload", payload);
            
            String ref = String.valueOf(System.currentTimeMillis() % 1000);
            subscribeMsg.put("ref", ref);
            
            send(subscribeMsg.toString());
            System.out.println("📡 Subscribing to table: " + table + " with ref: " + ref);
        }
        
        @Override
        public void onMessage(String message) {
            System.out.println("📨 WebSocket message received: " + message);
            
            try {
                JSONObject json = new JSONObject(message);
                
                if (json.has("event")) {
                    String event = json.getString("event");
                    System.out.println("   Event type: " + event);
                    
                    if ("postgres_changes".equals(event)) {
                        JSONObject payload = json.optJSONObject("payload");
                        if (payload != null) {
                            JSONObject data = payload.optJSONObject("data");
                            if (data != null) {
                                String table = data.optString("table", "");
                                String type = data.optString("type", "");
                                System.out.println("   ✅ Table: " + table + ", Change type: " + type);
                                
                                JSONObject record = data.optJSONObject("record");
                                JSONObject oldRecord = data.optJSONObject("old_record");
                                
                                if ("activity_logs".equals(table)) {
                                    // المستقبل لا يحتاج تحديث سجل العمليات
                                    return;
                                }
                                
                                try { Thread.sleep(300); } catch (InterruptedException e) {}
                                
                                javafx.application.Platform.runLater(() -> {
                                    handleRealtimeUpdate(table, type, record, oldRecord);
                                });
                            }
                        }
                    }
                    else if ("phx_reply".equals(event)) {
                        JSONObject payload = json.optJSONObject("payload");
                        if (payload != null && "ok".equals(payload.optString("status"))) {
                            System.out.println("✅ Successfully subscribed to " + json.optString("topic"));
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Error processing WebSocket message: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        @Override
        public void onClose(int code, String reason, boolean remote) {
            System.out.println("❌ WebSocket closed: " + reason + " (code: " + code + ")");
            isWebSocketConnected = false;
            
            if (webSocketReconnectScheduler == null || webSocketReconnectScheduler.isShutdown()) {
                webSocketReconnectScheduler = Executors.newSingleThreadScheduledExecutor();
                webSocketReconnectScheduler.schedule(() -> {
                    System.out.println("🔄 Attempting to reconnect WebSocket...");
                    try {
                        String wsUrl = SUPABASE_WEBSOCKET_URL + "/websocket?apikey=" + SUPABASE_KEY + "&vsn=1.0.0";
                        webSocketClient = new SupabaseWebSocketClient(new URI(wsUrl));
                        webSocketClient.connect();
                    } catch (URISyntaxException e) {
                        e.printStackTrace();
                    }
                }, 3, TimeUnit.SECONDS);
            }
        }
        
        @Override
        public void onError(Exception ex) {
            System.err.println("❌ WebSocket error: " + ex.getMessage());
        }
    }

    // ========== دوال معالجة التحديث التلقائي ==========
    
    private void handleRealtimeUpdate(String table, String changeType, JSONObject record, JSONObject oldRecord) {
        System.out.println("🔄 Handling real-time update - Table: " + table + ", Type: " + changeType);
        
        switch (table) {
            case "subscribers":
            case "persons":
                System.out.println("📢 تحديث في جدول المشتركين");
                refreshMembers();
                break;
                
            case "group_sessions":
                System.out.println("📢 تحديث في جدول الحصص الجماعية");
                refreshGroupClasses();
                break;
                
            case "machines":
                System.out.println("📢 تحديث في جدول الأجهزة");
                refreshEquipments();
                break;
                
            case "subscriptions":
                System.out.println("📢 تحديث في جدول الاشتراكات");
                refreshSubscriptions();
                break;
                
            case "attendance":
                System.out.println("📢 تحديث في جدول الحضور");
                refreshAttendance();
                break;
                
            case "reports":
                System.out.println("📢 تحديث في جدول التقارير");
                refreshReports();
                break;
                
            default:
                System.out.println("⚠️ Unhandled table for real-time update: " + table);
        }
    }
    
    // ========== دوال التحديث لكل جدول ==========
    
    private void refreshMembers() {
        System.out.println("🔄 Refreshing members table...");
        loadSubscribersAsync();
        if ("members".equals(currentView) && membersTable != null) {
            membersTable.refresh();
        }
    }
    
    private void refreshSubscriptions() {
        System.out.println("🔄 Refreshing subscriptions table...");
        loadSubscriptionsAsync();
        if ("subscriptions".equals(currentView) && subscriptionsTable != null) {
            subscriptionsTable.refresh();
        }
    }
    
    private void refreshGroupClasses() {
        System.out.println("🔄 Refreshing group classes table...");
        loadGroupClassesAsync();
        if ("groupClasses".equals(currentView) && groupClassesTable != null) {
            groupClassesTable.refresh();
        }
    }
    
    private void refreshEquipments() {
        System.out.println("🔄 Refreshing equipments table...");
        loadMachinesAsync();
        if ("equipments".equals(currentView) && equipmentsTable != null) {
            equipmentsTable.refresh();
        }
    }
    
    private void refreshAttendance() {
        System.out.println("🔄 Refreshing attendance table...");
        loadAttendanceAsync();
        if ("attendance".equals(currentView) && attendanceTable != null) {
            attendanceTable.refresh();
        }
    }
    
    private void refreshReports() {
        System.out.println("🔄 Refreshing reports table...");
        loadReportsAsync();
        if ("reports".equals(currentView) && reportsTable != null) {
            reportsTable.refresh();
        }
    }

    // ========== دوال RPC للتفاصيل الكاملة ==========
    
    protected JSONObject getCompleteMemberDetails(int subscriberId) throws Exception {
        JSONObject params = new JSONObject();
        params.put("p_subscriber_id", subscriberId);
        return callRPC("get_complete_member_details", params);
    }
    
    protected JSONObject getCompleteSubscriptionDetails(int subscriptionId) throws Exception {
        JSONObject params = new JSONObject();
        params.put("p_subscription_id", subscriptionId);
        return callRPC("get_complete_subscription_details", params);
    }
    
    protected JSONObject getCompleteGroupSessionDetails(int sessionId) throws Exception {
        JSONObject params = new JSONObject();
        params.put("p_session_id", sessionId);
        return callRPC("get_complete_group_session_details", params);
    }
    
    protected JSONObject getCompleteEquipmentDetails(int machineId) throws Exception {
        JSONObject params = new JSONObject();
        params.put("p_machine_id", machineId);
        return callRPC("get_complete_equipment_details", params);
    }
    
    protected JSONObject getCompleteTrainerDetails(int employeeId) throws Exception {
        JSONObject params = new JSONObject();
        params.put("p_employee_id", employeeId);
        return callRPC("get_complete_trainer_details", params);
    }
    
    protected JSONObject getCompleteUserDetails(int userId) throws Exception {
        JSONObject params = new JSONObject();
        params.put("p_user_id", userId);
        return callRPC("get_complete_user_details", params);
    }

    // ========== Receptionist Dashboard Specific Methods ==========

    @Override
    protected String getDashboardTitle() {
        return "Receptionist Dashboard";
    }

    @Override
    protected String getUserRole() {
        return "Receptionist";
    }

    @Override
    protected void refreshCurrentView() {
        // تم إزالة زر التحديث اليدوي - يعتمد على التحديث التلقائي
    }

    @Override
    protected VBox createSidebar() {
        VBox sidebar = new VBox(10);
        sidebar.setPadding(new Insets(20, 15, 20, 15));
        sidebar.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 15;" +
            "-fx-border-color: rgba(255, 107, 53, 0.1);" +
            "-fx-border-radius: 15;" +
            "-fx-border-width: 1;"
        );

        Text menuTitle = new Text("Menu");
        menuTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        menuTitle.setFill(ORANGE_PRIMARY);
        
        Separator separator1 = new Separator();
        separator1.setStyle("-fx-background-color: rgba(255, 107, 53, 0.2);");

        VBox menuItems = new VBox(5);
        menuItems.setPadding(new Insets(10, 0, 10, 0));

        Label accessControlItem = createMenuItem("Access Control", "accessControl", createAccessControlIcon());
        accessControlItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(accessControlItem);
            showAccessControl();
        });
        
        Label attendanceItem = createMenuItem("Attendance", "attendance", createIconFromText("📋"));
        attendanceItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(attendanceItem);
            showAttendanceTable();
        });
        
        Label membersItem = createMenuItem("Members", "members", createIconFromText("👥"));
        membersItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(membersItem);
            showMembersTable();
        });
        
        Label subscriptionsItem = createMenuItem("Subscriptions", "subscriptions", createIconFromText("📋"));
        subscriptionsItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(subscriptionsItem);
            showSubscriptionsTable();
        });
        
        Label groupClassesItem = createMenuItem("Group Classes", "groupClasses", createIconFromText("👥"));
        groupClassesItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(groupClassesItem);
            showGroupClassesTable();
        });
        
        Label equipmentsItem = createMenuItem("Equipment", "equipments", createIconFromText("🏋️"));
        equipmentsItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(equipmentsItem);
            showEquipmentsTable();
        });

        Label writeReportItem = createMenuItem("Write Report", "writeReport", createIconFromText("📝"));
        writeReportItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(writeReportItem);
            showWriteReportForm();
        });
        
        Label reportsLogItem = createMenuItem("Reports Log", "reportsLog", createIconFromText("📋"));
        reportsLogItem.setOnMouseClicked(e -> {
            if (!isDataLoaded) {
                showInfoDialog("Loading", "Data is still loading, please wait...");
                return;
            }
            selectMenuItem(reportsLogItem);
            showReportsLog();
        });

        menuItems.getChildren().addAll(
            accessControlItem, attendanceItem, membersItem, 
            subscriptionsItem, groupClassesItem, equipmentsItem, 
            writeReportItem, reportsLogItem
        );

        sidebar.getChildren().addAll(menuTitle, separator1, menuItems);
        return sidebar;
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle("GYM POWER PRO - " + getDashboardTitle());
        primaryStage.setOnCloseRequest(this::handleWindowClose);

        BorderPane root = createRoot();
        HBox topBar = createHeader();
        root.setTop(topBar);

        HBox mainContainer = createMainContainer();
        root.setCenter(mainContainer);

        Scene scene = new Scene(root);
        setupKeyboardShortcuts(scene);
        
        primaryStage.setScene(scene);
        primaryStage.setWidth(1300);
        primaryStage.setHeight(750);
        primaryStage.show();

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), root);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();
        
        loadAllDataAsync();
        
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                javafx.application.Platform.runLater(() -> {
                    setupWebSocketConnection();
                    startConnectionChecker();
                });
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void handleWindowClose(javafx.stage.WindowEvent event) {
        event.consume();
        showConfirmDialog("Exit", "Are you sure you want to exit?", () -> {
            if (webSocketClient != null && webSocketClient.isOpen()) {
                webSocketClient.close();
            }
            if (webSocketReconnectScheduler != null) {
                webSocketReconnectScheduler.shutdown();
            }
            if (connectionChecker != null) {
                connectionChecker.shutdown();
            }
            primaryStage.close();
        });
    }

    @Override
    protected void loadAllDataAsync() {
        showLoadingOverlay("Loading dashboard data...");
        
        Task<Void> loadDataTask = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                updateMessage("Loading members...");
                loadSubscribersAsync();
                
                updateMessage("Loading machines...");
                loadMachinesAsync();
                
                updateMessage("Loading subscriptions...");
                loadSubscriptionsAsync();
                
                updateMessage("Loading group classes...");
                loadGroupClassesAsync();
                
                updateMessage("Loading reports...");
                loadReportsAsync();
                
                updateMessage("Loading attendance...");
                loadAttendanceAsync();
                
                return null;
            }
        };
        
        loadDataTask.messageProperty().addListener((obs, oldMsg, newMsg) -> {
            if (loadingLabel != null) {
                loadingLabel.setText(newMsg);
            }
        });
        
        loadDataTask.setOnSucceeded(e -> {
            isDataLoaded = true;
            hideLoadingOverlay();
            selectMenuItem((Label) sidebar.lookup("#accessControl"));
            showAccessControl();
        });
        
        loadDataTask.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = loadDataTask.getException();
            showErrorDialog("Database Error", "Could not load data: " + ex.getMessage());
        });
        
        new Thread(loadDataTask, "LoadAllDataTask").start();
    }

    // ========== WebSocket Methods ==========

    private void setupWebSocketConnection() {
        try {
            String wsUrl = SUPABASE_WEBSOCKET_URL + "/websocket?apikey=" + SUPABASE_KEY + "&vsn=1.0.0";
            webSocketClient = new SupabaseWebSocketClient(new URI(wsUrl));
            webSocketClient.connect();
            System.out.println("WebSocket connection initiated to: " + wsUrl);
        } catch (URISyntaxException e) {
            System.err.println("WebSocket URI error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void startConnectionChecker() {
        connectionChecker = Executors.newSingleThreadScheduledExecutor();
        connectionChecker.scheduleAtFixedRate(() -> {
            if (!isWebSocketConnected) {
                javafx.application.Platform.runLater(() -> {
                    checkWebSocketConnection();
                });
            }
        }, 0, 30, TimeUnit.SECONDS);
    }

    private void checkWebSocketConnection() {
        if (webSocketClient == null || !webSocketClient.isOpen()) {
            System.out.println("WebSocket not connected, attempting to reconnect...");
            setupWebSocketConnection();
        }
    }

    // ========== RPC Methods ==========

    @Override
    protected JSONObject callRPC(String functionName, JSONObject params) throws Exception {
        return super.callRPC(functionName, params);
    }

    protected JSONArray callRPCArray(String functionName, JSONObject params) throws Exception {
        String url = SUPABASE_URL + "/rest/v1/rpc/" + functionName;
        System.out.println("Calling RPC (array): " + functionName + " with params: " + params);
        
        HttpURLConnection conn = (HttpURLConnection) new java.net.URL(url).openConnection();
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

    @Override
    protected JSONObject executeInsert(String table, JSONObject data) throws Exception {
        return super.executeInsert(table, data);
    }

    // ========== دوال تحميل البيانات باستخدام RPC ==========

    private void loadSubscribersAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_subscribers_with_details", params);
                
                List<Member> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String fullName = row.optString("full_name", "");
                    String birthDateStr = row.optString("birth_date", null);
                    LocalDate birthDate = null;
                    if (birthDateStr != null && !birthDateStr.equals("null") && !birthDateStr.isEmpty()) {
                        birthDate = LocalDate.parse(birthDateStr);
                    }
                    String phone = row.optString("phone", "");
                    String guardianPhone = row.optString("parent_phone", "");
                    String email = row.optString("email", "");
                    
                    tempList.add(new Member(id, fullName, birthDate, phone, guardianPhone, email, null));
                }
                
                javafx.application.Platform.runLater(() -> {
                    members.setAll(tempList);
                    filteredMembers = new FilteredList<>(members, p -> true);
                    buildMemberMap();
                    System.out.println("✅ Loaded " + members.size() + " members successfully");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading subscribers: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadSubscribersTask").start();
    }

    private void loadMachinesAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_machines_by_gym", params);
                
                List<Equipment> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String name = row.optString("name", "");
                    String status = row.optString("status", "working");
                    
                    tempList.add(new Equipment(id, name, status));
                }
                
                javafx.application.Platform.runLater(() -> {
                    equipments.setAll(tempList);
                    filteredEquipments = new FilteredList<>(equipments, p -> true);
                    System.out.println("✅ Loaded " + equipments.size() + " machines");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading machines: " + ex.getMessage());
        });
        
        new Thread(task, "LoadMachinesTask").start();
    }

    private void loadSubscriptionsAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_subscriptions_with_details", params);
                
                List<GymSubscription> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String name = row.optString("name", "");
                    
                    int durationDays = 0;
                    if (row.has("duration") && !row.isNull("duration")) {
                        Object durObj = row.get("duration");
                        if (durObj instanceof Integer) {
                            durationDays = (Integer) durObj;
                        } else if (durObj instanceof String) {
                            try {
                                String durStr = (String) durObj;
                                String[] parts = durStr.split(" ");
                                if (parts.length > 0) {
                                    durationDays = Integer.parseInt(parts[0]);
                                }
                            } catch (NumberFormatException e) {
                                durationDays = 0;
                            }
                        }
                    }
                    
                    double price = row.getDouble("price");
                    String currency = row.optString("currency", "DZD");
                    int sessionCount = row.optInt("session_count", 0);
                    
                    String durationStr = formatDuration(durationDays);
                    String sessionsStr = sessionCount > 0 ? String.valueOf(sessionCount) : "Unlimited";
                    
                    tempList.add(new GymSubscription(id, name, durationStr, price, sessionsStr, currency));
                }
                
                javafx.application.Platform.runLater(() -> {
                    subscriptions.setAll(tempList);
                    filteredSubscriptions = new FilteredList<>(subscriptions, p -> true);
                    System.out.println("✅ Loaded " + subscriptions.size() + " subscriptions");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading subscriptions: " + ex.getMessage());
        });
        
        new Thread(task, "LoadSubscriptionsTask").start();
    }

    private void loadGroupClassesAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_group_sessions_with_trainers", params);
                
                List<GroupClass> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String className = row.optString("name", "");
                    String trainerName = row.optString("trainer_name", "Unknown");
                    String specialty = row.optString("specialty", "");
                    double price = row.getDouble("price");
                    String currency = row.optString("currency", "DZD");
                    
                    String days = "";
                    if (row.has("days") && !row.isNull("days")) {
                        try {
                            JSONArray daysArray = row.getJSONArray("days");
                            List<String> dayList = new ArrayList<>();
                            for (int j = 0; j < daysArray.length(); j++) {
                                dayList.add(daysArray.getString(j));
                            }
                            days = String.join(", ", dayList);
                        } catch (Exception e) {
                            days = row.optString("days", "");
                        }
                    }
                    
                    String timeRange = row.optString("time_range", "");
                    
                    tempList.add(new GroupClass(id, className, trainerName, specialty, price, days, timeRange, currency));
                }
                
                javafx.application.Platform.runLater(() -> {
                    groupClasses.setAll(tempList);
                    filteredGroupClasses = new FilteredList<>(groupClasses, p -> true);
                    System.out.println("✅ Loaded " + groupClasses.size() + " group classes");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading group classes: " + ex.getMessage());
        });
        
        new Thread(task, "LoadGroupClassesTask").start();
    }

    private void loadReportsAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_reports_by_gym", params);
                
                List<Report> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String dateStr = row.optString("report_date", "");
                    LocalDate date = dateStr.isEmpty() ? LocalDate.now() : LocalDate.parse(dateStr.substring(0, 10));
                    String subject = row.optString("subject", "");
                    String description = row.optString("description", "");
                    String reporterName = row.optString("reporter_name", "Unknown");
                    
                    boolean isRead = row.optBoolean("is_read", false);
                    
                    tempList.add(new Report(id, date, subject, description, reporterName, -1, isRead));
                }
                
                javafx.application.Platform.runLater(() -> {
                    reports.setAll(tempList);
                    filteredReports = new FilteredList<>(reports, report -> true);
                    System.out.println("✅ Loaded " + reports.size() + " reports");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading reports: " + ex.getMessage());
        });
        
        new Thread(task, "LoadReportsTask").start();
    }

    private void loadAttendanceAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_attendance_with_person_types", params);
                
                List<MemberAttendance> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String personName = row.optString("person_name", "");
                    
                    String checkInStr = row.optString("check_in", "");
                    String checkOutStr = row.optString("check_out", "");
                    
                    LocalDate attendanceDate = LocalDate.now();
                    if (!checkInStr.isEmpty() && checkInStr.length() >= 10) {
                        try {
                            attendanceDate = LocalDate.parse(checkInStr.substring(0, 10));
                        } catch (Exception e) {}
                    }
                    
                    String entryTime = "";
                    String exitTime = null;
                    boolean stillPresent = true;
                    
                    if (!checkInStr.isEmpty()) {
                        entryTime = checkInStr.length() >= 19 ? checkInStr.substring(11, 16) : "";
                    }
                    
                    if (!checkOutStr.isEmpty() && !checkOutStr.equals("null")) {
                        exitTime = checkOutStr.length() >= 19 ? checkOutStr.substring(11, 16) : "";
                        stillPresent = false;
                    }
                    
                    MemberAttendance attendance = new MemberAttendance(id, personName, entryTime, exitTime, stillPresent, attendanceDate);
                    tempList.add(attendance);
                }
                
                javafx.application.Platform.runLater(() -> {
                    attendances.setAll(tempList);
                    filteredAttendances = new FilteredList<>(attendances, p -> true);
                    System.out.println("✅ Loaded " + attendances.size() + " attendance records");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading attendance: " + ex.getMessage());
        });
        
        new Thread(task, "LoadAttendanceTask").start();
    }

    // ========== دوال مساعدة ==========
    
    private String formatDuration(int days) {
        if (days <= 0) return "Flexible";
        
        long years = days / 365;
        int remainingDaysAfterYears = days % 365;
        long months = remainingDaysAfterYears / 30;
        int remainingDays = remainingDaysAfterYears % 30;
        
        StringBuilder sb = new StringBuilder();
        if (years > 0) {
            sb.append(years).append(" year").append(years > 1 ? "s" : "");
        }
        if (months > 0) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(months).append(" month").append(months > 1 ? "s" : "");
        }
        if (remainingDays > 0) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(remainingDays).append(" day").append(remainingDays > 1 ? "s" : "");
        }
        
        if (sb.length() == 0) {
            return days + " day" + (days > 1 ? "s" : "");
        }
        
        return sb.toString();
    }
    
    private String formatDateFromString(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "N/A";
        try {
            if (dateStr.length() >= 10) {
                return dateStr.substring(0, 10);
            }
            return dateStr;
        } catch (Exception e) {
            return dateStr;
        }
    }
    
    private String formatDateTimeFromString(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) return "N/A";
        try {
            if (dateTimeStr.length() >= 16) {
                return dateTimeStr.replace("T", " ").substring(0, 16);
            }
            return dateTimeStr;
        } catch (Exception e) {
            return dateTimeStr;
        }
    }

    // ========== Utility Methods ==========

    private void buildMemberMap() {
        memberMap.clear();
        for (Member member : members) {
            if (member.getFullName() != null && !member.getFullName().isEmpty()) {
                memberMap.put(member.getFullName(), member);
            }
        }
        System.out.println("🗺️ Built member map with " + memberMap.size() + " entries");
    }

    @Override
    protected Node createAccessControlIcon() {
        Label icon = new Label("🚪");
        icon.setFont(Font.font("Segoe UI Emoji", 20));
        icon.setStyle("-fx-padding: 0 5 0 0;");
        return icon;
    }

    private Node createLargeAccessIcon() {
        StackPane iconContainer = new StackPane();
        iconContainer.setPrefSize(120, 120);
        
        Pane iconPane = new Pane();
        iconPane.setPrefSize(120, 120);
        
        double x = 60;
        double y = 40;
        
        Circle center = new Circle(x, y, 8);
        center.setFill(Color.rgb(30, 30, 30));
        
        Line horizontal = new Line(x, y, x - 35, y);
        horizontal.setStrokeWidth(5);
        horizontal.setStroke(Color.rgb(30, 30, 30));
        
        Line tiltedDownLeft = new Line(x, y, x - 20, y + 40);
        tiltedDownLeft.setStrokeWidth(5);
        tiltedDownLeft.setStroke(Color.rgb(30, 30, 30));
        
        Line tiltedUpLeft = new Line(x, y, x - 30, y - 20);
        tiltedUpLeft.setStrokeWidth(5);
        tiltedUpLeft.setStroke(Color.rgb(30, 30, 30));
        
        iconPane.getChildren().addAll(center, horizontal, tiltedDownLeft, tiltedUpLeft);
        
        DropShadow shadow = new DropShadow();
        shadow.setRadius(5);
        shadow.setColor(Color.rgb(0, 0, 0, 0.2));
        iconPane.setEffect(shadow);
        
        iconContainer.getChildren().add(iconPane);
        return iconContainer;
    }

    private Button createStyledButton(String text, String icon) {
        Button button = new Button(icon + " " + text);
        button.setPrefSize(180, 60);
        
        Color grayButton = Color.rgb(108, 117, 125);
        Color grayButtonDark = Color.rgb(73, 80, 87);
        
        DropShadow shadow = new DropShadow();
        shadow.setColor(grayButton.deriveColor(0, 1, 1, 0.3));
        shadow.setRadius(8);
        shadow.setOffsetY(3);
        button.setEffect(shadow);
        
        String gradientStyle = String.format(
            "-fx-background-color: linear-gradient(to bottom, %s, %s);" +
            "-fx-background-radius: 12;" +
            "-fx-text-fill: white;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 14px;",
            toRgbString(grayButton),
            toRgbString(grayButtonDark)
        );
        button.setStyle(gradientStyle);
        
        button.setOnMouseEntered(e -> {
            ScaleTransition scale = new ScaleTransition(Duration.millis(200), button);
            scale.setToX(1.03);
            scale.setToY(1.03);
            scale.play();
            
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(grayButton.deriveColor(0, 1, 1, 0.5));
            hoverShadow.setRadius(12);
            hoverShadow.setOffsetY(4);
            button.setEffect(hoverShadow);
        });
        
        button.setOnMouseExited(e -> {
            ScaleTransition scale = new ScaleTransition(Duration.millis(200), button);
            scale.setToX(1.0);
            scale.setToY(1.0);
            scale.play();
            button.setEffect(shadow);
        });
        
        button.setOnMousePressed(e -> {
            TranslateTransition press = new TranslateTransition(Duration.millis(100), button);
            press.setToY(2);
            press.play();
        });
        
        button.setOnMouseReleased(e -> {
            TranslateTransition release = new TranslateTransition(Duration.millis(100), button);
            release.setToY(0);
            release.play();
        });
        
        return button;
    }

    @Override
    protected void styleAddButton(Button button) {
        button.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 13px;"
        );
        
        DropShadow shadow = new DropShadow();
        shadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.5));
        shadow.setRadius(6);
        shadow.setOffsetY(3);
        button.setEffect(shadow);
        
        button.setOnMouseEntered(e -> {
            button.setStyle("-fx-background-color: " + toRgbString(ORANGE_DARK) + ";" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 8;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 8 15 8 15;" +
                "-fx-font-weight: bold;" +
                "-fx-font-size: 13px;"
            );
        });
        
        button.setOnMouseExited(e -> {
            button.setStyle("-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 8;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 8 15 8 15;" +
                "-fx-font-weight: bold;" +
                "-fx-font-size: 13px;"
            );
        });
    }

    // ========== Access Control Method ==========
    private void showAccessControl() {
        BorderPane container = new BorderPane();
        container.setPadding(new Insets(30));
        
        VBox centerContent = new VBox(30);
        centerContent.setAlignment(Pos.CENTER);
        
        Text title = new Text("Access Control Device");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32));
        title.setFill(ORANGE_PRIMARY);
        
        Node largeIcon = createLargeAccessIcon();
        
        HBox buttonBox = new HBox(30);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 20, 0));
        
        Button entryButton = createStyledButton("ENTRY", "🚪");
        Button exitButton = createStyledButton("EXIT", "🚶");
        
        entryButton.setOnAction(e -> {
            showInfoDialog("Entry", "Entry button clicked - would open door");
        });
        
        exitButton.setOnAction(e -> {
            showInfoDialog("Exit", "Exit button clicked - would open door");
        });
        
        buttonBox.getChildren().addAll(entryButton, exitButton);
        
        VBox noteBox = new VBox(5);
        noteBox.setAlignment(Pos.CENTER);
        noteBox.setPadding(new Insets(20, 0, 0, 0));
        
        Text noteIcon = new Text("ℹ️");
        noteIcon.setFont(Font.font("Segoe UI Emoji", 16));
        noteIcon.setFill(ORANGE_PRIMARY);
        
        Text noteText = new Text("You can control the access device from here");
        noteText.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 14));
        noteText.setFill(GRAY_DARK);
        
        Text keyboardHint = new Text("Press ENTER to activate ENTRY • ESC to go back • F1 for help");
        keyboardHint.setFont(Font.font("Segoe UI", 12));
        keyboardHint.setFill(GRAY_DARK);
        
        noteBox.getChildren().addAll(noteIcon, noteText, keyboardHint);
        
        centerContent.getChildren().addAll(title, largeIcon, buttonBox, noteBox);
        container.setCenter(centerContent);
        
        contentArea.getChildren().setAll(container);
    }

    // ========== Write Report Form ==========
    private void showWriteReportForm() {
        BorderPane container = new BorderPane();
        container.setPadding(new Insets(30));
        
        VBox titleBox = new VBox(10);
        titleBox.setAlignment(Pos.CENTER_LEFT);
        
        Text title = new Text("📝 Write Report");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        title.setFill(ORANGE_PRIMARY);
        
        titleBox.getChildren().add(title);
        container.setTop(titleBox);
        
        VBox centerContent = new VBox(30);
        centerContent.setAlignment(Pos.CENTER);
        VBox.setVgrow(centerContent, Priority.ALWAYS);
        
        GridPane formGrid = new GridPane();
        formGrid.setHgap(20);
        formGrid.setVgap(25);
        formGrid.setAlignment(Pos.CENTER);
        formGrid.setMaxWidth(1000);
        GridPane.setVgrow(formGrid, Priority.ALWAYS);
        
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(15);
        col1.setHalignment(HPos.RIGHT);
        
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(85);
        
        formGrid.getColumnConstraints().addAll(col1, col2);
        
        Label subjectLabel = new Label("Subject:");
        subjectLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 16));
        subjectLabel.setTextFill(GRAY_DARK);
        
        TextField subjectField = new TextField();
        subjectField.setMaxWidth(Double.MAX_VALUE);
        subjectField.setPrefHeight(40);
        subjectField.setPromptText("Enter report subject");
        subjectField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 8;"
        );
        
        Label descriptionLabel = new Label("Description:");
        descriptionLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 16));
        descriptionLabel.setTextFill(GRAY_DARK);
        
        TextArea descriptionArea = new TextArea();
        descriptionArea.setMaxWidth(Double.MAX_VALUE);
        descriptionArea.setPrefRowCount(10);
        descriptionArea.setPromptText("Enter report description...");
        descriptionArea.setWrapText(true);
        descriptionArea.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 8;" +
            "-fx-font-size: 14px;"
        );
        VBox.setVgrow(descriptionArea, Priority.ALWAYS);
        
        formGrid.add(subjectLabel, 0, 0);
        formGrid.add(subjectField, 1, 0);
        formGrid.add(descriptionLabel, 0, 1);
        formGrid.add(descriptionArea, 1, 1);
        
        centerContent.getChildren().add(formGrid);
        container.setCenter(centerContent);
        
        HBox buttonBox = new HBox(20);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(30, 0, 20, 0));
        
        Button submitButton = new Button("Submit Report");
        submitButton.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 30 8 30;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 14px;"
        );
        
        DropShadow buttonShadow = new DropShadow();
        buttonShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.5));
        buttonShadow.setRadius(6);
        buttonShadow.setOffsetY(3);
        submitButton.setEffect(buttonShadow);
        
        submitButton.setOnMouseEntered(e -> {
            submitButton.setStyle("-fx-background-color: " + toRgbString(ORANGE_DARK) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 30 8 30; -fx-font-weight: bold; -fx-font-size: 14px;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            submitButton.setEffect(hoverShadow);
        });
        
        submitButton.setOnMouseExited(e -> {
            submitButton.setStyle("-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 30 8 30; -fx-font-weight: bold; -fx-font-size: 14px;");
            submitButton.setEffect(buttonShadow);
        });
        
        submitButton.setOnAction(e -> {
            if (subjectField.getText().trim().isEmpty() || descriptionArea.getText().trim().isEmpty()) {
                showErrorDialog("Error", "Please fill all fields");
                return;
            }
            
            showConfirmDialog("Submit Report", "Are you sure you want to submit this report?", () -> {
                try {
                    JSONObject data = new JSONObject();
                    data.put("user_id", currentUserId);
                    data.put("subject", subjectField.getText().trim());
                    data.put("description", descriptionArea.getText().trim());
                    data.put("report_date", LocalDate.now().toString());
                    
                    JSONObject result = executeInsert("reports", data);
                    
                    if (result != null && result.length() > 0) {
                        int newId = result.getInt("id");
                        loadReportsAsync();
                        logActivityDirect("ADD_REPORT", "reports", newId, subjectField.getText().trim());
                        
                        showInfoDialog("Success", "Report submitted successfully");
                        
                        subjectField.clear();
                        descriptionArea.clear();
                    } else {
                        showErrorDialog("Error", "Could not submit report");
                    }
                } catch (Exception ex) {
                    showErrorDialog("Error", "Could not submit report: " + ex.getMessage());
                }
            });
        });
        
        Button clearButton = new Button("Clear");
        clearButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-border-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 30 8 30;" +
            "-fx-font-size: 14px;"
        );
        
        clearButton.setOnMouseEntered(e -> {
            clearButton.setStyle("-fx-background-color: " + toRgbString(ORANGE_HOVER) + "; -fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + "; -fx-border-color: " + toRgbString(ORANGE_PRIMARY) + "; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 30 8 30; -fx-font-size: 14px;");
        });
        
        clearButton.setOnMouseExited(e -> {
            clearButton.setStyle("-fx-background-color: transparent; -fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + "; -fx-border-color: " + toRgbString(ORANGE_PRIMARY) + "; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 30 8 30; -fx-font-size: 14px;");
        });
        
        clearButton.setOnAction(e -> {
            subjectField.clear();
            descriptionArea.clear();
        });
        
        buttonBox.getChildren().addAll(submitButton, clearButton);
        container.setBottom(buttonBox);
        BorderPane.setMargin(buttonBox, new Insets(0, 0, 20, 0));
        
        contentArea.getChildren().setAll(container);
    }

    // ========== Reports Log ==========
    private void showReportsLog() {
        currentView = "reports";
        VBox container = createTableContainer("Reports Log");
        
        filteredReports = new FilteredList<>(reports, report -> true);
        
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(10, 0, 10, 0));
        
        Label filterLabel = new Label("Filter by:");
        filterLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        filterLabel.setTextFill(GRAY_DARK);
        
        ComboBox<String> yearCombo = new ComboBox<>();
        yearCombo.setPrefWidth(80);
        int currentYear = LocalDate.now().getYear();
        for (int year = currentYear - 5; year <= currentYear + 1; year++) {
            yearCombo.getItems().add(String.valueOf(year));
        }
        yearCombo.getItems().add("All");
        yearCombo.setValue("All");
        
        ComboBox<String> monthCombo = new ComboBox<>();
        monthCombo.setPrefWidth(100);
        monthCombo.getItems().addAll("All", "January", "February", "March", "April", "May", "June", 
                                     "July", "August", "September", "October", "November", "December");
        monthCombo.setValue("All");
        
        ComboBox<String> dayCombo = new ComboBox<>();
        dayCombo.setPrefWidth(90);
        dayCombo.getItems().addAll("All", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday");
        dayCombo.setValue("All");
        
        TextField searchField = createSearchField("Search reports by subject, description...");
        
        Button filterButton = new Button("🔍 Filter");
        filterButton.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-weight: bold;"
        );
        
        DropShadow buttonShadow = new DropShadow();
        buttonShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.5));
        buttonShadow.setRadius(6);
        buttonShadow.setOffsetY(3);
        filterButton.setEffect(buttonShadow);
        
        filterButton.setOnMouseEntered(e -> {
            filterButton.setStyle("-fx-background-color: " + toRgbString(ORANGE_DARK) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            filterButton.setEffect(hoverShadow);
        });
        
        filterButton.setOnMouseExited(e -> {
            filterButton.setStyle("-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            filterButton.setEffect(buttonShadow);
        });
        
        filterButton.setOnAction(e -> applyReportFilter(searchField.getText(), yearCombo.getValue(), monthCombo.getValue(), dayCombo.getValue()));
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        
        filterBar.getChildren().addAll(
            filterLabel, new Label("Year:"), yearCombo, 
            new Label("Month:"), monthCombo, 
            new Label("Day:"), dayCombo, 
            filterButton, spacer
        );
        
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        Runnable applyFilter = () -> {
            applyReportFilter(searchField.getText(), yearCombo.getValue(), monthCombo.getValue(), dayCombo.getValue());
        };
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter.run());
        yearCombo.setOnAction(e -> applyFilter.run());
        monthCombo.setOnAction(e -> applyFilter.run());
        dayCombo.setOnAction(e -> applyFilter.run());
        
        reportsTable = new TableView<>();
        reportsTable.setItems(filteredReports);
        reportsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(reportsTable, Priority.ALWAYS);
        
        setupDoubleClick(reportsTable, report -> showReportDetails((Report) report));
        
        TableColumn<Report, Integer> serialCol = createSerialColumn();
        TableColumn<Report, LocalDate> dateCol = createDateColumn("Date", "date", 100);
        TableColumn<Report, String> subjectCol = createStringColumn("Subject", "subject", 350);
        
        reportsTable.getColumns().addAll(serialCol, dateCol, subjectCol);
        
        applyFilter.run();
        
        VBox topSection = new VBox(5);
        topSection.getChildren().addAll(filterBar, searchBox);
        
        container.getChildren().addAll(topSection, reportsTable);
        contentArea.getChildren().setAll(container);
    }
    
    private void applyReportFilter(String searchText, String selectedYear, String selectedMonth, String selectedDay) {
        filteredReports.setPredicate(report -> {
            if (searchText != null && !searchText.isEmpty()) {
                String filter = searchText.toLowerCase();
                if (!report.getSubject().toLowerCase().contains(filter) &&
                    !report.getDescription().toLowerCase().contains(filter)) {
                    return false;
                }
            }
            
            if (selectedYear.equals("All") && selectedMonth.equals("All") && selectedDay.equals("All")) {
                return true;
            }
            
            int reportYear = report.getDate().getYear();
            String reportYearStr = String.valueOf(reportYear);
            String reportMonth = report.getDate().getMonth().name();
            String reportDay = report.getDate().getDayOfWeek().name();
            
            boolean yearMatch = selectedYear.equals("All") || selectedYear.equals(reportYearStr);
            boolean monthMatch = selectedMonth.equals("All") || selectedMonth.toUpperCase().equals(reportMonth);
            boolean dayMatch = selectedDay.equals("All") || selectedDay.toUpperCase().equals(reportDay);
            
            return yearMatch && monthMatch && dayMatch;
        });
    }

    // ========== Attendance Table ==========
    private void showAttendanceTable() {
        currentView = "attendance";
        VBox container = createTableContainer("Members Attendance Records");
        
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(10, 0, 10, 0));
        
        Label filterLabel = new Label("Select Date:");
        filterLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        filterLabel.setTextFill(GRAY_DARK);
        
        DatePicker datePicker = new DatePicker(LocalDate.now());
        datePicker.setPrefWidth(150);
        datePicker.setEditable(true);
        datePicker.setPromptText("YYYY-MM-DD");
        
        datePicker.setConverter(new javafx.util.StringConverter<LocalDate>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            
            @Override
            public String toString(LocalDate date) {
                return date != null ? formatter.format(date) : "";
            }
            
            @Override
            public LocalDate fromString(String string) {
                if (string == null || string.trim().isEmpty()) {
                    return LocalDate.now();
                }
                try {
                    return LocalDate.parse(string, formatter);
                } catch (Exception e) {
                    return LocalDate.now();
                }
            }
        });
        
        CheckBox allDayCheckBox = new CheckBox("All Days");
        allDayCheckBox.setStyle("-fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + "; -fx-font-weight: bold;");
        
        TextField searchField = createSearchField("Search by member name...");
        
        Button filterButton = new Button("🔍 Filter");
        filterButton.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-weight: bold;"
        );
        
        DropShadow buttonShadow = new DropShadow();
        buttonShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.5));
        buttonShadow.setRadius(6);
        buttonShadow.setOffsetY(3);
        filterButton.setEffect(buttonShadow);
        
        filterButton.setOnMouseEntered(e -> {
            filterButton.setStyle("-fx-background-color: " + toRgbString(ORANGE_DARK) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            filterButton.setEffect(hoverShadow);
        });
        
        filterButton.setOnMouseExited(e -> {
            filterButton.setStyle("-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            filterButton.setEffect(buttonShadow);
        });
        
        filterButton.setOnAction(e -> applyAttendanceFilter(datePicker, allDayCheckBox, searchField));
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        filterBar.getChildren().addAll(
            filterLabel, datePicker, allDayCheckBox, filterButton, spacer, searchBox
        );
        
        attendanceTable = new TableView<>();
        attendanceTable.setItems(filteredAttendances);
        attendanceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(attendanceTable, Priority.ALWAYS);
        
        setupAttendanceFilter(datePicker, allDayCheckBox, searchField);
        
        setupDoubleClick(attendanceTable, attendance -> {
            MemberAttendance att = (MemberAttendance) attendance;
            Member member = memberMap.get(att.getName());
            if (member != null) {
                showCompleteMemberDetails(member);
            } else {
                showInfoDialog("Member Attendance", 
                    "Member Name: " + att.getName() + "\n" +
                    "Date: " + att.getDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + "\n" +
                    "Entry Time: " + att.getEntryTime() + "\n" +
                    "Exit Time: " + (att.getExitTime() != null ? att.getExitTime() : "Still Present") + "\n" +
                    "Status: " + (att.isStillPresent() ? "Present in gym" : "Left"));
            }
        });
        
        TableColumn<MemberAttendance, Integer> serialCol = createSerialColumn();
        TableColumn<MemberAttendance, String> nameCol = createStringColumn("Member Name", "name", 200);
        TableColumn<MemberAttendance, LocalDate> dateCol = createDateColumn("Date", "date", 100);
        TableColumn<MemberAttendance, String> entryTimeCol = createStringColumn("Entry Time", "entryTime", 100);
        
        TableColumn<MemberAttendance, String> exitTimeCol = new TableColumn<>("Exit Time / Status");
        exitTimeCol.setCellValueFactory(new PropertyValueFactory<>("exitTime"));
        exitTimeCol.setPrefWidth(150);
        exitTimeCol.setCellFactory(col -> new TableCell<MemberAttendance, String>() {
            private final HBox container = new HBox(5);
            private final Circle statusDot = new Circle(5);
            private final Label statusText = new Label();
            
            {
                Glow glow = new Glow(0.8);
                InnerShadow innerShadow = new InnerShadow();
                innerShadow.setColor(Color.WHITE);
                innerShadow.setRadius(2);
                glow.setInput(innerShadow);
                statusDot.setEffect(glow);
                container.setAlignment(Pos.CENTER_LEFT);
                container.getChildren().addAll(statusDot, statusText);
            }
            
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    setText(null);
                } else {
                    MemberAttendance attendance = getTableView().getItems().get(getIndex());
                    if (attendance.isStillPresent()) {
                        statusDot.setFill(GREEN_NEUTRAL);
                        statusText.setText("Present");
                        setGraphic(container);
                    } else {
                        setGraphic(null);
                        setText(item != null ? item : "—");
                    }
                }
            }
        });
        
        attendanceTable.getColumns().addAll(serialCol, nameCol, dateCol, entryTimeCol, exitTimeCol);
        
        applyAttendanceFilter(datePicker, allDayCheckBox, searchField);
        
        container.getChildren().addAll(filterBar, attendanceTable);
        contentArea.getChildren().setAll(container);
    }
    
    private void setupAttendanceFilter(DatePicker datePicker, CheckBox allDayCheckBox, TextField searchField) {
        datePicker.setOnAction(e -> applyAttendanceFilter(datePicker, allDayCheckBox, searchField));
        allDayCheckBox.setOnAction(e -> applyAttendanceFilter(datePicker, allDayCheckBox, searchField));
        searchField.textProperty().addListener((obs, oldVal, newVal) -> 
            applyAttendanceFilter(datePicker, allDayCheckBox, searchField)
        );
    }
    
    private void applyAttendanceFilter(DatePicker datePicker, CheckBox allDayCheckBox, TextField searchField) {
        LocalDate selectedDate = datePicker.getValue();
        boolean allDay = allDayCheckBox.isSelected();
        String searchText = searchField.getText().toLowerCase().trim();
        
        filteredAttendances.setPredicate(attendance -> {
            if (!allDay && !attendance.getDate().equals(selectedDate)) {
                return false;
            }
            
            if (!searchText.isEmpty()) {
                return attendance.getName().toLowerCase().contains(searchText);
            }
            
            return true;
        });
    }

    // ========== Subscriptions Table with Complete Details on Double Click ==========
    private void showSubscriptionsTable() {
        currentView = "subscriptions";
        VBox container = createTableContainer("Subscriptions Management");
        
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPadding(new Insets(10, 0, 10, 0));
        
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        
        TextField searchField = createSearchField("Search by name, duration, price...");
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        subscriptionsTable = new TableView<>();
        subscriptionsTable.setItems(filteredSubscriptions);
        subscriptionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(subscriptionsTable, Priority.ALWAYS);
        
        setupDoubleClick(subscriptionsTable, sub -> showCompleteSubscriptionDetails((GymSubscription) sub));
        
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Complete Details");
        contextMenu.getItems().add(viewItem);
        
        subscriptionsTable.setRowFactory(tv -> {
            TableRow<GymSubscription> row = new TableRow<>();
            row.setOnContextMenuRequested(event -> {
                if (!row.isEmpty()) {
                    GymSubscription sub = row.getItem();
                    subscriptionsTable.getSelectionModel().select(sub);
                    viewItem.setOnAction(e -> showCompleteSubscriptionDetails(sub));
                    contextMenu.show(row, event.getScreenX(), event.getScreenY());
                }
            });
            return row;
        });
        
        TableColumn<GymSubscription, Integer> serialCol = createSerialColumn();
        TableColumn<GymSubscription, String> nameCol = createStringColumn("Name", "name", 200);
        TableColumn<GymSubscription, String> durationCol = createStringColumn("Duration", "duration", 100);
        TableColumn<GymSubscription, String> priceCol = createStringColumn("Price", "price", 100);
        TableColumn<GymSubscription, String> sessionsCol = createStringColumn("Sessions", "sessions", 80);
        
        subscriptionsTable.getColumns().addAll(serialCol, nameCol, durationCol, priceCol, sessionsCol);
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredSubscriptions.setPredicate(sub -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return sub.getName().toLowerCase().contains(filter) ||
                       sub.getDuration().toLowerCase().contains(filter) ||
                       sub.getPrice().toLowerCase().contains(filter);
            });
        });
        
        container.getChildren().addAll(searchBox, subscriptionsTable);
        contentArea.getChildren().setAll(container);
    }

    // ========== Group Classes Table with Complete Details on Double Click ==========
    private void showGroupClassesTable() {
        currentView = "groupClasses";
        VBox container = createTableContainer("Group Classes");
        
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPadding(new Insets(10, 0, 10, 0));
        
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        
        TextField searchField = createSearchField("Search by class name, trainer, specialty...");
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        groupClassesTable = new TableView<>();
        groupClassesTable.setItems(filteredGroupClasses);
        groupClassesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        groupClassesTable.setEditable(false);
        VBox.setVgrow(groupClassesTable, Priority.ALWAYS);
        
        setupDoubleClick(groupClassesTable, gc -> showCompleteGroupSessionDetails((GroupClass) gc));
        
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Complete Details");
        contextMenu.getItems().add(viewItem);
        
        groupClassesTable.setRowFactory(tv -> {
            TableRow<GroupClass> row = new TableRow<>();
            row.setOnContextMenuRequested(event -> {
                if (!row.isEmpty()) {
                    GroupClass gc = row.getItem();
                    groupClassesTable.getSelectionModel().select(gc);
                    viewItem.setOnAction(e -> showCompleteGroupSessionDetails(gc));
                    contextMenu.show(row, event.getScreenX(), event.getScreenY());
                }
            });
            return row;
        });
        
        TableColumn<GroupClass, Integer> serialCol = createSerialColumn();
        TableColumn<GroupClass, String> classNameCol = createStringColumn("Class Name", "className", 150);
        TableColumn<GroupClass, String> trainerCol = createStringColumn("Trainer", "trainerName", 120);
        TableColumn<GroupClass, String> specialtyCol = createStringColumn("Specialty", "specialty", 120);
        TableColumn<GroupClass, String> priceCol = createStringColumn("Price", "price", 100);
        TableColumn<GroupClass, String> daysCol = createStringColumn("Days", "days", 120);
        TableColumn<GroupClass, String> timeCol = createStringColumn("Time", "time", 100);
        
        groupClassesTable.getColumns().addAll(serialCol, classNameCol, trainerCol, specialtyCol, priceCol, daysCol, timeCol);
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredGroupClasses.setPredicate(gc -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return gc.getClassName().toLowerCase().contains(filter) ||
                       gc.getTrainerName().toLowerCase().contains(filter) ||
                       gc.getSpecialty().toLowerCase().contains(filter);
            });
        });
        
        container.getChildren().addAll(searchBox, groupClassesTable);
        contentArea.getChildren().setAll(container);
    }

    // ========== Equipments Table with Complete Details on Double Click ==========
    private void showEquipmentsTable() {
        currentView = "equipments";
        VBox container = createTableContainer("Equipment Management");
        
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPadding(new Insets(10, 0, 10, 0));
        
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        
        TextField searchField = createSearchField("Search by equipment name, status...");
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        equipmentsTable = new TableView<>();
        equipmentsTable.setItems(filteredEquipments);
        equipmentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(equipmentsTable, Priority.ALWAYS);
        
        setupDoubleClick(equipmentsTable, equipment -> showCompleteEquipmentDetails((Equipment) equipment));
        
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Complete Details");
        contextMenu.getItems().add(viewItem);
        
        equipmentsTable.setRowFactory(tv -> {
            TableRow<Equipment> row = new TableRow<>();
            row.setOnContextMenuRequested(event -> {
                if (!row.isEmpty()) {
                    Equipment eq = row.getItem();
                    equipmentsTable.getSelectionModel().select(eq);
                    viewItem.setOnAction(e -> showCompleteEquipmentDetails(eq));
                    contextMenu.show(row, event.getScreenX(), event.getScreenY());
                }
            });
            return row;
        });
        
        TableColumn<Equipment, Integer> serialCol = createSerialColumn();
        TableColumn<Equipment, String> nameCol = createStringColumn("Name", "name", 300);
        
        TableColumn<Equipment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(200);
        statusCol.setCellFactory(col -> new TableCell<Equipment, String>() {
            private final HBox container = new HBox(8);
            private final Circle statusDot = new Circle(5);
            private final Label statusText = new Label();
            
            {
                Glow glow = new Glow(0.8);
                InnerShadow innerShadow = new InnerShadow();
                innerShadow.setColor(Color.WHITE);
                innerShadow.setRadius(2);
                glow.setInput(innerShadow);
                statusDot.setEffect(glow);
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
                    if (item.equals("working") || item.equals("available")) {
                        statusDot.setFill(GREEN_NEUTRAL);
                    } else if (item.equals("maintenance")) {
                        statusDot.setFill(ORANGE_WARNING_NEUTRAL);
                    } else {
                        statusDot.setFill(GRAY_DARK);
                    }
                    setGraphic(container);
                }
            }
        });
        
        equipmentsTable.getColumns().addAll(serialCol, nameCol, statusCol);
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredEquipments.setPredicate(equipment -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return equipment.getName().toLowerCase().contains(filter) ||
                       equipment.getStatus().toLowerCase().contains(filter);
            });
        });
        
        container.getChildren().addAll(searchBox, equipmentsTable);
        contentArea.getChildren().setAll(container);
    }

    // ========== Members Table with Complete Details on Double Click ==========
    private void showMembersTable() {
        currentView = "members";
        System.out.println("📋 Showing members table with " + members.size() + " members");
        
        VBox container = createTableContainer("Members Management");
        
        HBox topBar = new HBox(20);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 0, 10, 0));
        
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        TextField searchField = createSearchField("Search by name, phone, email...");
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        HBox buttonBar = new HBox(10);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        Button addButton = new Button("+ Add Member");
        styleAddButton(addButton);
        
        addButton.setOnAction(e -> {
            try {
                add_member addMemberPage = new add_member();
                addMemberPage.setUserData(currentUserId, currentGymId, currentUsername);
                Stage addStage = new Stage();
                addStage.setOnHiding(event -> {
                    loadSubscribersAsync();
                });
                addMemberPage.start(addStage);
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not open Add Member page: " + ex.getMessage());
            }
        });
        
        buttonBar.getChildren().add(addButton);
        topBar.getChildren().addAll(searchBox, spacer, buttonBar);
        
        membersTable = new TableView<>();
        membersTable.setItems(filteredMembers);
        membersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(membersTable, Priority.ALWAYS);
        
        setupDoubleClick(membersTable, member -> showCompleteMemberDetails((Member) member));
        
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Complete Details");
        MenuItem editItem = new MenuItem("✏️ Edit Member");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Member");
        MenuItem subscriptionsItem = new MenuItem("📋 Manage Subscriptions");
        MenuItem groupClassesItem = new MenuItem("👥 Manage Group Classes");
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem, new SeparatorMenuItem(), subscriptionsItem, groupClassesItem);
        
        membersTable.setRowFactory(tv -> {
            TableRow<Member> row = new TableRow<>();
            row.setOnContextMenuRequested(event -> {
                if (!row.isEmpty()) {
                    Member member = row.getItem();
                    membersTable.getSelectionModel().select(member);
                    
                    viewItem.setOnAction(e -> showCompleteMemberDetails(member));
                    editItem.setOnAction(e -> openEditMemberPage(member));
                    deleteItem.setOnAction(e -> deleteMember(member));
                    subscriptionsItem.setOnAction(e -> openManageSubscriptionsPage(member));
                    groupClassesItem.setOnAction(e -> openManageGroupClassesPage(member));
                    
                    contextMenu.show(row, event.getScreenX(), event.getScreenY());
                }
            });
            return row;
        });
        
        TableColumn<Member, Integer> serialCol = createSerialColumn();
        TableColumn<Member, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<Member, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<Member, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<Member, String> guardianPhoneCol = createStringColumn("Guardian Phone", "guardianPhone", 100);
        TableColumn<Member, String> emailCol = createStringColumn("Email", "email", 150);
        
        membersTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, guardianPhoneCol, emailCol);
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredMembers.setPredicate(member -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return (member.getFullName() != null && member.getFullName().toLowerCase().contains(filter)) ||
                       (member.getPhone() != null && member.getPhone().contains(filter)) ||
                       (member.getEmail() != null && member.getEmail().toLowerCase().contains(filter));
            });
        });
        
        container.getChildren().addAll(topBar, membersTable);
        contentArea.getChildren().setAll(container);
        
        if (membersTable != null && filteredMembers != null) {
            membersTable.refresh();
        }
    }

    // ========== دالة التسجيل المباشر في Java (اسم مختلف عن دالة BaseDashboard) ==========

    /**
     * تسجيل عملية في سجل النشاطات (إصدار خاص بالـ receptionist)
     * استخدام: logActivityDirect("DELETE_MEMBER", "subscribers", member.getId(), member.getFullName());
     */
    private void logActivityDirect(String actionType, String targetTable, int targetId, String targetName) {
        try {
            JSONObject logData = new JSONObject();
            logData.put("user_id", currentUserId);
            logData.put("action_type", actionType);
            logData.put("target_table", targetTable);
            logData.put("target_id", targetId);
            logData.put("target_name", targetName);
            logData.put("action_time", LocalDateTime.now().toString());
            
            // إدخال مباشر في جدول activity_logs
            executeInsert("activity_logs", logData);
            
            System.out.println("📝 Activity logged: " + actionType + " on " + targetTable + 
                               " ID: " + targetId + " - " + targetName);
            
        } catch (Exception e) {
            System.err.println("⚠️ Failed to log activity: " + e.getMessage());
            // لا نوقف العملية إذا فشل التسجيل
        }
    }

    // ========== Member Operations ==========

    private void deleteMember(Member member) {
        showConfirmDialog("Delete Member", "Are you sure you want to delete " + member.getFullName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_MEMBER", "subscribers", member.getId(), member.getFullName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_subscriber_id", member.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_subscriber", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                members.remove(member);
                buildMemberMap();
                
                if (membersTable != null) {
                    membersTable.refresh();
                }
                
                showInfoDialog("Success", "Member deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete member: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteMemberTask").start();
        });
    }

    private void openEditMemberPage(Member member) {
        try {
            add_member editMemberPage = new add_member();
            editMemberPage.setUserData(currentUserId, currentGymId, currentUsername);
            editMemberPage.setEditId(member.getId(), "subscriber");
            Stage editStage = new Stage();
            editStage.setOnHiding(event -> loadSubscribersAsync());
            editMemberPage.start(editStage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Member page: " + ex.getMessage());
        }
    }

    private void openManageSubscriptionsPage(Member member) {
        try {
            manage_subscriptions managePage = new manage_subscriptions();
            Stage manageStage = new Stage();
            
            managePage.setMemberData(member, currentGymId, currentUserId);
            
            manageStage.setOnHiding(event -> {
                loadSubscribersAsync();
                loadAttendanceAsync();
            });
            
            managePage.start(manageStage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Manage Subscriptions page: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void openManageGroupClassesPage(Member member) {
        try {
            manage_group_classes managePage = new manage_group_classes();
            Stage manageStage = new Stage();
            Member recMember = new Member(
                member.getId(), member.getFullName(),
                member.getBirthDate(), member.getPhone(), member.getGuardianPhone(), member.getEmail(),
                member.getUpdatedAt()
            );
            managePage.setMemberData(recMember, currentGymId, currentUserId);
            manageStage.setOnHiding(event -> {});
            managePage.start(manageStage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Manage Group Classes page: " + ex.getMessage());
        }
    }

    // ========== دوال عرض التفاصيل الكاملة ==========

    private void showCompleteMemberDetails(Member member) {
        showLoadingOverlay("Loading complete member details...");
        
        Task<JSONObject> task = new Task<JSONObject>() {
            @Override
            protected JSONObject call() throws Exception {
                return getCompleteMemberDetails(member.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            
            try {
                JSONObject details = task.getValue();
                if (details == null) {
                    showErrorDialog("Error", "Could not load member details");
                    return;
                }
                
                JSONObject personalInfo = details.getJSONObject("personal_info");
                JSONArray activeSubscriptions = details.getJSONArray("active_subscriptions");
                JSONArray subscriptionHistory = details.getJSONArray("subscription_history");
                JSONArray groupSessions = details.getJSONArray("group_sessions");
                JSONArray recentAttendance = details.getJSONArray("recent_attendance");
                JSONArray paymentHistory = details.getJSONArray("payment_history");
                JSONObject statistics = details.getJSONObject("statistics");
                
                StringBuilder detailsText = new StringBuilder();
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                detailsText.append("            MEMBER DETAILS             \n");
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
                
                detailsText.append("👤 Personal Information:\n");
                detailsText.append("   • ID: ").append(personalInfo.getInt("id")).append("\n");
                detailsText.append("   • Name: ").append(personalInfo.getString("full_name")).append("\n");
                detailsText.append("   • Birth Date: ").append(personalInfo.optString("birth_date", "N/A")).append("\n");
                detailsText.append("   • Phone: ").append(personalInfo.optString("phone", "N/A")).append("\n");
                detailsText.append("   • Guardian Phone: ").append(personalInfo.optString("parent_phone", "N/A")).append("\n");
                detailsText.append("   • Email: ").append(personalInfo.optString("email", "N/A")).append("\n");
                detailsText.append("   • Registered: ").append(formatDateFromString(personalInfo.optString("registered_since", ""))).append("\n\n");
                
                detailsText.append("📊 Statistics:\n");
                detailsText.append("   • Total Visits: ").append(statistics.optInt("total_visits", 0)).append("\n");
                detailsText.append("   • Active Subscriptions: ").append(statistics.optInt("active_subscriptions_count", 0)).append("\n");
                detailsText.append("   • Total Paid: ").append(String.format("%,.2f", statistics.optDouble("total_paid", 0))).append(" DZD\n");
                detailsText.append("   • Last Visit: ").append(formatDateTimeFromString(statistics.optString("last_visit", ""))).append("\n\n");
                
                if (activeSubscriptions.length() > 0) {
                    detailsText.append("✅ Active Subscriptions:\n");
                    for (int i = 0; i < activeSubscriptions.length(); i++) {
                        JSONObject sub = activeSubscriptions.getJSONObject(i);
                        detailsText.append("   ").append(i + 1).append(". ").append(sub.getString("subscription_name")).append("\n");
                        detailsText.append("      • Period: ").append(sub.getString("start_date")).append(" to ").append(sub.getString("end_date")).append("\n");
                        detailsText.append("      • Status: ").append(sub.getString("status")).append("\n");
                        detailsText.append("      • Sessions: ").append(sub.getInt("sessions_used")).append("/").append(sub.optInt("sessions_total", 0)).append("\n");
                        detailsText.append("      • Card: ").append(sub.optString("card_code", "N/A")).append("\n");
                    }
                    detailsText.append("\n");
                }
                
                if (groupSessions.length() > 0) {
                    detailsText.append("👥 Group Sessions:\n");
                    for (int i = 0; i < groupSessions.length(); i++) {
                        JSONObject session = groupSessions.getJSONObject(i);
                        detailsText.append("   ").append(i + 1).append(". ").append(session.getString("session_name")).append("\n");
                        detailsText.append("      • Trainer: ").append(session.getString("trainer_name")).append("\n");
                        detailsText.append("      • Schedule: ").append(session.optString("schedule_days", "N/A")).append(" at ").append(session.optString("schedule_time", "N/A")).append("\n");
                        detailsText.append("      • Sessions: ").append(session.getInt("sessions_used")).append("/").append(session.getInt("sessions_purchased")).append("\n");
                        detailsText.append("      • Remaining: ").append(session.getInt("remaining_sessions")).append("\n");
                    }
                    detailsText.append("\n");
                }
                
                if (recentAttendance.length() > 0) {
                    detailsText.append("📋 Recent Attendance:\n");
                    for (int i = 0; i < recentAttendance.length(); i++) {
                        JSONObject att = recentAttendance.getJSONObject(i);
                        detailsText.append("   • ").append(att.getString("date"))
                                  .append(": ").append(att.optString("check_in", ""))
                                  .append(" - ").append(att.optString("check_out", "Present"))
                                  .append(" (").append(String.format("%.1f", att.optDouble("duration", 0))).append(" hrs)\n");
                    }
                    detailsText.append("\n");
                }
                
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Complete Member Details", detailsText.toString(), 700, 600);
                
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not parse member details: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            showErrorDialog("Error", "Could not load member details: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadMemberDetailsTask").start();
    }

    private void showCompleteSubscriptionDetails(GymSubscription subscription) {
        showLoadingOverlay("Loading subscription details...");
        
        Task<JSONObject> task = new Task<JSONObject>() {
            @Override
            protected JSONObject call() throws Exception {
                return getCompleteSubscriptionDetails(subscription.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            
            try {
                JSONObject details = task.getValue();
                if (details == null) {
                    showErrorDialog("Error", "Could not load subscription details");
                    return;
                }
                
                JSONObject subInfo = details.getJSONObject("subscription_info");
                JSONArray assignedTrainers = details.getJSONArray("assigned_trainers");
                JSONArray assignedMachines = details.getJSONArray("assigned_machines");
                JSONArray activeSubscribers = details.getJSONArray("active_subscribers");
                JSONObject statistics = details.getJSONObject("statistics");
                
                StringBuilder detailsText = new StringBuilder();
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                detailsText.append("         SUBSCRIPTION DETAILS          \n");
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
                
                detailsText.append("📋 Subscription Information:\n");
                detailsText.append("   • ID: ").append(subInfo.getInt("id")).append("\n");
                detailsText.append("   • Name: ").append(subInfo.getString("name")).append("\n");
                detailsText.append("   • Duration: ").append(formatDuration(subInfo.optInt("duration_days", 0))).append("\n");
                detailsText.append("   • Sessions: ").append(subInfo.optInt("session_count", 0) > 0 ? 
                    String.valueOf(subInfo.getInt("session_count")) : "Unlimited").append("\n");
                detailsText.append("   • Price: ").append(String.format("%,.2f", subInfo.getDouble("price")))
                          .append(" ").append(subInfo.getString("currency")).append("\n");
                detailsText.append("   • Created: ").append(formatDateFromString(subInfo.optString("created_at", ""))).append("\n\n");
                
                if (assignedTrainers.length() > 0) {
                    detailsText.append("👨‍🏫 Assigned Trainers:\n");
                    for (int i = 0; i < assignedTrainers.length(); i++) {
                        JSONObject trainer = assignedTrainers.getJSONObject(i);
                        detailsText.append("   ").append(i + 1).append(". ").append(trainer.getString("trainer_name")).append("\n");
                        detailsText.append("      • Specialty: ").append(trainer.optString("specialty", "General")).append("\n");
                    }
                    detailsText.append("\n");
                }
                
                if (assignedMachines.length() > 0) {
                    detailsText.append("⚙️ Included Machines:\n");
                    for (int i = 0; i < assignedMachines.length(); i++) {
                        JSONObject machine = assignedMachines.getJSONObject(i);
                        detailsText.append("   • ").append(machine.getString("machine_name"))
                                  .append(" (").append(machine.getString("status")).append(")\n");
                    }
                    detailsText.append("\n");
                }
                
                if (activeSubscribers.length() > 0) {
                    detailsText.append("👥 Active Subscribers (").append(activeSubscribers.length()).append("):\n");
                    int count = Math.min(activeSubscribers.length(), 5);
                    for (int i = 0; i < count; i++) {
                        JSONObject subscriber = activeSubscribers.getJSONObject(i);
                        detailsText.append("   • ").append(subscriber.getString("subscriber_name"))
                                  .append(" (until ").append(subscriber.getString("end_date")).append(")\n");
                    }
                    if (activeSubscribers.length() > 5) {
                        detailsText.append("   • ... and ").append(activeSubscribers.length() - 5).append(" more\n");
                    }
                    detailsText.append("\n");
                }
                
                detailsText.append("📊 Statistics:\n");
                detailsText.append("   • Active Subscribers: ").append(statistics.optInt("total_active_subscribers", 0)).append("\n");
                detailsText.append("   • Total Subscribers (all time): ").append(statistics.optInt("total_historical_subscribers", 0)).append("\n");
                detailsText.append("   • Total Revenue: ").append(String.format("%,.2f", statistics.optDouble("total_revenue", 0)))
                          .append(" ").append(subInfo.getString("currency")).append("\n\n");
                
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Complete Subscription Details", detailsText.toString(), 700, 600);
                
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not parse subscription details: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            showErrorDialog("Error", "Could not load subscription details: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadSubscriptionDetailsTask").start();
    }

    private void showCompleteGroupSessionDetails(GroupClass groupClass) {
        showLoadingOverlay("Loading group class details...");
        
        Task<JSONObject> task = new Task<JSONObject>() {
            @Override
            protected JSONObject call() throws Exception {
                return getCompleteGroupSessionDetails(groupClass.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            
            try {
                JSONObject details = task.getValue();
                if (details == null) {
                    showErrorDialog("Error", "Could not load group class details");
                    return;
                }
                
                JSONObject sessionInfo = details.getJSONObject("session_info");
                JSONObject trainerInfo = details.getJSONObject("trainer_info");
                JSONArray activeMembers = details.getJSONArray("active_members");
                int attendanceToday = details.optInt("attendance_today", 0);
                
                StringBuilder detailsText = new StringBuilder();
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                detailsText.append("         GROUP CLASS DETAILS           \n");
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
                
                detailsText.append("📋 Class Information:\n");
                detailsText.append("   • ID: ").append(sessionInfo.getInt("id")).append("\n");
                detailsText.append("   • Name: ").append(sessionInfo.getString("name")).append("\n");
                detailsText.append("   • Specialty: ").append(sessionInfo.optString("specialty", "General")).append("\n");
                detailsText.append("   • Schedule: ").append(sessionInfo.optString("schedule_days", "N/A"))
                          .append(" at ").append(sessionInfo.optString("schedule_time", "N/A")).append("\n");
                detailsText.append("   • Price: ").append(String.format("%,.2f", sessionInfo.getDouble("price")))
                          .append(" ").append(sessionInfo.getString("currency")).append("\n");
                detailsText.append("   • Capacity: ").append(sessionInfo.getInt("current_participants"))
                          .append("/").append(sessionInfo.getInt("max_participants")).append("\n");
                detailsText.append("   • Available Spots: ").append(sessionInfo.optInt("available_spots", 0)).append("\n\n");
                
                detailsText.append("👨‍🏫 Trainer Information:\n");
                detailsText.append("   • Name: ").append(trainerInfo.getString("trainer_name")).append("\n");
                detailsText.append("   • Specialty: ").append(trainerInfo.optString("specialty", "General")).append("\n");
                detailsText.append("   • Phone: ").append(trainerInfo.optString("phone", "N/A")).append("\n");
                detailsText.append("   • Email: ").append(trainerInfo.optString("email", "N/A")).append("\n\n");
                
                detailsText.append("📊 Today's Attendance: ").append(attendanceToday).append("\n\n");
                
                if (activeMembers.length() > 0) {
                    detailsText.append("👥 Active Members (").append(activeMembers.length()).append("):\n");
                    for (int i = 0; i < Math.min(activeMembers.length(), 10); i++) {
                        JSONObject member = activeMembers.getJSONObject(i);
                        detailsText.append("   ").append(i + 1).append(". ").append(member.getString("member_name")).append("\n");
                        detailsText.append("      • Joined: ").append(member.getString("joined_date")).append("\n");
                        detailsText.append("      • Sessions: ").append(member.getInt("sessions_used"))
                                  .append("/").append(member.getInt("sessions_purchased"))
                                  .append(" (").append(member.getInt("remaining_sessions")).append(" left)\n");
                    }
                }
                
                detailsText.append("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Complete Group Class Details", detailsText.toString(), 700, 600);
                
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not parse group class details: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            showErrorDialog("Error", "Could not load group class details: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadGroupClassDetailsTask").start();
    }

    private void showCompleteEquipmentDetails(Equipment equipment) {
        showLoadingOverlay("Loading equipment details...");
        
        Task<JSONObject> task = new Task<JSONObject>() {
            @Override
            protected JSONObject call() throws Exception {
                return getCompleteEquipmentDetails(equipment.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            
            try {
                JSONObject details = task.getValue();
                if (details == null) {
                    showErrorDialog("Error", "Could not load equipment details");
                    return;
                }
                
                JSONObject equipmentInfo = details.getJSONObject("equipment_info");
                JSONArray subscriptionsIncluded = details.getJSONArray("subscriptions_included");
                int usageToday = details.optInt("usage_today", 0);
                
                StringBuilder detailsText = new StringBuilder();
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                detailsText.append("          EQUIPMENT DETAILS            \n");
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
                
                detailsText.append("⚙️ Equipment Information:\n");
                detailsText.append("   • ID: ").append(equipmentInfo.getInt("id")).append("\n");
                detailsText.append("   • Name: ").append(equipmentInfo.getString("name")).append("\n");
                detailsText.append("   • Status: ").append(equipmentInfo.getString("status")).append("\n");
                detailsText.append("   • Added: ").append(formatDateFromString(equipmentInfo.optString("added_date", ""))).append("\n");
                detailsText.append("   • Last Updated: ").append(formatDateFromString(equipmentInfo.optString("last_updated", ""))).append("\n\n");
                
                detailsText.append("📊 Today's Usage: ").append(usageToday).append(" times\n\n");
                
                if (subscriptionsIncluded.length() > 0) {
                    detailsText.append("📋 Included in Subscriptions:\n");
                    for (int i = 0; i < subscriptionsIncluded.length(); i++) {
                        JSONObject sub = subscriptionsIncluded.getJSONObject(i);
                        detailsText.append("   • ").append(sub.getString("subscription_name"))
                                  .append(" (").append(String.format("%,.2f", sub.getDouble("price")))
                                  .append(" ").append(sub.getString("currency")).append(")\n");
                    }
                }
                
                detailsText.append("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Complete Equipment Details", detailsText.toString(), 700, 500);
                
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not parse equipment details: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            showErrorDialog("Error", "Could not load equipment details: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadEquipmentDetailsTask").start();
    }

    // ========== Simple Detail Display Methods (للاحتفاظ بها للتقارير فقط) ==========

    private void showReportDetails(Report report) {
        String details = "Report #: " + report.getId() + "\n" +
                        "Date: " + report.getDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "\n" +
                        "Subject: " + report.getSubject() + "\n\n" +
                        "Description:\n" + report.getDescription() + "\n\n" +
                        "Status: " + (report.isRead() ? "✓ Read" : "○ Unread");
        DetailsDialog.show(primaryStage, "Report Details", details, 500, 550);
    }

    public static void main(String[] args) {
        launch(args);
    }
}