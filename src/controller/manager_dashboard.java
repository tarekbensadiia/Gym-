// ==================== ملف: controller/manager_dashboard.java (الكود الكامل مع إصلاح مشكلة النوع) ====================
package controller;

import controller.dialogs.*;
import controller.add_person.*;
import controller.manage_group_classes;

import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.animation.FadeTransition;
import javafx.util.Duration;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.util.Callback;
import javafx.event.EventHandler;
import javafx.event.Event;
import javafx.scene.input.MouseEvent;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class manager_dashboard extends BaseDashboard {

    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    private static final String SUPABASE_WEBSOCKET_URL = "wss://kbtxuiuxlkmqfrzybbma.supabase.co/realtime/v1";

    private SupabaseWebSocketClient webSocketClient;
    private boolean isWebSocketConnected = false;
    private ScheduledExecutorService webSocketReconnectScheduler;
    private ScheduledExecutorService connectionChecker;
    
    private ObservableList<Member> members = FXCollections.observableArrayList();
    private FilteredList<Member> filteredMembers;
    private TableView<Member> membersTable;
    
    private ObservableList<Admin> admins = FXCollections.observableArrayList();
    private FilteredList<Admin> filteredAdmins;
    private TableView<Admin> adminsTable;
    
    private ObservableList<Receptionist> receptionists = FXCollections.observableArrayList();
    private FilteredList<Receptionist> filteredReceptionists;
    private TableView<Receptionist> receptionistsTable;
    
    private ObservableList<Trainer> trainers = FXCollections.observableArrayList();
    private FilteredList<Trainer> filteredTrainers;
    private TableView<Trainer> trainersTable;
    
    private ObservableList<CleaningStaff> cleaningStaff = FXCollections.observableArrayList();
    private FilteredList<CleaningStaff> filteredCleaningStaff;
    private TableView<CleaningStaff> cleaningStaffTable;
    
    private ObservableList<Observer> observers = FXCollections.observableArrayList();
    private FilteredList<Observer> filteredObservers;
    private TableView<Observer> observersTable;
    
    private ObservableList<OtherStaff> otherStaff = FXCollections.observableArrayList();
    private FilteredList<OtherStaff> filteredOtherStaff;
    private TableView<OtherStaff> otherStaffTable;
    
    private ObservableList<GymSubscription> subscriptions = FXCollections.observableArrayList();
    private FilteredList<GymSubscription> filteredSubscriptions;
    private TableView<GymSubscription> subscriptionsTable;
    
    private ObservableList<GroupClass> groupClasses = FXCollections.observableArrayList();
    private FilteredList<GroupClass> filteredGroupClasses;
    private TableView<GroupClass> groupClassesTable;
    
    private ObservableList<Equipment> equipments = FXCollections.observableArrayList();
    private FilteredList<Equipment> filteredEquipments;
    private TableView<Equipment> equipmentsTable;
    
    private ObservableList<Report> reports = FXCollections.observableArrayList();
    private FilteredList<Report> filteredReports;
    private TableView<Report> reportsTable;
    
    private ObservableList<Attendance> attendances = FXCollections.observableArrayList();
    private FilteredList<Attendance> filteredAttendances;
    private TableView<Attendance> attendanceTable;
    
    private ObservableList<IncomeEntry> incomeEntries = FXCollections.observableArrayList();
    private FilteredList<IncomeEntry> filteredIncomeEntries;
    private TableView<IncomeEntry> incomeTable;
    private VBox totalsBox;
    
    private ObservableList<LogEntry> logEntries = FXCollections.observableArrayList();
    private FilteredList<LogEntry> filteredLogEntries;
    private TableView<LogEntry> currentLogsTable;
    
    // عناصر القائمة الجانبية للإشعارات
    private Label reportsMenuItem;
    private Circle reportsNotificationDot;
    private VBox employeesSubMenu;
    private VBox logsSubMenu;
    
    // متغير لتتبع الجدول الحالي المعروض
    private String currentView = "attendance";
    
    // مجموعات لتخزين أسماء المستخدمين حسب دورهم
    private Set<String> adminNames = new HashSet<>();
    private Set<String> receptionistNames = new HashSet<>();
    
    // خرائط لتخزين أسماء الكيانات المختلفة
    private Map<Integer, String> memberNamesMap = new HashMap<>();
    private Map<Integer, String> trainerNamesMap = new HashMap<>();
    private Map<Integer, String> cleaningStaffNamesMap = new HashMap<>();
    private Map<Integer, String> observerNamesMap = new HashMap<>();
    private Map<Integer, String> otherStaffNamesMap = new HashMap<>();
    private Map<Integer, String> adminNamesMap = new HashMap<>();
    private Map<Integer, String> receptionistNamesMap = new HashMap<>();
    private Map<Integer, String> subscriptionNamesMap = new HashMap<>();
    private Map<Integer, String> groupClassNamesMap = new HashMap<>();
    private Map<Integer, String> equipmentNamesMap = new HashMap<>();
    
    // ========== خرائط لاشتراكات المشتركين ==========
    private Map<Integer, String> memberSubscriptionMap = new HashMap<>();
    private Map<Integer, String> memberGroupSessionMap = new HashMap<>();

    // ========== Inner Data Classes ==========

    public static class Member {
        private int id; private String fullName; private LocalDate birthDate;
        private String phone; private String guardianPhone; private String email;
        
        public Member(int id, String fullName, LocalDate birthDate, String phone, String guardianPhone, String email) {
            this.id = id; this.fullName = fullName; this.birthDate = birthDate;
            this.phone = phone; this.guardianPhone = guardianPhone; this.email = email;
        }
        
        public String getDetails() {
            return "Name: " + fullName + "\nBirth Date: " + (birthDate != null ? birthDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "N/A") +
                   "\nPhone: " + phone + "\nGuardian Phone: " + guardianPhone + "\nEmail: " + email;
        }
        
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getGuardianPhone() { return guardianPhone; }
        public String getEmail() { return email; }
    }

    public static class Admin {
        private int id; private String fullName; private LocalDate birthDate;
        private String phone; private String email; private String username; private String password;
        
        public Admin(int id, String fullName, LocalDate birthDate, String phone, 
                    String email, String username, String password) {
            this.id = id; this.fullName = fullName; this.birthDate = birthDate;
            this.phone = phone; this.email = email;
            this.username = username; this.password = password;
        }
        
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getEmail() { return email; }
        public String getUsername() { return username; }
        public String getPassword() { return password; }
    }

    public static class Receptionist {
        private int id; private String fullName; private LocalDate birthDate;
        private String phone; private String email; private String username; private String password;
        private String workDays; private String workHours;
        
        public Receptionist(int id, String fullName, LocalDate birthDate, String phone, 
                           String email, String username, String password, 
                           String workDays, String workHours) {
            this.id = id; this.fullName = fullName; this.birthDate = birthDate;
            this.phone = phone; this.email = email;
            this.username = username; this.password = password;
            this.workDays = workDays; this.workHours = workHours;
        }
        
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getEmail() { return email; }
        public String getUsername() { return username; }
        public String getPassword() { return password; }
        public String getWorkDays() { return workDays; }
        public String getWorkHours() { return workHours; }
    }

    public static class Trainer {
        private int id; private String fullName; private LocalDate birthDate;
        private String phone; private String guardianPhone; private String email; private String specialty;
        
        public Trainer(int id, String fullName, LocalDate birthDate, String phone, String guardianPhone, 
                      String email, String specialty) {
            this.id = id; this.fullName = fullName; this.birthDate = birthDate;
            this.phone = phone; this.guardianPhone = guardianPhone; this.email = email; 
            this.specialty = specialty;
        }
        
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getGuardianPhone() { return guardianPhone; }
        public String getEmail() { return email; }
        public String getSpecialty() { return specialty; }
    }

    public static class CleaningStaff {
        private int id; private String fullName; private LocalDate birthDate;
        private String phone; private String guardianPhone; private String email; private String workDays;
        private String workHours;
        
        public CleaningStaff(int id, String fullName, LocalDate birthDate, String phone, String guardianPhone, 
                            String email, String workDays, String workHours) {
            this.id = id; this.fullName = fullName; this.birthDate = birthDate;
            this.phone = phone; this.guardianPhone = guardianPhone; this.email = email;
            this.workDays = workDays; this.workHours = workHours;
        }
        
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getGuardianPhone() { return guardianPhone; }
        public String getEmail() { return email; }
        public String getWorkDays() { return workDays; }
        public String getWorkHours() { return workHours; }
    }

    public static class Observer {
        private int id; private String fullName; private LocalDate birthDate;
        private String phone; private String guardianPhone; private String email; private String workDays;
        private String workHours;
        
        public Observer(int id, String fullName, LocalDate birthDate, String phone, String guardianPhone, 
                        String email, String workDays, String workHours) {
            this.id = id; this.fullName = fullName; this.birthDate = birthDate;
            this.phone = phone; this.guardianPhone = guardianPhone; this.email = email;
            this.workDays = workDays; this.workHours = workHours;
        }
        
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getGuardianPhone() { return guardianPhone; }
        public String getEmail() { return email; }
        public String getWorkDays() { return workDays; }
        public String getWorkHours() { return workHours; }
    }

    public static class OtherStaff {
        private int id; private String fullName; private LocalDate birthDate;
        private String phone; private String guardianPhone; private String email; private String jobTitle;
        private String workDays; private String workHours;
        
        public OtherStaff(int id, String fullName, LocalDate birthDate, String phone, String guardianPhone, 
                         String email, String jobTitle, String workDays, String workHours) {
            this.id = id; this.fullName = fullName; this.birthDate = birthDate;
            this.phone = phone; this.guardianPhone = guardianPhone; this.email = email; this.jobTitle = jobTitle;
            this.workDays = workDays; this.workHours = workHours;
        }
        
        public int getId() { return id; }
        public String getFullName() { return fullName; }
        public LocalDate getBirthDate() { return birthDate; }
        public String getPhone() { return phone; }
        public String getGuardianPhone() { return guardianPhone; }
        public String getEmail() { return email; }
        public String getJobTitle() { return jobTitle; }
        public String getWorkDays() { return workDays; }
        public String getWorkHours() { return workHours; }
    }

    public static class GymSubscription {
        private int id; 
        private String name; 
        private String duration; 
        private String price; 
        private String sessions;
        private String machines;
        private String currency;
        
        public GymSubscription(int id, String name, String duration, String price, String sessions, String machines, String currency) {
            this.id = id; 
            this.name = name; 
            this.duration = duration; 
            this.price = price; 
            this.sessions = sessions;
            this.machines = machines;
            this.currency = currency;
        }
        
        public int getId() { return id; }
        public String getName() { return name; }
        public String getDuration() { return duration; }
        public String getPrice() { return price; }
        public String getSessions() { return sessions; }
        public String getMachines() { return machines; }
        public String getCurrency() { return currency; }
    }

    public static class GroupClass {
        private int id; private String className; private String trainerName; private String specialty;
        private String price; private String days; private String time;
        
        public GroupClass(int id, String className, String trainerName, String specialty, 
                         String price, String days, String time) {
            this.id = id; 
            this.className = className; 
            this.trainerName = trainerName; 
            this.specialty = specialty;
            this.price = price; 
            this.days = days; 
            this.time = time;
        }
        
        public int getId() { return id; }
        public String getClassName() { return className; }
        public String getTrainerName() { return trainerName; }
        public String getSpecialty() { return specialty; }
        public String getPrice() { return price; }
        public String getDays() { return days; }
        public String getTime() { return time; }
    }

    public static class Equipment {
        private int id; private String name; private String status;
        
        public Equipment(int id, String name, String status) {
            this.id = id; this.name = name; this.status = status;
        }
        
        public int getId() { return id; }
        public String getName() { return name; }
        public String getStatus() { return status; }
    }

    public static class Report {
        private int id; private LocalDate date; private String subject; private String description; private boolean isRead;
        private String reporterName;
        
        public Report(int id, LocalDate date, String subject, String description, boolean isRead, String reporterName) {
            this.id = id; this.date = date; this.subject = subject; this.description = description; this.isRead = isRead;
            this.reporterName = reporterName;
        }
        
        public int getId() { return id; }
        public LocalDate getDate() { return date; }
        public String getSubject() { return subject; }
        public String getDescription() { return description; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public String getReporterName() { return reporterName; }
    }

    public static class Attendance {
        private int id; private String name; private LocalDate date; private String type;
        private String entryTime; private String exitTime; private boolean stillPresent;
        
        public Attendance(int id, String name, String type, String entryTime, String exitTime, boolean stillPresent) {
            this.id = id;
            this.name = name;
            this.date = LocalDate.now();
            this.type = type;
            this.entryTime = entryTime;
            this.exitTime = exitTime;
            this.stillPresent = stillPresent;
        }
        
        public int getId() { return id; }
        public String getName() { return name; }
        public LocalDate getDate() { return date; }
        public String getType() { return type; }
        public String getEntryTime() { return entryTime; }
        public String getExitTime() { return exitTime; }
        public boolean isStillPresent() { return stillPresent; }
        public void setDate(LocalDate date) { this.date = date; }
    }

    public static class IncomeEntry {
        private int id; 
        private double amount; 
        private String currency; 
        private LocalDate date;
        private String subscriptionName;
        
        public IncomeEntry(int id, double amount, String currency, LocalDate date, String subscriptionName) {
            this.id = id; 
            this.amount = amount; 
            this.currency = currency; 
            this.date = date;
            this.subscriptionName = subscriptionName;
        }
        
        public int getId() { return id; }
        public double getAmount() { return amount; }
        public String getCurrency() { return currency; }
        public LocalDate getDate() { return date; }
        public String getSubscriptionName() { return subscriptionName; }
        
        public String getFormattedAmount() {
            return String.format("%.2f %s", amount, currency);
        }
    }

    public static class LogEntry {
        private int id; 
        private String operatorName;
        private String actionType;
        private String targetTable;
        private int targetId;
        private String targetName;
        private LocalDateTime actionTime;
        
        public LogEntry(int id, String operatorName, String actionType, String targetTable, 
                       int targetId, String targetName, LocalDateTime actionTime) {
            this.id = id;
            this.operatorName = operatorName;
            this.actionType = actionType;
            this.targetTable = targetTable;
            this.targetId = targetId;
            this.targetName = targetName;
            this.actionTime = actionTime;
        }
        
        public int getId() { return id; }
        public String getOperatorName() { return operatorName; }
        public String getActionType() { return actionType; }
        public String getTargetTable() { return targetTable; }
        public int getTargetId() { return targetId; }
        public String getTargetName() { return targetName; }
        public LocalDateTime getActionTime() { return actionTime; }
        
        public String getFormattedActionTime() {
            return actionTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        
        public String getFormattedActionType() {
            String[] parts = actionType.split("_");
            StringBuilder formatted = new StringBuilder();
            for (String part : parts) {
                if (part.length() > 0) {
                    formatted.append(part.charAt(0)).append(part.substring(1).toLowerCase()).append(" ");
                }
            }
            return formatted.toString().trim();
        }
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
                "persons", "attendance", "payments", "reports", "work_schedule"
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
                    
                    if ("postgres_changes".equals(event)) {
                        JSONObject payload = json.optJSONObject("payload");
                        if (payload != null) {
                            JSONObject data = payload.optJSONObject("data");
                            if (data != null) {
                                String table = data.optString("table", "");
                                String type = data.optString("type", "");
                                
                                JSONObject record = data.optJSONObject("record");
                                JSONObject oldRecord = data.optJSONObject("old_record");
                                
                                if ("activity_logs".equals(table)) {
                                    javafx.application.Platform.runLater(() -> {
                                        refreshActivityLogs();
                                    });
                                } else {
                                    try { Thread.sleep(300); } catch (InterruptedException e) {}
                                    
                                    javafx.application.Platform.runLater(() -> {
                                        handleRealtimeUpdate(table, type, record, oldRecord);
                                    });
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Error processing WebSocket message: " + e.getMessage());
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
                refreshMembers();
                break;
                
            case "users":
                refreshAdmins();
                refreshReceptionists();
                break;
                
            case "employees":
                refreshTrainers();
                refreshCleaningStaff();
                refreshObservers();
                refreshOtherStaff();
                break;
                
            case "group_sessions":
                refreshGroupClasses();
                break;
                
            case "machines":
                refreshEquipments();
                break;
                
            case "subscriptions":
                refreshSubscriptions();
                break;
                
            case "member_subscription":
                refreshMembers();
                refreshSubscriptions();
                loadMemberSubscriptionsAsync();
                break;
                
            case "member_group_sessions":
                refreshMembers();
                refreshGroupClasses();
                loadMemberGroupSessionsAsync();
                break;
                
            case "attendance":
                refreshAttendance();
                break;
                
            case "payments":
                refreshIncome();
                break;
                
            case "reports":
                refreshReports();
                break;
                
            case "work_schedule":
                refreshTrainers();
                refreshCleaningStaff();
                refreshObservers();
                refreshOtherStaff();
                refreshAdmins();
                refreshReceptionists();
                break;
                
            default:
                System.out.println("⚠️ Unhandled table for real-time update: " + table);
        }
        
        refreshActivityLogs();
    }
    
    // ========== دوال التحديث لكل جدول ==========
    
    private void refreshMembers() {
        System.out.println("🔄 Refreshing members table...");
        loadSubscribersAsync();
        if ("members".equals(currentView) && membersTable != null) {
            membersTable.refresh();
        }
    }
    
    private void refreshAdmins() {
        System.out.println("🔄 Refreshing admins table...");
        loadAdminsAsync();
        if ("admins".equals(currentView) && adminsTable != null) {
            adminsTable.refresh();
        }
    }
    
    private void refreshReceptionists() {
        System.out.println("🔄 Refreshing receptionists table...");
        loadReceptionistsAsync();
        if ("receptionists".equals(currentView) && receptionistsTable != null) {
            receptionistsTable.refresh();
        }
    }
    
    private void refreshTrainers() {
        System.out.println("🔄 Refreshing trainers table...");
        loadTrainersAsync();
        if ("trainers".equals(currentView) && trainersTable != null) {
            trainersTable.refresh();
        }
    }
    
    private void refreshCleaningStaff() {
        System.out.println("🔄 Refreshing cleaning staff table...");
        loadEmployeesAsync();
        if ("cleaning".equals(currentView) && cleaningStaffTable != null) {
            cleaningStaffTable.refresh();
        }
    }
    
    private void refreshObservers() {
        System.out.println("🔄 Refreshing observers table...");
        loadEmployeesAsync();
        if ("observers".equals(currentView) && observersTable != null) {
            observersTable.refresh();
        }
    }
    
    private void refreshOtherStaff() {
        System.out.println("🔄 Refreshing other staff table...");
        loadEmployeesAsync();
        if ("other".equals(currentView) && otherStaffTable != null) {
            otherStaffTable.refresh();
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
        loadGroupSessionsAsync();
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
    
    private void refreshActivityLogs() {
        System.out.println("🔄 Refreshing activity logs table...");
        loadActivityLogsAsync();
        if (currentLogsTable != null) {
            currentLogsTable.refresh();
        }
    }
    
    private void refreshAttendance() {
        System.out.println("🔄 Refreshing attendance table...");
        loadAttendanceAsync();
        if ("attendance".equals(currentView) && attendanceTable != null) {
            attendanceTable.refresh();
        }
    }
    
    private void refreshIncome() {
        System.out.println("🔄 Refreshing income table...");
        loadIncomeAsync();
        if ("income".equals(currentView) && incomeTable != null) {
            incomeTable.refresh();
        }
    }
    
    private void refreshReports() {
        System.out.println("🔄 Refreshing reports table...");
        loadReportsAsync();
        if ("reports".equals(currentView) && reportsTable != null) {
            reportsTable.refresh();
        }
    }

    // ========== Manager Dashboard Specific Methods ==========

    @Override
    protected String getDashboardTitle() {
        return "Manager Dashboard";
    }

    @Override
    protected String getUserRole() {
        return "Manager";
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

        Label attendanceItem = createMenuItem("Attendance", "attendance", createIconFromText("📋"));
        attendanceItem.setOnMouseClicked(e -> { selectMenuItem(attendanceItem); showAttendanceTable(); });
        
        Label adminItem = createMenuItem("Admins", "admins", createIconFromText("👤"));
        adminItem.setOnMouseClicked(e -> { selectMenuItem(adminItem); showAdminsTable(); });
        
        Label membersItem = createMenuItem("Members", "members", createIconFromText("👥"));
        membersItem.setOnMouseClicked(e -> { selectMenuItem(membersItem); showMembersTable(); });
        
        Label subscriptionsItem = createMenuItem("Subscriptions", "subscriptions", createIconFromText("📋"));
        subscriptionsItem.setOnMouseClicked(e -> { selectMenuItem(subscriptionsItem); showSubscriptionsTable(); });
        
        Label groupClassesItem = createMenuItem("Group Classes", "groupClasses", createIconFromText("👥"));
        groupClassesItem.setOnMouseClicked(e -> { selectMenuItem(groupClassesItem); showGroupClassesTable(); });
        
        Label equipmentsItem = createMenuItem("Equipment", "equipments", createIconFromText("🏋️"));
        equipmentsItem.setOnMouseClicked(e -> { selectMenuItem(equipmentsItem); showEquipmentsTable(); });
        
        Label employeesItem = createMenuItem("Employees", "employees", createIconFromText("👔"));
        
        employeesSubMenu = new VBox(3);
        employeesSubMenu.setPadding(new Insets(0, 0, 0, 30));
        employeesSubMenu.setVisible(false);
        employeesSubMenu.setManaged(false);
        employeesSubMenu.getStyleClass().add("sub-menu");
        
        Label receptionistsItem = createSubMenuItem("Receptionists", "receptionists");
        Label trainersItem = createSubMenuItem("Trainers", "trainers");
        Label cleaningItem = createSubMenuItem("Cleaning Staff", "cleaning");
        Label observersItem = createSubMenuItem("Observers", "observers");
        Label otherItem = createSubMenuItem("Other Staff", "other");
        
        receptionistsItem.setOnMouseClicked(e -> { 
            selectSubMenuItem(receptionistsItem); 
            showReceptionistsTable(); 
        });
        
        trainersItem.setOnMouseClicked(e -> { 
            selectSubMenuItem(trainersItem); 
            showTrainersTable(); 
        });
        
        cleaningItem.setOnMouseClicked(e -> { 
            selectSubMenuItem(cleaningItem); 
            showCleaningStaffTable(); 
        });
        
        observersItem.setOnMouseClicked(e -> { 
            selectSubMenuItem(observersItem); 
            showObserversTable(); 
        });
        
        otherItem.setOnMouseClicked(e -> { 
            selectSubMenuItem(otherItem); 
            showOtherStaffTable(); 
        });
        
        employeesSubMenu.getChildren().addAll(receptionistsItem, trainersItem, cleaningItem, observersItem, otherItem);
        
        employeesItem.setOnMouseClicked(e -> {
            selectMenuItem(employeesItem);
            // إغلاق القائمة الأخرى إذا كانت مفتوحة
            logsSubMenu.setVisible(false);
            logsSubMenu.setManaged(false);
            toggleSubMenu(employeesSubMenu);
            if (employeesSubMenu.isVisible()) {
                showReceptionistsTable();
                selectSubMenuItem(receptionistsItem);
            }
        });

        reportsMenuItem = createMenuItem("Reports", "reports", createIconFromText("📊"));
        
        HBox reportsContainer = new HBox(10);
        reportsContainer.setAlignment(Pos.CENTER_LEFT);
        reportsContainer.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(reportsMenuItem, Priority.ALWAYS);
        
        reportsNotificationDot = new Circle(4, RED_NEUTRAL);
        reportsNotificationDot.setVisible(false);
        
        reportsContainer.getChildren().addAll(reportsMenuItem, reportsNotificationDot);
        
        reportsContainer.setOnMouseClicked(e -> { 
            // إغلاق القوائم الفرعية الأخرى
            employeesSubMenu.setVisible(false);
            employeesSubMenu.setManaged(false);
            logsSubMenu.setVisible(false);
            logsSubMenu.setManaged(false);
            selectMenuItem(reportsMenuItem);
            showReportsLog(); 
        });

        Label incomeItem = createMenuItem("Income", "income", createIconFromText("💰"));
        incomeItem.setOnMouseClicked(e -> { selectMenuItem(incomeItem); showIncomeTable(); });

        Label logsItem = createMenuItem("Operation Logs", "logs", createIconFromText("📝"));
        
        logsSubMenu = new VBox(3);
        logsSubMenu.setPadding(new Insets(0, 0, 0, 30));
        logsSubMenu.setVisible(false);
        logsSubMenu.setManaged(false);
        logsSubMenu.getStyleClass().add("sub-menu");
        
        Label adminLogsItem = createSubMenuItem("Admins", "adminLogs");
        Label receptionistLogsItem = createSubMenuItem("Receptionists", "receptionistLogs");
        
        adminLogsItem.setOnMouseClicked(e -> { selectSubMenuItem(adminLogsItem); showAdminLogs(); });
        receptionistLogsItem.setOnMouseClicked(e -> { selectSubMenuItem(receptionistLogsItem); showReceptionistLogs(); });
        
        logsSubMenu.getChildren().addAll(adminLogsItem, receptionistLogsItem);
        
        logsItem.setOnMouseClicked(e -> {
            selectMenuItem(logsItem);
            // إغلاق القائمة الأخرى إذا كانت مفتوحة
            employeesSubMenu.setVisible(false);
            employeesSubMenu.setManaged(false);
            toggleSubMenu(logsSubMenu);
            if (logsSubMenu.isVisible()) {
                showAdminLogs();
                selectSubMenuItem(adminLogsItem);
            }
        });

        menuItems.getChildren().addAll(
            attendanceItem, adminItem, membersItem, subscriptionsItem, 
            groupClassesItem, equipmentsItem, employeesItem, employeesSubMenu,
            reportsContainer, incomeItem, logsItem, logsSubMenu
        );

        // ========== إضافة مستمع لإغلاق القوائم الفرعية عند النقر على أي عنصر آخر في القائمة الرئيسية ==========
        for (Node item : menuItems.getChildren()) {
            if (item instanceof Label) {
                Label labelItem = (Label) item;
                // نتخطى العناصر التي تفتح قوائم فرعية
                if (labelItem != employeesItem && labelItem != logsItem) {
                    // حفظ الإجراء الأصلي
                    EventHandler<? super MouseEvent> originalHandler = labelItem.getOnMouseClicked();
                    
                    labelItem.setOnMouseClicked(e -> {
                        // إغلاق جميع القوائم الفرعية
                        employeesSubMenu.setVisible(false);
                        employeesSubMenu.setManaged(false);
                        logsSubMenu.setVisible(false);
                        logsSubMenu.setManaged(false);
                        
                        // تنفيذ الإجراء الأصلي
                        if (originalHandler != null) {
                            originalHandler.handle(e);
                        }
                    });
                }
            } else if (item instanceof HBox) {
                // معالجة عنصر التقارير (HBox)
                HBox hboxItem = (HBox) item;
                if (hboxItem == reportsContainer) {
                    EventHandler<? super MouseEvent> originalHandler = hboxItem.getOnMouseClicked();
                    
                    hboxItem.setOnMouseClicked(e -> {
                        // إغلاق جميع القوائم الفرعية
                        employeesSubMenu.setVisible(false);
                        employeesSubMenu.setManaged(false);
                        logsSubMenu.setVisible(false);
                        logsSubMenu.setManaged(false);
                        
                        // تنفيذ الإجراء الأصلي
                        if (originalHandler != null) {
                            originalHandler.handle(e);
                        }
                    });
                }
            }
        }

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

    private void handleWindowClose(WindowEvent event) {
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
                updateMessage("Loading subscribers...");
                loadSubscribersAsync();
                
                updateMessage("Loading trainers...");
                loadTrainersAsync();
                
                updateMessage("Loading receptionists...");
                loadReceptionistsAsync();
                
                updateMessage("Loading employees...");
                loadEmployeesAsync();
                
                updateMessage("Loading admins...");
                loadAdminsAsync();
                
                updateMessage("Loading group sessions...");
                loadGroupSessionsAsync();
                
                updateMessage("Loading machines...");
                loadMachinesAsync();
                
                updateMessage("Loading subscriptions...");
                loadSubscriptionsAsync();
                
                updateMessage("Loading member subscriptions...");
                loadMemberSubscriptionsAsync();
                
                updateMessage("Loading member group sessions...");
                loadMemberGroupSessionsAsync();
                
                updateMessage("Loading reports...");
                loadReportsAsync();
                
                updateMessage("Loading income...");
                loadIncomeAsync();
                
                updateMessage("Loading attendance...");
                loadAttendanceAsync();
                
                updateMessage("Loading activity logs...");
                loadActivityLogsAsync();
                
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
            Label attendanceItem = (Label) sidebar.lookup("#attendance");
            if (attendanceItem != null) {
                selectMenuItem(attendanceItem);
                showAttendanceTable();
            }
        });
        
        loadDataTask.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = loadDataTask.getException();
            showErrorDialog("Database Error", "Could not load data: " + ex.getMessage());
        });
        
        new Thread(loadDataTask, "LoadAllDataTask").start();
    }

    @Override
    protected void refreshCurrentView() {
        // تم إزالة زر التحديث اليدوي - يعتمد على التحديث التلقائي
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
        
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("apikey", SUPABASE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        
        try (java.io.OutputStream os = conn.getOutputStream()) {
            os.write(params.toString().getBytes());
            os.flush();
        }
        
        int responseCode = conn.getResponseCode();
        System.out.println("RPC response code for " + functionName + ": " + responseCode);
        
        if (responseCode == 200 || responseCode == 201) {
            try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(conn.getInputStream()))) {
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
            try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(conn.getErrorStream()))) {
                StringBuilder error = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    error.append(line);
                }
                throw new Exception("RPC call failed with code " + responseCode + ": " + error.toString());
            }
        }
    }
    
    // ========== دوال RPC الجديدة للتفاصيل الكاملة ==========
    
    protected JSONObject getCompleteMemberDetails(int subscriberId) throws Exception {
        JSONObject params = new JSONObject();
        params.put("p_subscriber_id", subscriberId);
        return callRPC("get_complete_member_details", params);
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

    // ========== دوال جلب البيانات (كلها RPC) ==========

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
                    
                    tempList.add(new Member(id, fullName, birthDate, phone, guardianPhone, email));
                }
                
                javafx.application.Platform.runLater(() -> {
                    members.setAll(tempList);
                    
                    memberNamesMap.clear();
                    for (Member member : tempList) {
                        memberNamesMap.put(member.getId(), member.getFullName());
                    }
                    
                    if (filteredMembers == null) {
                        filteredMembers = new FilteredList<>(members, p -> true);
                    }
                    if (membersTable != null) {
                        membersTable.setItems(filteredMembers);
                        membersTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " مشترك");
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

    private void loadTrainersAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                params.put("p_job_type", "trainer");
                
                JSONArray results = callRPCArray("get_employees_by_type", params);
                
                List<Trainer> tempList = new ArrayList<>();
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
                    String specialty = row.optString("specialty", "");
                    
                    tempList.add(new Trainer(id, fullName, birthDate, phone, guardianPhone, email, specialty));
                }
                
                javafx.application.Platform.runLater(() -> {
                    trainers.setAll(tempList);
                    
                    trainerNamesMap.clear();
                    for (Trainer trainer : tempList) {
                        trainerNamesMap.put(trainer.getId(), trainer.getFullName());
                    }
                    
                    if (filteredTrainers == null) {
                        filteredTrainers = new FilteredList<>(trainers, p -> true);
                    }
                    if (trainersTable != null) {
                        trainersTable.setItems(filteredTrainers);
                        trainersTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " مدرب");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading trainers: " + ex.getMessage());
        });
        
        new Thread(task, "LoadTrainersTask").start();
    }

    private void loadReceptionistsAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_users_with_details", params);
                
                List<Receptionist> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    if (!"receptionist".equals(row.optString("role"))) {
                        continue;
                    }
                    
                    int id = row.getInt("id");
                    String fullName = row.optString("full_name", "");
                    String birthDateStr = row.optString("birth_date", null);
                    LocalDate birthDate = null;
                    if (birthDateStr != null && !birthDateStr.equals("null") && !birthDateStr.isEmpty()) {
                        birthDate = LocalDate.parse(birthDateStr);
                    }
                    String phone = row.optString("phone", "");
                    String email = row.optString("email", "");
                    String username = row.optString("username", "");
                    String password = row.optString("password", "");
                    
                    String workDays = "";
                    String workHours = "";
                    
                    if (row.has("work_days") && !row.isNull("work_days")) {
                        Object workDaysObj = row.get("work_days");
                        if (workDaysObj instanceof JSONArray) {
                            JSONArray daysArray = (JSONArray) workDaysObj;
                            List<String> dayList = new ArrayList<>();
                            for (int j = 0; j < daysArray.length(); j++) {
                                dayList.add(daysArray.getString(j));
                            }
                            workDays = String.join(", ", dayList);
                        } else if (workDaysObj instanceof String) {
                            workDays = (String) workDaysObj;
                        }
                    }
                    
                    if (row.has("work_hours") && !row.isNull("work_hours")) {
                        workHours = row.optString("work_hours", "");
                    }
                    
                    tempList.add(new Receptionist(id, fullName, birthDate, phone, email, 
                                                username, password, workDays, workHours));
                }
                
                javafx.application.Platform.runLater(() -> {
                    receptionists.setAll(tempList);
                    
                    receptionistNames.clear();
                    receptionistNamesMap.clear();
                    for (Receptionist rec : tempList) {
                        receptionistNames.add(rec.getFullName());
                        receptionistNamesMap.put(rec.getId(), rec.getFullName());
                    }
                    
                    if (filteredReceptionists == null) {
                        filteredReceptionists = new FilteredList<>(receptionists, p -> true);
                    }
                    if (receptionistsTable != null) {
                        receptionistsTable.setItems(filteredReceptionists);
                        receptionistsTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " مستقبل");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading receptionists: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadReceptionistsTask").start();
    }

    private void loadEmployeesAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_all_employees_with_details", params);
                
                List<Trainer> trainerTemp = new ArrayList<>();
                List<CleaningStaff> cleaningTemp = new ArrayList<>();
                List<Observer> observerTemp = new ArrayList<>();
                List<OtherStaff> otherTemp = new ArrayList<>();
                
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
                    String jobType = row.optString("job_type", "UNKNOWN");
                    
                    String workDays = "";
                    if (row.has("work_days") && !row.isNull("work_days")) {
                        try {
                            JSONArray daysArray = row.getJSONArray("work_days");
                            List<String> dayList = new ArrayList<>();
                            for (int j = 0; j < daysArray.length(); j++) {
                                dayList.add(daysArray.getString(j));
                            }
                            workDays = String.join(", ", dayList);
                        } catch (Exception e) {
                            workDays = row.optString("work_days", "");
                        }
                    }
                    
                    String workHours = row.optString("work_hours", "");
                    
                    if ("trainer".equalsIgnoreCase(jobType)) {
                        String specialty = row.optString("specialty", "");
                        trainerTemp.add(new Trainer(id, fullName, birthDate, phone, guardianPhone, email, specialty));
                    }
                    else if ("cleaning".equalsIgnoreCase(jobType)) {
                        cleaningTemp.add(new CleaningStaff(id, fullName, birthDate, phone, guardianPhone, email,
                                                           workDays, workHours));
                    }
                    else if ("observer".equalsIgnoreCase(jobType)) {
                        observerTemp.add(new Observer(id, fullName, birthDate, phone, guardianPhone, email,
                                                       workDays, workHours));
                    }
                    else {
                        otherTemp.add(new OtherStaff(id, fullName, birthDate, phone, guardianPhone, email,
                                                      jobType, workDays, workHours));
                    }
                }
                
                javafx.application.Platform.runLater(() -> {
                    trainers.setAll(trainerTemp);
                    cleaningStaff.setAll(cleaningTemp);
                    observers.setAll(observerTemp);
                    otherStaff.setAll(otherTemp);
                    
                    trainerNamesMap.clear();
                    for (Trainer trainer : trainerTemp) {
                        trainerNamesMap.put(trainer.getId(), trainer.getFullName());
                    }
                    
                    cleaningStaffNamesMap.clear();
                    for (CleaningStaff staff : cleaningTemp) {
                        cleaningStaffNamesMap.put(staff.getId(), staff.getFullName());
                    }
                    
                    observerNamesMap.clear();
                    for (Observer observer : observerTemp) {
                        observerNamesMap.put(observer.getId(), observer.getFullName());
                    }
                    
                    otherStaffNamesMap.clear();
                    for (OtherStaff staff : otherTemp) {
                        otherStaffNamesMap.put(staff.getId(), staff.getFullName());
                    }
                    
                    filteredTrainers = new FilteredList<>(trainers, p -> true);
                    filteredCleaningStaff = new FilteredList<>(cleaningStaff, p -> true);
                    filteredObservers = new FilteredList<>(observers, p -> true);
                    filteredOtherStaff = new FilteredList<>(otherStaff, p -> true);
                    
                    if (trainersTable != null) trainersTable.setItems(filteredTrainers);
                    if (cleaningStaffTable != null) cleaningStaffTable.setItems(filteredCleaningStaff);
                    if (observersTable != null) observersTable.setItems(filteredObservers);
                    if (otherStaffTable != null) otherStaffTable.setItems(filteredOtherStaff);
                    
                    System.out.println("✅ تم تحميل " + trainerTemp.size() + " مدرب, " + 
                                     cleaningTemp.size() + " تنظيف, " + 
                                     observerTemp.size() + " مراقب, " + 
                                     otherTemp.size() + " موظفين آخرين");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading employees: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadEmployeesTask").start();
    }

    private void loadAdminsAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_users_with_details", params);
                
                List<Admin> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    String role = row.optString("role", "");
                    if (!"admin".equals(role) && !"manager".equals(role)) {
                        continue;
                    }
                    
                    int id = row.getInt("id");
                    String fullName = row.optString("full_name", "");
                    String birthDateStr = row.optString("birth_date", null);
                    LocalDate birthDate = null;
                    if (birthDateStr != null && !birthDateStr.equals("null") && !birthDateStr.isEmpty()) {
                        birthDate = LocalDate.parse(birthDateStr);
                    }
                    String phone = row.optString("phone", "");
                    String email = row.optString("email", "");
                    String username = row.optString("username", "");
                    String password = row.optString("password", "");
                    
                    tempList.add(new Admin(id, fullName, birthDate, phone, email, username, password));
                }
                
                javafx.application.Platform.runLater(() -> {
                    admins.setAll(tempList);
                    
                    adminNames.clear();
                    adminNamesMap.clear();
                    for (Admin admin : tempList) {
                        adminNames.add(admin.getFullName());
                        adminNamesMap.put(admin.getId(), admin.getFullName());
                    }
                    
                    if (filteredAdmins == null) {
                        filteredAdmins = new FilteredList<>(admins, p -> true);
                    }
                    if (adminsTable != null) {
                        adminsTable.setItems(filteredAdmins);
                        adminsTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " أدمن");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading admins: " + ex.getMessage());
        });
        
        new Thread(task, "LoadAdminsTask").start();
    }

    private void loadGroupSessionsAsync() {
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
                    String priceStr = String.format("%.2f DZD", price);
                    
                    tempList.add(new GroupClass(id, className, trainerName, specialty, priceStr, days, timeRange));
                }
                
                javafx.application.Platform.runLater(() -> {
                    groupClasses.setAll(tempList);
                    
                    groupClassNamesMap.clear();
                    for (GroupClass gc : tempList) {
                        groupClassNamesMap.put(gc.getId(), gc.getClassName());
                    }
                    
                    if (filteredGroupClasses == null) {
                        filteredGroupClasses = new FilteredList<>(groupClasses, p -> true);
                    }
                    if (groupClassesTable != null) {
                        groupClassesTable.setItems(filteredGroupClasses);
                        groupClassesTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " حصة جماعية");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading group sessions: " + ex.getMessage());
        });
        
        new Thread(task, "LoadGroupSessionsTask").start();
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
                    
                    equipmentNamesMap.clear();
                    for (Equipment eq : tempList) {
                        equipmentNamesMap.put(eq.getId(), eq.getName());
                    }
                    
                    if (filteredEquipments == null) {
                        filteredEquipments = new FilteredList<>(equipments, p -> true);
                    }
                    if (equipmentsTable != null) {
                        equipmentsTable.setItems(filteredEquipments);
                        equipmentsTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " جهاز");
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
                    String machines = row.optString("machines", "");
                    
                    String durationText = formatDuration(durationDays);
                    String priceStr = String.format("%.2f %s", price, currency);
                    String sessionsStr = sessionCount > 0 ? String.valueOf(sessionCount) : "Unlimited";
                    
                    tempList.add(new GymSubscription(id, name, durationText, priceStr, sessionsStr, machines, currency));
                }
                
                javafx.application.Platform.runLater(() -> {
                    subscriptions.setAll(tempList);
                    
                    subscriptionNamesMap.clear();
                    for (GymSubscription sub : tempList) {
                        subscriptionNamesMap.put(sub.getId(), sub.getName());
                    }
                    
                    if (filteredSubscriptions == null) {
                        filteredSubscriptions = new FilteredList<>(subscriptions, p -> true);
                    }
                    if (subscriptionsTable != null) {
                        subscriptionsTable.setItems(filteredSubscriptions);
                        subscriptionsTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " اشتراك");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading subscriptions: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadSubscriptionsTask").start();
    }

    private void loadMemberSubscriptionsAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_member_subscriptions_with_details", params);
                
                Map<Integer, String> tempMap = new HashMap<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String memberName = row.optString("member_name", "Unknown");
                    
                    tempMap.put(id, memberName);
                }
                
                javafx.application.Platform.runLater(() -> {
                    memberSubscriptionMap.clear();
                    memberSubscriptionMap.putAll(tempMap);
                    System.out.println("✅ تم تحميل " + memberSubscriptionMap.size() + " اشتراكات مشتركين");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading member subscriptions: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadMemberSubscriptionsTask").start();
    }
    
    private void loadMemberGroupSessionsAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_member_group_sessions_with_details", params);
                
                Map<Integer, String> tempMap = new HashMap<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String memberName = row.optString("member_name", "Unknown");
                    
                    tempMap.put(id, memberName);
                }
                
                javafx.application.Platform.runLater(() -> {
                    memberGroupSessionMap.clear();
                    memberGroupSessionMap.putAll(tempMap);
                    System.out.println("✅ تم تحميل " + memberGroupSessionMap.size() + " اشتراكات حصص");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading member group sessions: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadMemberGroupSessionsTask").start();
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
                    
                    tempList.add(new Report(id, date, subject, description, isRead, reporterName));
                }
                
                javafx.application.Platform.runLater(() -> {
                    reports.setAll(tempList);
                    if (filteredReports == null) {
                        filteredReports = new FilteredList<>(reports, p -> true);
                    }
                    if (reportsTable != null) {
                        reportsTable.setItems(filteredReports);
                        reportsTable.refresh();
                    }
                    
                    long unreadCount = reports.stream().filter(r -> !r.isRead()).count();
                    updateReportsNotification(unreadCount);
                    System.out.println("✅ تم تحميل " + tempList.size() + " تقرير");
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

    private void loadIncomeAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_payments_with_details", params);
                
                List<IncomeEntry> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    double amount = row.getDouble("price");
                    String currency = row.optString("currency", "DZD");
                    String subscriptionName = row.optString("subscription_name", "One Time Payment");
                    
                    LocalDate date = LocalDate.now();
                    if (row.has("payment_date") && !row.isNull("payment_date")) {
                        String dateStr = row.optString("payment_date", "");
                        if (!dateStr.isEmpty()) {
                            try {
                                date = LocalDate.parse(dateStr);
                            } catch (Exception ex) {
                                // استخدم التاريخ الحالي
                            }
                        }
                    }
                    
                    tempList.add(new IncomeEntry(id, amount, currency, date, subscriptionName));
                }
                
                javafx.application.Platform.runLater(() -> {
                    incomeEntries.setAll(tempList);
                    if (filteredIncomeEntries == null) {
                        filteredIncomeEntries = new FilteredList<>(incomeEntries, p -> true);
                    }
                    if (incomeTable != null) {
                        incomeTable.setItems(filteredIncomeEntries);
                        incomeTable.refresh();
                    }
                    updateTotalIncome();
                    System.out.println("✅ تم تحميل " + tempList.size() + " دفعة");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading income: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadIncomeTask").start();
    }

    private void loadActivityLogsAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_activity_logs_with_details", params);
                
                List<LogEntry> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String operatorName = row.optString("operator_name", "System");
                    String actionType = row.optString("action_type", "");
                    String targetTable = row.optString("target_table", "");
                    int targetId = row.optInt("target_id", -1);
                    String targetName = row.optString("target_name", "");
                    
                    String timestampStr = row.optString("action_time", "");
                    LocalDateTime timestamp;
                    try {
                        timestamp = timestampStr.isEmpty() ? LocalDateTime.now() : LocalDateTime.parse(timestampStr.replace(" ", "T"));
                    } catch (Exception e) {
                        timestamp = LocalDateTime.now();
                    }
                    
                    LogEntry logEntry = new LogEntry(id, operatorName, actionType, targetTable, targetId, targetName, timestamp);
                    tempList.add(logEntry);
                }
                
                javafx.application.Platform.runLater(() -> {
                    logEntries.setAll(tempList);
                    if (filteredLogEntries == null) {
                        filteredLogEntries = new FilteredList<>(logEntries, p -> true);
                    }
                    if (currentLogsTable != null) {
                        currentLogsTable.setItems(filteredLogEntries);
                        currentLogsTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " سجل عمليات");
                });
                return null;
            }
        };
        
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            System.err.println("❌ Error loading activity logs: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadActivityLogsTask").start();
    }
    
    private void loadAttendanceAsync() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_gym_id", currentGymId);
                
                JSONArray results = callRPCArray("get_attendance_with_person_types", params);
                
                List<Attendance> tempList = new ArrayList<>();
                for (int i = 0; i < results.length(); i++) {
                    JSONObject row = results.getJSONObject(i);
                    
                    int id = row.getInt("id");
                    String personName = row.optString("person_name", "");
                    String personType = row.optString("person_type", "Other");
                    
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
                    
                    Attendance attendance = new Attendance(id, personName, personType, entryTime, exitTime, stillPresent);
                    attendance.setDate(attendanceDate);
                    tempList.add(attendance);
                }
                
                javafx.application.Platform.runLater(() -> {
                    attendances.setAll(tempList);
                    if (filteredAttendances == null) {
                        filteredAttendances = new FilteredList<>(attendances, p -> true);
                    }
                    if (attendanceTable != null) {
                        attendanceTable.setItems(filteredAttendances);
                        attendanceTable.refresh();
                    }
                    System.out.println("✅ تم تحميل " + tempList.size() + " حضور");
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
    
    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) return "N/A";
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
    
    private String formatDate(LocalDate date) {
        if (date == null) return "N/A";
        return date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
    
    private String formatTime(LocalDateTime dateTime) {
        if (dateTime == null) return "N/A";
        return dateTime.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    private void updateReportsNotification(long count) {
        javafx.application.Platform.runLater(() -> {
            if (reportsNotificationDot != null) {
                reportsNotificationDot.setVisible(count > 0);
            }
            
            if (primaryStage != null) {
                if (count > 0) {
                    primaryStage.setTitle("GYM POWER PRO - Manager Dashboard (" + count + " new reports)");
                } else {
                    primaryStage.setTitle("GYM POWER PRO - Manager Dashboard");
                }
            }
        });
    }

    private boolean isAdmin(String operatorName) {
        return adminNames.contains(operatorName);
    }
    
    private boolean isReceptionist(String operatorName) {
        return receptionistNames.contains(operatorName);
    }

    private Button createStyledButton(String text, String icon, Runnable action, String bgColor) {
        Button button = new Button(icon + " " + text);
        button.setStyle(
            "-fx-background-color: " + bgColor + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 20;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 10 20 10 20;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 13px;" +
            "-fx-border: none;"
        );
        
        javafx.scene.effect.DropShadow buttonShadow = new javafx.scene.effect.DropShadow();
        buttonShadow.setColor(Color.rgb(0, 0, 0, 0.3));
        buttonShadow.setRadius(10);
        buttonShadow.setOffsetY(3);
        button.setEffect(buttonShadow);
        
        button.setOnMouseEntered(e -> {
            button.setStyle(
                "-fx-background-color: derive(" + bgColor + ", -10%);" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 20;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 10 20 10 20;" +
                "-fx-font-weight: bold;" +
                "-fx-font-size: 13px;" +
                "-fx-border: none;"
            );
            javafx.scene.effect.DropShadow hoverShadow = new javafx.scene.effect.DropShadow();
            hoverShadow.setColor(Color.rgb(0, 0, 0, 0.4));
            hoverShadow.setRadius(12);
            hoverShadow.setOffsetY(4);
            button.setEffect(hoverShadow);
        });
        
        button.setOnMouseExited(e -> {
            button.setStyle(
                "-fx-background-color: " + bgColor + ";" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 20;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 10 20 10 20;" +
                "-fx-font-weight: bold;" +
                "-fx-font-size: 13px;" +
                "-fx-border: none;"
            );
            button.setEffect(buttonShadow);
        });
        
        button.setOnAction(e -> action.run());
        return button;
    }

    private Button createAddButton(String text, Runnable action) {
        return createStyledButton(text, "➕", action, toRgbString(ORANGE_PRIMARY));
    }

    private Button createFilterButton(String text, Runnable action) {
        return createStyledButton(text, "🔍", action, toRgbString(ORANGE_PRIMARY));
    }

    private Button createDeleteAllButton(String text, Runnable action) {
        return createStyledButton(text, "🗑️", action, toRgbString(RED_NEUTRAL));
    }

    private HBox createUnifiedButtonBar(Button... buttons) {
        HBox buttonBar = new HBox(10);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        buttonBar.getChildren().addAll(buttons);
        return buttonBar;
    }

    // ========== Table Display Methods ==========

    private void showAttendanceTable() {
        currentView = "attendance";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Attendance Records - Daily Attendance");
        
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(10, 0, 10, 0));
        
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
        
        CheckBox allDayCheckBox = new CheckBox("All Day");
        allDayCheckBox.setStyle("-fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + "; -fx-font-weight: bold;");
        
        TextField searchField = createSearchField("Search by name, type...");
        searchField.setPrefWidth(250);
        
        Button filterButton = createFilterButton("Filter", () -> 
            applyAttendanceFilter(datePicker, allDayCheckBox, searchField)
        );
        
        Label filterLabel = new Label("Select Date:");
        filterLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        filterLabel.setTextFill(GRAY_DARK);
        
        filterBar.getChildren().addAll(
            filterLabel, datePicker, allDayCheckBox, 
            filterButton, new Label("   Search:"), searchField
        );
        
        if (attendanceTable == null) {
            attendanceTable = new TableView<>();
        }
        
        filteredAttendances = new FilteredList<>(attendances, p -> true);
        attendanceTable.setItems(filteredAttendances);
        
        setupAttendanceFilter(datePicker, allDayCheckBox, searchField);
        
        attendanceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(attendanceTable, Priority.ALWAYS);
        
        setupDoubleClick(attendanceTable, this::showAttendanceDetails);
        setupAttendanceContextMenu(attendanceTable);
        
        attendanceTable.getColumns().clear();
        
        TableColumn<Attendance, Integer> serialCol = createSerialColumn();
        TableColumn<Attendance, String> nameCol = createStringColumn("Name", "name", 200);
        TableColumn<Attendance, String> typeCol = createStringColumn("Type", "type", 120);
        TableColumn<Attendance, String> entryCol = createStringColumn("Entry Time", "entryTime", 100);
        TableColumn<Attendance, String> exitCol = createStringColumn("Exit Time", "exitTime", 130);
        TableColumn<Attendance, LocalDate> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("date"));
        dateCol.setPrefWidth(100);
        dateCol.setCellFactory(column -> new TableCell<Attendance, LocalDate>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            private final Label label = new Label();
            private final Tooltip tooltip = new Tooltip();
            
            {
                label.setMaxWidth(Double.MAX_VALUE);
                label.setEllipsisString("...");
                label.setTooltip(tooltip);
                tooltip.setShowDelay(javafx.util.Duration.millis(500));
            }
            
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                if (empty || date == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    String formatted = date.format(formatter);
                    label.setText(formatted);
                    tooltip.setText(formatted);
                    setGraphic(label);
                    setText(null);
                }
            }
        });
        
        attendanceTable.getColumns().addAll(serialCol, nameCol, typeCol, entryCol, exitCol, dateCol);
        
        container.getChildren().addAll(filterBar, attendanceTable);
        contentArea.getChildren().setAll(container);
        
        applyAttendanceFilter(datePicker, allDayCheckBox, searchField);
        attendanceTable.refresh();
    }

    private void showAdminsTable() {
        currentView = "admins";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Admins Management");
        TextField searchField = createSearchField("Search by name, username, email...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredAdmins.setPredicate(admin -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return admin.getFullName().toLowerCase().contains(filter) ||
                       admin.getUsername().toLowerCase().contains(filter) || 
                       admin.getEmail().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Admin", this::openAddAdmin);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        if (adminsTable == null) {
            adminsTable = new TableView<>();
        }
        adminsTable.setItems(filteredAdmins);
        adminsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(adminsTable, Priority.ALWAYS);
        setupDoubleClick(adminsTable, this::showAdminDetails);
        setupAdminContextMenu(adminsTable);
        
        adminsTable.getColumns().clear();
        
        TableColumn<Admin, Integer> serialCol = createSerialColumn();
        TableColumn<Admin, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<Admin, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<Admin, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<Admin, String> emailCol = createStringColumn("Email", "email", 150);
        TableColumn<Admin, String> usernameCol = createStringColumn("Username", "username", 100);
        TableColumn<Admin, String> passwordCol = createPasswordColumnForAdmin("Password", "password", 100);
        
        adminsTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, 
                                        emailCol, usernameCol, passwordCol);
        
        container.getChildren().addAll(createTopBar(searchField, buttonBar), adminsTable);
        contentArea.getChildren().setAll(container);
        
        adminsTable.refresh();
    }

    private void showMembersTable() {
        currentView = "members";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Members Management");
        TextField searchField = createSearchField("Search by name, phone, email...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredMembers.setPredicate(member -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return member.getFullName().toLowerCase().contains(filter) ||
                       member.getPhone().contains(filter) ||
                       member.getEmail().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Member", this::openAddMember);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        if (membersTable == null) {
            membersTable = new TableView<>();
        }
        membersTable.setItems(filteredMembers);
        membersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(membersTable, Priority.ALWAYS);
        setupDoubleClick(membersTable, this::showMemberDetails);
        setupMemberContextMenu(membersTable);
        
        membersTable.getColumns().clear();
        
        TableColumn<Member, Integer> serialCol = createSerialColumn();
        TableColumn<Member, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<Member, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<Member, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<Member, String> guardianPhoneCol = createStringColumn("Guardian Phone", "guardianPhone", 100);
        TableColumn<Member, String> emailCol = createStringColumn("Email", "email", 150);
        
        membersTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, guardianPhoneCol, emailCol);
        container.getChildren().addAll(createTopBar(searchField, buttonBar), membersTable);
        contentArea.getChildren().setAll(container);
        
        membersTable.refresh();
    }

    private void showReceptionistsTable() {
        currentView = "receptionists";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Receptionists Management");
        TextField searchField = createSearchField("Search by name, username, phone...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredReceptionists.setPredicate(rec -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return rec.getFullName().toLowerCase().contains(filter) ||
                       rec.getUsername().toLowerCase().contains(filter) ||
                       rec.getPhone().contains(filter) ||
                       rec.getEmail().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Receptionist", this::openAddReceptionist);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        if (receptionistsTable == null) {
            receptionistsTable = new TableView<>();
        }
        receptionistsTable.setItems(filteredReceptionists);
        receptionistsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(receptionistsTable, Priority.ALWAYS);
        setupDoubleClick(receptionistsTable, this::showReceptionistDetails);
        setupReceptionistContextMenu(receptionistsTable);
        
        receptionistsTable.getColumns().clear();
        
        TableColumn<Receptionist, Integer> serialCol = createSerialColumn();
        TableColumn<Receptionist, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<Receptionist, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<Receptionist, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<Receptionist, String> emailCol = createStringColumn("Email", "email", 150);
        TableColumn<Receptionist, String> usernameCol = createStringColumn("Username", "username", 100);
        TableColumn<Receptionist, String> passwordCol = createPasswordColumnForReceptionist("Password", "password", 100);
        TableColumn<Receptionist, String> workDaysCol = createStringColumn("Work Days", "workDays", 120);
        TableColumn<Receptionist, String> workHoursCol = createStringColumn("Work Hours", "workHours", 100);
        
        receptionistsTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, 
                                               emailCol, usernameCol, passwordCol, 
                                               workDaysCol, workHoursCol);
        container.getChildren().addAll(createTopBar(searchField, buttonBar), receptionistsTable);
        contentArea.getChildren().setAll(container);
        
        receptionistsTable.refresh();
    }

    private void showTrainersTable() {
        currentView = "trainers";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        filteredTrainers = new FilteredList<>(trainers, p -> true);
        
        if (trainersTable == null) {
            trainersTable = new TableView<>();
        }
        trainersTable.setItems(filteredTrainers);
        
        VBox container = createTableContainer("Trainers Management");
        TextField searchField = createSearchField("Search by name, specialty...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredTrainers.setPredicate(trainer -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return trainer.getFullName().toLowerCase().contains(filter) ||
                       trainer.getSpecialty().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Trainer", this::openAddTrainer);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        trainersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(trainersTable, Priority.ALWAYS);
        setupDoubleClick(trainersTable, this::showTrainerDetails);
        setupTrainerContextMenu(trainersTable);
        
        trainersTable.getColumns().clear();
        
        TableColumn<Trainer, Integer> serialCol = createSerialColumn();
        TableColumn<Trainer, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<Trainer, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<Trainer, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<Trainer, String> guardianPhoneCol = createStringColumn("Guardian Phone", "guardianPhone", 100);
        TableColumn<Trainer, String> emailCol = createStringColumn("Email", "email", 150);
        TableColumn<Trainer, String> specialtyCol = createStringColumn("Specialty", "specialty", 120);
        
        trainersTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, 
                                          guardianPhoneCol, emailCol, specialtyCol);
        
        container.getChildren().addAll(createTopBar(searchField, buttonBar), trainersTable);
        contentArea.getChildren().setAll(container);
        
        trainersTable.refresh();
    }

    private void showCleaningStaffTable() {
        currentView = "cleaning";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        filteredCleaningStaff = new FilteredList<>(cleaningStaff, p -> true);
        
        if (cleaningStaffTable == null) {
            cleaningStaffTable = new TableView<>();
        }
        cleaningStaffTable.setItems(filteredCleaningStaff);
        
        VBox container = createTableContainer("Cleaning Staff Management");
        TextField searchField = createSearchField("Search by name, shift...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredCleaningStaff.setPredicate(staff -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return staff.getFullName().toLowerCase().contains(filter) ||
                       staff.getWorkDays().toLowerCase().contains(filter) ||
                       staff.getWorkHours().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Cleaning Staff", this::openAddCleaningStaff);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        cleaningStaffTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(cleaningStaffTable, Priority.ALWAYS);
        setupDoubleClick(cleaningStaffTable, this::showCleaningStaffDetails);
        setupCleaningStaffContextMenu(cleaningStaffTable);
        
        cleaningStaffTable.getColumns().clear();
        
        TableColumn<CleaningStaff, Integer> serialCol = createSerialColumn();
        TableColumn<CleaningStaff, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<CleaningStaff, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<CleaningStaff, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<CleaningStaff, String> guardianPhoneCol = createStringColumn("Guardian Phone", "guardianPhone", 100);
        TableColumn<CleaningStaff, String> emailCol = createStringColumn("Email", "email", 150);
        TableColumn<CleaningStaff, String> workDaysCol = createStringColumn("Work Days", "workDays", 120);
        TableColumn<CleaningStaff, String> workHoursCol = createStringColumn("Work Hours", "workHours", 120);
        
        cleaningStaffTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, 
                                               guardianPhoneCol, emailCol, workDaysCol, workHoursCol);
        
        container.getChildren().addAll(createTopBar(searchField, buttonBar), cleaningStaffTable);
        contentArea.getChildren().setAll(container);
        
        cleaningStaffTable.refresh();
    }

    private void showObserversTable() {
        currentView = "observers";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        filteredObservers = new FilteredList<>(observers, p -> true);
        
        if (observersTable == null) {
            observersTable = new TableView<>();
        }
        observersTable.setItems(filteredObservers);
        
        VBox container = createTableContainer("Observers Management");
        TextField searchField = createSearchField("Search by name, phone...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredObservers.setPredicate(observer -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return observer.getFullName().toLowerCase().contains(filter) ||
                       observer.getPhone().contains(filter) ||
                       observer.getEmail().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Observer", this::openAddObserver);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        observersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(observersTable, Priority.ALWAYS);
        setupDoubleClick(observersTable, this::showObserverDetails);
        setupObserverContextMenu(observersTable);
        
        observersTable.getColumns().clear();
        
        TableColumn<Observer, Integer> serialCol = createSerialColumn();
        TableColumn<Observer, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<Observer, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<Observer, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<Observer, String> guardianPhoneCol = createStringColumn("Guardian Phone", "guardianPhone", 100);
        TableColumn<Observer, String> emailCol = createStringColumn("Email", "email", 150);
        TableColumn<Observer, String> workDaysCol = createStringColumn("Work Days", "workDays", 120);
        TableColumn<Observer, String> workHoursCol = createStringColumn("Work Hours", "workHours", 120);
        
        observersTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, 
                                           guardianPhoneCol, emailCol, workDaysCol, workHoursCol);
        
        container.getChildren().addAll(createTopBar(searchField, buttonBar), observersTable);
        contentArea.getChildren().setAll(container);
        
        observersTable.refresh();
    }

    private void showOtherStaffTable() {
        currentView = "other";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        filteredOtherStaff = new FilteredList<>(otherStaff, p -> true);
        
        if (otherStaffTable == null) {
            otherStaffTable = new TableView<>();
        }
        otherStaffTable.setItems(filteredOtherStaff);
        
        VBox container = createTableContainer("Other Staff Management");
        
        TextField searchField = createSearchField("Search by name, job title...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredOtherStaff.setPredicate(staff -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return staff.getFullName().toLowerCase().contains(filter) ||
                       staff.getJobTitle().toLowerCase().contains(filter) ||
                       staff.getEmail().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Staff", this::openAddOtherStaff);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        otherStaffTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(otherStaffTable, Priority.ALWAYS);
        setupDoubleClick(otherStaffTable, this::showOtherStaffDetails);
        setupOtherStaffContextMenu(otherStaffTable);
        
        otherStaffTable.getColumns().clear();
        
        TableColumn<OtherStaff, Integer> serialCol = createSerialColumn();
        TableColumn<OtherStaff, String> nameCol = createStringColumn("Full Name", "fullName", 150);
        TableColumn<OtherStaff, LocalDate> birthDateCol = createDateColumn("Birth Date", "birthDate", 100);
        TableColumn<OtherStaff, String> phoneCol = createStringColumn("Phone", "phone", 100);
        TableColumn<OtherStaff, String> guardianPhoneCol = createStringColumn("Guardian Phone", "guardianPhone", 100);
        TableColumn<OtherStaff, String> emailCol = createStringColumn("Email", "email", 150);
        TableColumn<OtherStaff, String> jobTitleCol = createStringColumn("Job Title", "jobTitle", 120);
        TableColumn<OtherStaff, String> workDaysCol = createStringColumn("Work Days", "workDays", 120);
        TableColumn<OtherStaff, String> workHoursCol = createStringColumn("Work Hours", "workHours", 120);
        
        otherStaffTable.getColumns().addAll(serialCol, nameCol, birthDateCol, phoneCol, 
                                            guardianPhoneCol, emailCol, jobTitleCol, workDaysCol, workHoursCol);
        
        HBox topBar = createTopBar(searchField, buttonBar);
        container.getChildren().addAll(topBar, otherStaffTable);
        contentArea.getChildren().setAll(container);
        
        otherStaffTable.refresh();
    }

    private void showSubscriptionsTable() {
        currentView = "subscriptions";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Subscriptions Management");
        TextField searchField = createSearchField("Search by name, duration, price...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredSubscriptions.setPredicate(sub -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return sub.getName().toLowerCase().contains(filter) ||
                       sub.getDuration().toLowerCase().contains(filter) ||
                       sub.getPrice().toLowerCase().contains(filter) ||
                       sub.getMachines().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Subscription", this::openAddSubscription);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        if (subscriptionsTable == null) {
            subscriptionsTable = new TableView<>();
        }
        subscriptionsTable.setItems(filteredSubscriptions);
        subscriptionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(subscriptionsTable, Priority.ALWAYS);
        setupDoubleClick(subscriptionsTable, this::showSubscriptionDetails);
        setupSubscriptionContextMenu(subscriptionsTable);
        
        subscriptionsTable.getColumns().clear();
        
        TableColumn<GymSubscription, Integer> serialCol = createSerialColumn();
        TableColumn<GymSubscription, String> nameCol = createStringColumn("Name", "name", 150);
        TableColumn<GymSubscription, String> durationCol = createStringColumn("Duration", "duration", 100);
        TableColumn<GymSubscription, String> priceCol = createStringColumn("Price", "price", 100);
        TableColumn<GymSubscription, String> sessionsCol = createStringColumn("Sessions", "sessions", 80);
        TableColumn<GymSubscription, String> machinesCol = createStringColumn("Machines", "machines", 250);
        
        subscriptionsTable.getColumns().addAll(serialCol, nameCol, durationCol, priceCol, sessionsCol, machinesCol);
        
        container.getChildren().addAll(createTopBar(searchField, buttonBar), subscriptionsTable);
        contentArea.getChildren().setAll(container);
        
        subscriptionsTable.refresh();
    }

    private void showGroupClassesTable() {
        currentView = "groupClasses";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Group Classes Management");
        TextField searchField = createSearchField("Search by class name, trainer, specialty...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredGroupClasses.setPredicate(groupClass -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return groupClass.getClassName().toLowerCase().contains(filter) ||
                       groupClass.getTrainerName().toLowerCase().contains(filter) ||
                       groupClass.getSpecialty().toLowerCase().contains(filter) ||
                       groupClass.getPrice().toLowerCase().contains(filter) ||
                       groupClass.getDays().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Group Class", this::openAddGroupClass);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        if (groupClassesTable == null) {
            groupClassesTable = new TableView<>();
        }
        groupClassesTable.setItems(filteredGroupClasses);
        groupClassesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(groupClassesTable, Priority.ALWAYS);
        setupDoubleClick(groupClassesTable, this::showGroupClassDetails);
        setupGroupClassContextMenu(groupClassesTable);
        
        groupClassesTable.getColumns().clear();
        
        TableColumn<GroupClass, Integer> serialCol = createSerialColumn();
        TableColumn<GroupClass, String> nameCol = createStringColumn("Class Name", "className", 150);
        TableColumn<GroupClass, String> trainerCol = createStringColumn("Trainer", "trainerName", 120);
        TableColumn<GroupClass, String> specialtyCol = createStringColumn("Specialty", "specialty", 120);
        TableColumn<GroupClass, String> priceCol = createStringColumn("Price", "price", 100);
        TableColumn<GroupClass, String> daysCol = createStringColumn("Days", "days", 120);
        TableColumn<GroupClass, String> timeCol = createStringColumn("Time", "time", 100);
        
        groupClassesTable.getColumns().addAll(serialCol, nameCol, trainerCol, specialtyCol, priceCol, daysCol, timeCol);
        
        container.getChildren().addAll(createTopBar(searchField, buttonBar), groupClassesTable);
        contentArea.getChildren().setAll(container);
        
        groupClassesTable.refresh();
    }

    private void showEquipmentsTable() {
        currentView = "equipments";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Equipment Management");
        TextField searchField = createSearchField("Search by name, status...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredEquipments.setPredicate(equipment -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filter = newVal.toLowerCase();
                return equipment.getName().toLowerCase().contains(filter) || equipment.getStatus().toLowerCase().contains(filter);
            });
        });
        
        Button addButton = createAddButton("Add Equipment", this::openAddEquipment);
        HBox buttonBar = createUnifiedButtonBar(addButton);
        
        if (equipmentsTable == null) {
            equipmentsTable = new TableView<>();
        }
        equipmentsTable.setItems(filteredEquipments);
        equipmentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(equipmentsTable, Priority.ALWAYS);
        setupDoubleClick(equipmentsTable, this::showEquipmentDetails);
        setupEquipmentContextMenu(equipmentsTable);
        
        equipmentsTable.getColumns().clear();
        
        TableColumn<Equipment, Integer> serialCol = createSerialColumn();
        TableColumn<Equipment, String> nameCol = createStringColumn("Name", "name", 300);
        TableColumn<Equipment, String> statusCol = createStatusColumnForEquipment("Status", "status", 200);
        
        equipmentsTable.getColumns().addAll(serialCol, nameCol, statusCol);
        
        container.getChildren().addAll(createTopBar(searchField, buttonBar), equipmentsTable);
        contentArea.getChildren().setAll(container);
        
        equipmentsTable.refresh();
    }

    private void showReportsLog() {
        currentView = "reports";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Reports Log");
        ComboBox<String> yearCombo = createYearComboBox();
        ComboBox<String> monthCombo = createMonthComboBox();
        ComboBox<String> dayCombo = createDayComboBox();
        
        TextField searchField = createSearchField("Search reports...");
        
        Button filterButton = createFilterButton("Filter", () -> 
            applyReportFilter(searchField.getText(), yearCombo.getValue(), monthCombo.getValue(), dayCombo.getValue())
        );
        
        Button deleteAllButton = createDeleteAllButton("Delete All Reports", () -> deleteAllReportsAsync());
        
        Runnable applyFilter = () -> {
            applyReportFilter(searchField.getText(), yearCombo.getValue(), monthCombo.getValue(), dayCombo.getValue());
        };
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter.run());
        yearCombo.setOnAction(e -> applyFilter.run());
        monthCombo.setOnAction(e -> applyFilter.run());
        dayCombo.setOnAction(e -> applyFilter.run());
        
        HBox filterBar = createReportFilterBar(yearCombo, monthCombo, dayCombo, filterButton, deleteAllButton);
        
        if (reportsTable == null) {
            reportsTable = new TableView<>();
        }
        reportsTable.setItems(filteredReports);
        reportsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(reportsTable, Priority.ALWAYS);
        
        setupDoubleClick(reportsTable, report -> {
            if (!report.isRead()) {
                markReportAsReadAsync(report);
            }
            showReportDetails(report);
        });
        
        setupReportContextMenu(reportsTable);
        
        reportsTable.getColumns().clear();
        
        TableColumn<Report, Integer> serialCol = createSerialColumnWithReadStatus();
        TableColumn<Report, LocalDate> dateCol = createDateColumn("Date", "date", 100);
        TableColumn<Report, String> subjectCol = createStringColumn("Subject", "subject", 250);
        TableColumn<Report, String> reporterCol = createStringColumn("Reported By", "reporterName", 150);
        
        reportsTable.getColumns().addAll(serialCol, dateCol, subjectCol, reporterCol);
        
        applyFilter.run();
        
        container.getChildren().addAll(filterBar, searchField, reportsTable);
        contentArea.getChildren().setAll(container);
        
        reportsTable.refresh();
    }

    private void showIncomeTable() {
        currentView = "income";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Income Management");
        
        ComboBox<String> yearCombo = createYearComboBox();
        ComboBox<String> monthCombo = createMonthComboBox();
        
        int currentYear = LocalDate.now().getYear();
        String currentMonth = LocalDate.now().getMonth().name();
        yearCombo.setValue(String.valueOf(currentYear));
        monthCombo.setValue(currentMonth.substring(0, 1).toUpperCase() + 
                            currentMonth.substring(1).toLowerCase());
        
        Button filterButton = createFilterButton("Filter", () -> 
            applyIncomeFilter(yearCombo, monthCombo)
        );
        
        Button deleteAllButton = createDeleteAllButton("Delete All", () -> deleteAllIncomeEntriesAsync());
        
        HBox filterBar = createIncomeFilterBar(yearCombo, monthCombo, filterButton, deleteAllButton);
        
        Runnable applyFilter = () -> {
            applyIncomeFilter(yearCombo, monthCombo);
        };
        
        yearCombo.setOnAction(e -> applyFilter.run());
        monthCombo.setOnAction(e -> applyFilter.run());
        
        if (incomeTable == null) {
            incomeTable = new TableView<>();
        }
        incomeTable.setItems(filteredIncomeEntries);
        incomeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(incomeTable, Priority.ALWAYS);
        
        setupDoubleClick(incomeTable, this::showIncomeEntryDetails);
        setupIncomeContextMenu(incomeTable);
        
        incomeTable.getColumns().clear();
        
        TableColumn<IncomeEntry, Integer> serialCol = createSerialColumn();
        TableColumn<IncomeEntry, String> subscriptionCol = createStringColumn("Subscription", "subscriptionName", 200);
        TableColumn<IncomeEntry, String> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFormattedAmount()));
        amountCol.setPrefWidth(150);
        amountCol.setStyle("-fx-alignment: CENTER-LEFT;");
        TableColumn<IncomeEntry, LocalDate> dateCol = createDateColumn("Date", "date", 120);
        
        incomeTable.getColumns().addAll(serialCol, subscriptionCol, amountCol, dateCol);
        
        totalsBox = new VBox(5);
        totalsBox.setAlignment(Pos.CENTER_RIGHT);
        totalsBox.setPadding(new Insets(10, 0, 0, 0));
        
        applyFilter.run();
        
        container.getChildren().addAll(filterBar, incomeTable, totalsBox);
        contentArea.getChildren().setAll(container);
        
        incomeTable.refresh();
    }

    private void showAdminLogs() {
        currentView = "adminLogs";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Admin Operation Logs");
        
        ComboBox<String> yearCombo = createYearComboBox();
        ComboBox<String> monthCombo = createMonthComboBox();
        ComboBox<String> dayCombo = createDayComboBox();
        
        yearCombo.setValue("All");
        monthCombo.setValue("All");
        dayCombo.setValue("All");
        
        TextField searchField = createSearchField("Search admin operations...");
        
        TableView<LogEntry> adminLogsTable = new TableView<>();
        currentLogsTable = adminLogsTable;
        
        FilteredList<LogEntry> adminFilteredLogs = new FilteredList<>(logEntries, log -> 
            isAdmin(log.getOperatorName())
        );
        adminLogsTable.setItems(adminFilteredLogs);
        adminLogsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(adminLogsTable, Priority.ALWAYS);
        
        Button filterButton = createFilterButton("Filter", () -> 
            applyLogsFilter(searchField, yearCombo, monthCombo, dayCombo, adminFilteredLogs)
        );
        
        Button deleteAllButton = createDeleteAllButton("Delete All", () -> deleteAllLogsAsync("admin"));
        
        Runnable applyFilter = () -> {
            applyLogsFilter(searchField, yearCombo, monthCombo, dayCombo, adminFilteredLogs);
        };
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter.run());
        yearCombo.setOnAction(e -> applyFilter.run());
        monthCombo.setOnAction(e -> applyFilter.run());
        dayCombo.setOnAction(e -> applyFilter.run());
        
        HBox filterBar = createLogFilterBar(yearCombo, monthCombo, dayCombo, filterButton, deleteAllButton);
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        setupLogsContextMenu(adminLogsTable);
        
        adminLogsTable.getColumns().clear();
        
        TableColumn<LogEntry, Integer> serialCol = createSerialColumn();
        TableColumn<LogEntry, String> operatorCol = createStringColumn("Operator", "operatorName", 150);
        TableColumn<LogEntry, String> actionCol = new TableColumn<>("Action");
        actionCol.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFormattedActionType()));
        actionCol.setPrefWidth(150);
        
        TableColumn<LogEntry, String> targetCol = createStringColumn("Target", "targetName", 200);
        TableColumn<LogEntry, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFormattedActionTime()));
        timeCol.setPrefWidth(180);
        
        adminLogsTable.getColumns().addAll(serialCol, operatorCol, actionCol, targetCol, timeCol);
        
        VBox topContainer = new VBox(10);
        topContainer.getChildren().addAll(filterBar, searchBox);
        container.getChildren().addAll(topContainer, adminLogsTable);
        contentArea.getChildren().setAll(container);
        
        adminLogsTable.refresh();
    }

    private void showReceptionistLogs() {
        currentView = "receptionistLogs";
        if (!isDataLoaded) {
            showInfoDialog("Loading", "Data is still loading, please wait...");
            return;
        }
        
        VBox container = createTableContainer("Receptionist Operation Logs");
        
        ComboBox<String> yearCombo = createYearComboBox();
        ComboBox<String> monthCombo = createMonthComboBox();
        ComboBox<String> dayCombo = createDayComboBox();
        
        yearCombo.setValue("All");
        monthCombo.setValue("All");
        dayCombo.setValue("All");
        
        TextField searchField = createSearchField("Search receptionist operations...");
        
        TableView<LogEntry> recLogsTable = new TableView<>();
        currentLogsTable = recLogsTable;
        
        FilteredList<LogEntry> recFilteredLogs = new FilteredList<>(logEntries, log -> 
            isReceptionist(log.getOperatorName())
        );
        recLogsTable.setItems(recFilteredLogs);
        recLogsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(recLogsTable, Priority.ALWAYS);
        
        Button filterButton = createFilterButton("Filter", () -> 
            applyLogsFilter(searchField, yearCombo, monthCombo, dayCombo, recFilteredLogs)
        );
        
        Button deleteAllButton = createDeleteAllButton("Delete All", () -> deleteAllLogsAsync("receptionist"));
        
        Runnable applyFilter = () -> {
            applyLogsFilter(searchField, yearCombo, monthCombo, dayCombo, recFilteredLogs);
        };
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter.run());
        filterButton.setOnAction(e -> applyFilter.run());
        yearCombo.setOnAction(e -> applyFilter.run());
        monthCombo.setOnAction(e -> applyFilter.run());
        dayCombo.setOnAction(e -> applyFilter.run());
        
        HBox filterBar = createLogFilterBar(yearCombo, monthCombo, dayCombo, filterButton, deleteAllButton);
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        searchBox.getChildren().addAll(searchLabel, searchField);
        
        setupLogsContextMenu(recLogsTable);
        
        recLogsTable.getColumns().clear();
        
        TableColumn<LogEntry, Integer> serialCol = createSerialColumn();
        TableColumn<LogEntry, String> operatorCol = createStringColumn("Operator", "operatorName", 150);
        TableColumn<LogEntry, String> actionCol = new TableColumn<>("Action");
        actionCol.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFormattedActionType()));
        actionCol.setPrefWidth(150);
        
        TableColumn<LogEntry, String> targetCol = createStringColumn("Target", "targetName", 200);
        TableColumn<LogEntry, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFormattedActionTime()));
        timeCol.setPrefWidth(180);
        
        recLogsTable.getColumns().addAll(serialCol, operatorCol, actionCol, targetCol, timeCol);
        
        VBox topContainer = new VBox(10);
        topContainer.getChildren().addAll(filterBar, searchBox);
        container.getChildren().addAll(topContainer, recLogsTable);
        contentArea.getChildren().setAll(container);
        
        recLogsTable.refresh();
    }

    // ========== Helper Methods for UI ==========

    private HBox createTopBar(TextField searchField, HBox buttonBar) {
        HBox topBar = new HBox(20);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 0, 10, 0));
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        searchBox.getChildren().addAll(searchLabel, searchField);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topBar.getChildren().addAll(searchBox, spacer, buttonBar);
        return topBar;
    }

    private HBox createIncomeFilterBar(ComboBox<String> yearCombo, ComboBox<String> monthCombo, Button filterButton, Button deleteAllButton) {
        HBox filterBox = new HBox(10);
        filterBox.setAlignment(Pos.CENTER_LEFT);
        filterBox.setPadding(new Insets(10, 0, 10, 0));
        Label filterLabel = new Label("Filter by:");
        filterLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        filterLabel.setTextFill(GRAY_DARK);
        yearCombo.setPrefWidth(80);
        monthCombo.setPrefWidth(100);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        filterBox.getChildren().addAll(filterLabel, new Label("Year:"), yearCombo, new Label("Month:"), monthCombo, filterButton, spacer, deleteAllButton);
        return filterBox;
    }

    private HBox createLogFilterBar(ComboBox<String> yearCombo, ComboBox<String> monthCombo, ComboBox<String> dayCombo, Button filterButton, Button deleteAllButton) {
        HBox filterBox = new HBox(10);
        filterBox.setAlignment(Pos.CENTER_LEFT);
        filterBox.setPadding(new Insets(10, 0, 10, 0));
        Label filterLabel = new Label("Filter by:");
        filterLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        filterLabel.setTextFill(GRAY_DARK);
        yearCombo.setPrefWidth(80);
        monthCombo.setPrefWidth(100);
        dayCombo.setPrefWidth(90);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        filterBox.getChildren().addAll(filterLabel, new Label("Year:"), yearCombo, new Label("Month:"), monthCombo, 
                                       new Label("Day:"), dayCombo, filterButton, spacer, deleteAllButton);
        return filterBox;
    }

    private HBox createReportFilterBar(ComboBox<String> yearCombo, ComboBox<String> monthCombo, ComboBox<String> dayCombo, Button filterButton, Button deleteAllButton) {
        HBox filterBox = new HBox(10);
        filterBox.setAlignment(Pos.CENTER_LEFT);
        filterBox.setPadding(new Insets(10, 0, 10, 0));
        Label filterLabel = new Label("Filter by:");
        filterLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        filterLabel.setTextFill(GRAY_DARK);
        yearCombo.setPrefWidth(80);
        monthCombo.setPrefWidth(100);
        dayCombo.setPrefWidth(90);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        filterBox.getChildren().addAll(filterLabel, new Label("Year:"), yearCombo, new Label("Month:"), monthCombo, 
                                       new Label("Day:"), dayCombo, filterButton, spacer, deleteAllButton);
        return filterBox;
    }

    private ComboBox<String> createYearComboBox() {
        ComboBox<String> yearCombo = new ComboBox<>();
        int currentYear = LocalDate.now().getYear();
        for (int year = currentYear - 5; year <= currentYear + 1; year++) {
            yearCombo.getItems().add(String.valueOf(year));
        }
        yearCombo.getItems().add("All");
        yearCombo.setValue("All");
        yearCombo.setPrefWidth(80);
        return yearCombo;
    }

    private ComboBox<String> createMonthComboBox() {
        ComboBox<String> monthCombo = new ComboBox<>();
        monthCombo.getItems().addAll("All", "January", "February", "March", "April", "May", "June", 
                                     "July", "August", "September", "October", "November", "December");
        monthCombo.setValue("All");
        monthCombo.setPrefWidth(100);
        return monthCombo;
    }

    private ComboBox<String> createDayComboBox() {
        ComboBox<String> dayCombo = new ComboBox<>();
        dayCombo.getItems().addAll("All", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday");
        dayCombo.setValue("All");
        dayCombo.setPrefWidth(90);
        return dayCombo;
    }

    private TableColumn<Admin, String> createPasswordColumnForAdmin(String title, String property, double width) {
        TableColumn<Admin, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        col.setCellFactory(column -> new TableCell<Admin, String>() {
            private final HBox container = new HBox(5);
            private final Label passwordLabel = new Label();
            private final Button showButton = new Button("👁️");
            {
                container.setAlignment(Pos.CENTER_LEFT);
                container.getChildren().addAll(passwordLabel, showButton);
                showButton.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-font-size: 12px;");
                showButton.setOnAction(e -> {
                    Admin admin = getTableView().getItems().get(getIndex());
                    if (showButton.getText().equals("👁️")) {
                        passwordLabel.setText(admin.getPassword());
                        showButton.setText("🔒");
                    } else {
                        passwordLabel.setText("••••••••");
                        showButton.setText("👁️");
                    }
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    passwordLabel.setText("••••••••");
                    setGraphic(container);
                }
            }
        });
        return col;
    }

    private TableColumn<Receptionist, String> createPasswordColumnForReceptionist(String title, String property, double width) {
        TableColumn<Receptionist, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        col.setCellFactory(column -> new TableCell<Receptionist, String>() {
            private final HBox container = new HBox(5);
            private final Label passwordLabel = new Label();
            private final Button showButton = new Button("👁️");
            {
                container.setAlignment(Pos.CENTER_LEFT);
                container.getChildren().addAll(passwordLabel, showButton);
                showButton.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-font-size: 12px;");
                showButton.setOnAction(e -> {
                    Receptionist rec = getTableView().getItems().get(getIndex());
                    if (showButton.getText().equals("👁️")) {
                        passwordLabel.setText(rec.getPassword());
                        showButton.setText("🔒");
                    } else {
                        passwordLabel.setText("••••••••");
                        showButton.setText("👁️");
                    }
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    passwordLabel.setText("••••••••");
                    setGraphic(container);
                }
            }
        });
        return col;
    }

    private TableColumn<Equipment, String> createStatusColumnForEquipment(String title, String property, double width) {
        TableColumn<Equipment, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        col.setCellFactory(column -> new TableCell<Equipment, String>() {
            private final HBox container = new HBox(5);
            private Node statusDot;
            private final Label statusText = new Label();
            {
                container.setAlignment(Pos.CENTER_LEFT);
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    container.getChildren().clear();
                    statusText.setText(item);
                    Circle dot = new Circle(4);
                    if (item.equals("working") || item.equals("available")) {
                        dot.setFill(GREEN_NEUTRAL);
                    } else if (item.equals("maintenance")) {
                        dot.setFill(ORANGE_WARNING_NEUTRAL);
                    } else {
                        dot.setFill(GRAY_DARK);
                    }
                    statusDot = dot;
                    container.getChildren().addAll(statusDot, statusText);
                    setGraphic(container);
                }
            }
        });
        return col;
    }

    private TableColumn<Report, Integer> createSerialColumnWithReadStatus() {
        TableColumn<Report, Integer> col = new TableColumn<>("#");
        col.setCellFactory(new Callback<TableColumn<Report, Integer>, TableCell<Report, Integer>>() {
            @Override
            public TableCell<Report, Integer> call(TableColumn<Report, Integer> param) {
                return new TableCell<Report, Integer>() {
                    private final HBox container = new HBox(5);
                    private final Label serialLabel = new Label();
                    private final Circle statusDot = new Circle(4);
                    
                    {
                        container.setAlignment(Pos.CENTER_LEFT);
                        statusDot.setFill(RED_NEUTRAL);
                        container.getChildren().addAll(statusDot, serialLabel);
                    }
                    
                    @Override
                    protected void updateItem(Integer item, boolean empty) {
                        super.updateItem(item, empty);
                        
                        if (empty || getIndex() >= getTableView().getItems().size()) {
                            setGraphic(null);
                            setText(null);
                        } else {
                            Report report = getTableView().getItems().get(getIndex());
                            serialLabel.setText(String.valueOf(getIndex() + 1));
                            
                            if (report.isRead()) {
                                statusDot.setFill(Color.TRANSPARENT);
                            } else {
                                statusDot.setFill(RED_NEUTRAL);
                            }
                            
                            setGraphic(container);
                        }
                    }
                };
            }
        });
        col.setPrefWidth(70);
        col.setStyle("-fx-alignment: CENTER-LEFT;");
        return col;
    }

    // ========== Filter Methods ==========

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
                return attendance.getName().toLowerCase().contains(searchText) ||
                       attendance.getType().toLowerCase().contains(searchText);
            }
            
            return true;
        });
    }

    private void applyIncomeFilter(ComboBox<String> yearCombo, ComboBox<String> monthCombo) {
        final String selectedYear = yearCombo.getValue();
        final String selectedMonth = monthCombo.getValue();
        
        if (filteredIncomeEntries == null) return;
        
        filteredIncomeEntries.setPredicate(entry -> {
            int entryYear = entry.getDate().getYear();
            String entryYearStr = String.valueOf(entryYear);
            String entryMonth = entry.getDate().getMonth().name();
            
            boolean yearMatch = selectedYear.equals("All") || selectedYear.equals(entryYearStr);
            if (!yearMatch) return false;
            
            boolean monthMatch = selectedMonth.equals("All") || selectedMonth.toUpperCase().equals(entryMonth);
            
            return monthMatch;
        });
        
        updateTotalIncome();
    }

    private void updateTotalIncome() {
        if (filteredIncomeEntries == null || totalsBox == null) return;
        
        Map<String, Double> totalsByCurrency = new HashMap<>();
        for (IncomeEntry entry : filteredIncomeEntries) {
            String currency = entry.getCurrency();
            double total = totalsByCurrency.getOrDefault(currency, 0.0);
            totalsByCurrency.put(currency, total + entry.getAmount());
        }
        
        totalsBox.getChildren().clear();
        
        for (Map.Entry<String, Double> entry : totalsByCurrency.entrySet()) {
            Label totalLabel = new Label(String.format("Total (%s): %,.2f", entry.getKey(), entry.getValue()));
            totalLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            totalLabel.setTextFill(ORANGE_PRIMARY);
            totalsBox.getChildren().add(totalLabel);
        }
    }

    private void applyLogsFilter(TextField searchField, ComboBox<String> yearCombo, 
                                 ComboBox<String> monthCombo, ComboBox<String> dayCombo,
                                 FilteredList<LogEntry> filteredList) {
        final String searchText = searchField.getText();
        final String selectedYear = yearCombo.getValue();
        final String selectedMonth = monthCombo.getValue();
        final String selectedDay = dayCombo.getValue();
        
        filteredList.setPredicate(log -> {
            boolean searchMatch = true;
            if (searchText != null && !searchText.isEmpty()) {
                String filter = searchText.toLowerCase();
                searchMatch = log.getOperatorName().toLowerCase().contains(filter) ||
                              log.getFormattedActionType().toLowerCase().contains(filter) ||
                              log.getTargetName().toLowerCase().contains(filter);
            }
            if (!searchMatch) return false;
            
            if (selectedYear.equals("All") && selectedMonth.equals("All") && selectedDay.equals("All")) return true;
            
            int logYear = log.getActionTime().getYear();
            String logYearStr = String.valueOf(logYear);
            String logMonth = log.getActionTime().getMonth().name();
            String logDay = log.getActionTime().getDayOfWeek().name();
            
            boolean yearMatch = selectedYear.equals("All") || selectedYear.equals(logYearStr);
            boolean monthMatch = selectedMonth.equals("All") || selectedMonth.toUpperCase().equals(logMonth);
            boolean dayMatch = selectedDay.equals("All") || selectedDay.toUpperCase().equals(logDay);
            
            return yearMatch && monthMatch && dayMatch;
        });
    }

    private void applyReportFilter(String searchText, String selectedYear, String selectedMonth, String selectedDay) {
        final String finalSearchText = searchText;
        final String finalSelectedYear = selectedYear;
        final String finalSelectedMonth = selectedMonth;
        final String finalSelectedDay = selectedDay;
        
        filteredReports.setPredicate(report -> {
            boolean searchMatch = true;
            if (finalSearchText != null && !finalSearchText.isEmpty()) {
                String filter = finalSearchText.toLowerCase();
                searchMatch = report.getSubject().toLowerCase().contains(filter) ||
                              report.getDescription().toLowerCase().contains(filter) ||
                              report.getReporterName().toLowerCase().contains(filter);
            }
            if (!searchMatch) return false;
            if (finalSelectedYear.equals("All") && finalSelectedMonth.equals("All") && finalSelectedDay.equals("All")) return true;
            int reportYear = report.getDate().getYear();
            String reportYearStr = String.valueOf(reportYear);
            String reportMonth = report.getDate().getMonth().name();
            String reportDay = report.getDate().getDayOfWeek().name();
            boolean yearMatch = finalSelectedYear.equals("All") || finalSelectedYear.equals(reportYearStr);
            boolean monthMatch = finalSelectedMonth.equals("All") || finalSelectedMonth.toUpperCase().equals(reportMonth);
            boolean dayMatch = finalSelectedDay.equals("All") || finalSelectedDay.toUpperCase().equals(reportDay);
            return yearMatch && monthMatch && dayMatch;
        });
    }

    // ========== Context Menu Setup Methods ==========

    private void setupAdminContextMenu(TableView<Admin> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Admin");
        MenuItem editItem = new MenuItem("✏️ Edit Admin");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Admin");
        
        viewItem.setOnAction(e -> { Admin selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showAdminDetails(selected); });
        editItem.setOnAction(e -> { Admin selected = table.getSelectionModel().getSelectedItem(); if (selected != null) editAdmin(selected); });
        deleteItem.setOnAction(e -> { Admin selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteAdminAsync(selected); });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupMemberContextMenu(TableView<Member> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Member");
        MenuItem editItem = new MenuItem("✏️ Edit Member");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Member");
        MenuItem subscriptionsItem = new MenuItem("📋 Manage Subscriptions");
        MenuItem groupClassesItem = new MenuItem("👥 Manage Group Classes");
        
        viewItem.setOnAction(e -> { Member selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showMemberDetails(selected); });
        editItem.setOnAction(e -> { Member selected = table.getSelectionModel().getSelectedItem(); if (selected != null) editMember(selected); });
        deleteItem.setOnAction(e -> { Member selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteMemberAsync(selected); });
        subscriptionsItem.setOnAction(e -> { Member selected = table.getSelectionModel().getSelectedItem(); if (selected != null) openManageSubscriptionsPage(selected); });
        groupClassesItem.setOnAction(e -> { Member selected = table.getSelectionModel().getSelectedItem(); if (selected != null) openManageGroupClassesPage(selected); });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem, new SeparatorMenuItem(), subscriptionsItem, groupClassesItem);
        table.setContextMenu(contextMenu);
    }

    private void setupReceptionistContextMenu(TableView<Receptionist> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Receptionist");
        MenuItem editItem = new MenuItem("✏️ Edit Receptionist");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Receptionist");
        
        viewItem.setOnAction(e -> { Receptionist selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showReceptionistDetails(selected); });
        editItem.setOnAction(e -> { Receptionist selected = table.getSelectionModel().getSelectedItem(); if (selected != null) editReceptionist(selected); });
        deleteItem.setOnAction(e -> { Receptionist selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteReceptionistAsync(selected); });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupTrainerContextMenu(TableView<Trainer> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Trainer");
        MenuItem editItem = new MenuItem("✏️ Edit Trainer");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Trainer");
        
        viewItem.setOnAction(e -> { Trainer selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showTrainerDetails(selected); });
        editItem.setOnAction(e -> { Trainer selected = table.getSelectionModel().getSelectedItem(); if (selected != null) editTrainer(selected); });
        deleteItem.setOnAction(e -> { Trainer selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteTrainerAsync(selected); });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupCleaningStaffContextMenu(TableView<CleaningStaff> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Staff");
        MenuItem editItem = new MenuItem("✏️ Edit Staff");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Staff");
        
        viewItem.setOnAction(e -> { CleaningStaff selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showCleaningStaffDetails(selected); });
        editItem.setOnAction(e -> { CleaningStaff selected = table.getSelectionModel().getSelectedItem(); if (selected != null) editCleaningStaff(selected); });
        deleteItem.setOnAction(e -> { CleaningStaff selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteCleaningStaffAsync(selected); });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupObserverContextMenu(TableView<Observer> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Observer");
        MenuItem editItem = new MenuItem("✏️ Edit Observer");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Observer");
        
        viewItem.setOnAction(e -> { Observer selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showObserverDetails(selected); });
        editItem.setOnAction(e -> { Observer selected = table.getSelectionModel().getSelectedItem(); if (selected != null) editObserver(selected); });
        deleteItem.setOnAction(e -> { Observer selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteObserverAsync(selected); });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupOtherStaffContextMenu(TableView<OtherStaff> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Staff");
        MenuItem editItem = new MenuItem("✏️ Edit Staff");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Staff");
        
        viewItem.setOnAction(e -> { OtherStaff selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showOtherStaffDetails(selected); });
        editItem.setOnAction(e -> { OtherStaff selected = table.getSelectionModel().getSelectedItem(); if (selected != null) editOtherStaff(selected); });
        deleteItem.setOnAction(e -> { OtherStaff selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteOtherStaffAsync(selected); });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupAttendanceContextMenu(TableView<Attendance> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Details");
        
        viewItem.setOnAction(e -> { 
            Attendance selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) showAttendanceDetails(selected); 
        });
        
        contextMenu.getItems().add(viewItem);
        table.setContextMenu(contextMenu);
    }

    private void setupIncomeContextMenu(TableView<IncomeEntry> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Details");
        MenuItem deleteItem = new MenuItem("🗑️ Delete");
        viewItem.setOnAction(e -> { IncomeEntry selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showIncomeEntryDetails(selected); });
        deleteItem.setOnAction(e -> { IncomeEntry selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteIncomeEntryAsync(selected); });
        contextMenu.getItems().addAll(viewItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupLogsContextMenu(TableView<LogEntry> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Details");
        MenuItem deleteItem = new MenuItem("🗑️ Delete");
        viewItem.setOnAction(e -> { LogEntry selected = table.getSelectionModel().getSelectedItem(); if (selected != null) showLogDetails(selected); });
        deleteItem.setOnAction(e -> { LogEntry selected = table.getSelectionModel().getSelectedItem(); if (selected != null) deleteLogEntryAsync(selected); });
        contextMenu.getItems().addAll(viewItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupReportContextMenu(TableView<Report> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Report");
        MenuItem deleteItem = new MenuItem("🗑️ Delete");
        
        viewItem.setOnAction(e -> {
            Report selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                if (!selected.isRead()) {
                    markReportAsReadAsync(selected);
                }
                showReportDetails(selected);
            }
        });
        
        deleteItem.setOnAction(e -> {
            Report selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                deleteReportAsync(selected);
            }
        });
        
        contextMenu.getItems().addAll(viewItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupSubscriptionContextMenu(TableView<GymSubscription> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Subscription");
        MenuItem editItem = new MenuItem("✏️ Edit Subscription");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Subscription");
        
        viewItem.setOnAction(e -> { 
            GymSubscription selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) showSubscriptionDetails(selected); 
        });
        editItem.setOnAction(e -> { 
            GymSubscription selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) editSubscription(selected); 
        });
        deleteItem.setOnAction(e -> { 
            GymSubscription selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) deleteSubscriptionAsync(selected); 
        });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupGroupClassContextMenu(TableView<GroupClass> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Group Class");
        MenuItem editItem = new MenuItem("✏️ Edit Group Class");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Group Class");
        
        viewItem.setOnAction(e -> { 
            GroupClass selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) showGroupClassDetails(selected); 
        });
        editItem.setOnAction(e -> { 
            GroupClass selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) editGroupClass(selected); 
        });
        deleteItem.setOnAction(e -> { 
            GroupClass selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) deleteGroupClassAsync(selected); 
        });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    private void setupEquipmentContextMenu(TableView<Equipment> table) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem viewItem = new MenuItem("👁️ View Equipment");
        MenuItem editItem = new MenuItem("✏️ Edit Equipment");
        MenuItem deleteItem = new MenuItem("🗑️ Delete Equipment");
        
        viewItem.setOnAction(e -> { 
            Equipment selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) showEquipmentDetails(selected); 
        });
        editItem.setOnAction(e -> { 
            Equipment selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) editEquipment(selected); 
        });
        deleteItem.setOnAction(e -> { 
            Equipment selected = table.getSelectionModel().getSelectedItem(); 
            if (selected != null) deleteEquipmentAsync(selected); 
        });
        
        contextMenu.getItems().addAll(viewItem, editItem, deleteItem);
        table.setContextMenu(contextMenu);
    }

    // ========== Detail Display Methods ==========

    private void showAttendanceDetails(Attendance attendance) {
        String details = "Name: " + attendance.getName() + "\nType: " + attendance.getType() + 
                        "\nDate: " + attendance.getDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) +
                        "\nEntry Time: " + attendance.getEntryTime() + 
                        "\nExit Time: " + (attendance.getExitTime() != null ? attendance.getExitTime() : "Still Present");
        DetailsDialog.show(primaryStage, "Attendance Details", details);
    }

    private void showAdminDetails(Admin admin) {
        showLoadingOverlay("Loading admin details...");
        
        Task<JSONObject> task = new Task<JSONObject>() {
            @Override
            protected JSONObject call() throws Exception {
                return getCompleteUserDetails(admin.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            
            try {
                JSONObject details = task.getValue();
                if (details == null) {
                    showErrorDialog("Error", "Could not load admin details");
                    return;
                }
                
                JSONObject personalInfo = details.getJSONObject("personal_info");
                JSONObject accountInfo = details.getJSONObject("account_info");
                JSONArray workSchedule = details.getJSONArray("work_schedule");
                JSONArray recentActivities = details.getJSONArray("recent_activities");
                JSONObject statistics = details.getJSONObject("statistics");
                
                StringBuilder detailsText = new StringBuilder();
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                detailsText.append("            ADMIN DETAILS              \n");
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
                
                detailsText.append("👤 Personal Information:\n");
                detailsText.append("   • ID: ").append(personalInfo.getInt("id")).append("\n");
                detailsText.append("   • Name: ").append(personalInfo.getString("full_name")).append("\n");
                detailsText.append("   • Birth Date: ").append(personalInfo.optString("birth_date", "N/A")).append("\n");
                detailsText.append("   • Age: ").append(personalInfo.optInt("age", 0)).append(" years\n");
                detailsText.append("   • Phone: ").append(personalInfo.optString("phone", "N/A")).append("\n");
                detailsText.append("   • Email: ").append(personalInfo.optString("email", "N/A")).append("\n");
                detailsText.append("   • Joined: ").append(formatDateFromString(personalInfo.optString("joined_date", ""))).append("\n\n");
                
                detailsText.append("🔐 Account Information:\n");
                detailsText.append("   • User ID: ").append(accountInfo.getInt("user_id")).append("\n");
                detailsText.append("   • Username: ").append(accountInfo.getString("username")).append("\n");
                detailsText.append("   • Role: ").append(accountInfo.getString("role")).append("\n");
                detailsText.append("   • Account Age: ").append(accountInfo.optInt("account_age_days", 0)).append(" days\n\n");
                
                if (workSchedule.length() > 0) {
                    detailsText.append("📅 Work Schedule:\n");
                    for (int i = 0; i < workSchedule.length(); i++) {
                        JSONObject schedule = workSchedule.getJSONObject(i);
                        detailsText.append("   • Days: ").append(schedule.optString("work_days", "N/A")).append("\n");
                        detailsText.append("   • Time: ").append(schedule.optString("work_time", "N/A")).append("\n");
                        detailsText.append("   • Card: ").append(schedule.optString("card_code", "N/A")).append(" (").append(schedule.optString("card_status", "N/A")).append(")\n");
                    }
                    detailsText.append("\n");
                }
                
                detailsText.append("📊 Statistics:\n");
                detailsText.append("   • Total Activities: ").append(statistics.optInt("total_activities", 0)).append("\n");
                detailsText.append("   • Payments Handled: ").append(statistics.optInt("total_payments_handled", 0)).append("\n");
                detailsText.append("   • Reports Submitted: ").append(statistics.optInt("total_reports_submitted", 0)).append("\n");
                detailsText.append("   • Last Activity: ").append(formatDateTimeFromString(statistics.optString("last_activity", ""))).append("\n\n");
                
                if (recentActivities.length() > 0) {
                    detailsText.append("📝 Recent Activities (Last 5):\n");
                    int count = Math.min(recentActivities.length(), 5);
                    for (int i = 0; i < count; i++) {
                        JSONObject activity = recentActivities.getJSONObject(i);
                        detailsText.append("   • ").append(activity.optString("action_type", "Unknown"))
                                  .append(" on ").append(activity.optString("target_table", "Unknown"))
                                  .append(" at ").append(formatDateTimeFromString(activity.optString("action_time", ""))).append("\n");
                    }
                }
                
                detailsText.append("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Admin Details", detailsText.toString());
                
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not parse admin details: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            showErrorDialog("Error", "Could not load admin details: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadAdminDetailsTask").start();
    }

    private void showMemberDetails(Member member) {
        showLoadingOverlay("Loading member details...");
        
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
                
                DetailsDialog.show(primaryStage, "Member Details", detailsText.toString());
                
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

    private void showReceptionistDetails(Receptionist rec) {
        showLoadingOverlay("Loading receptionist details...");
        
        Task<JSONObject> task = new Task<JSONObject>() {
            @Override
            protected JSONObject call() throws Exception {
                return getCompleteUserDetails(rec.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            
            try {
                JSONObject details = task.getValue();
                if (details == null) {
                    showErrorDialog("Error", "Could not load receptionist details");
                    return;
                }
                
                JSONObject personalInfo = details.getJSONObject("personal_info");
                JSONObject accountInfo = details.getJSONObject("account_info");
                JSONArray workSchedule = details.getJSONArray("work_schedule");
                JSONArray recentActivities = details.getJSONArray("recent_activities");
                JSONArray handledPayments = details.getJSONArray("handled_payments");
                JSONObject statistics = details.getJSONObject("statistics");
                
                StringBuilder detailsText = new StringBuilder();
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                detailsText.append("         RECEPTIONIST DETAILS          \n");
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
                
                detailsText.append("👤 Personal Information:\n");
                detailsText.append("   • ID: ").append(personalInfo.getInt("id")).append("\n");
                detailsText.append("   • Name: ").append(personalInfo.getString("full_name")).append("\n");
                detailsText.append("   • Birth Date: ").append(personalInfo.optString("birth_date", "N/A")).append("\n");
                detailsText.append("   • Age: ").append(personalInfo.optInt("age", 0)).append(" years\n");
                detailsText.append("   • Phone: ").append(personalInfo.optString("phone", "N/A")).append("\n");
                detailsText.append("   • Email: ").append(personalInfo.optString("email", "N/A")).append("\n");
                detailsText.append("   • Joined: ").append(formatDateFromString(personalInfo.optString("joined_date", ""))).append("\n\n");
                
                detailsText.append("🔐 Account Information:\n");
                detailsText.append("   • User ID: ").append(accountInfo.getInt("user_id")).append("\n");
                detailsText.append("   • Username: ").append(accountInfo.getString("username")).append("\n");
                detailsText.append("   • Role: ").append(accountInfo.getString("role")).append("\n\n");
                
                if (workSchedule.length() > 0) {
                    detailsText.append("📅 Work Schedule:\n");
                    for (int i = 0; i < workSchedule.length(); i++) {
                        JSONObject schedule = workSchedule.getJSONObject(i);
                        detailsText.append("   • Days: ").append(schedule.optString("work_days", "N/A")).append("\n");
                        detailsText.append("   • Time: ").append(schedule.optString("work_time", "N/A")).append("\n");
                        detailsText.append("   • Card: ").append(schedule.optString("card_code", "N/A")).append(" (").append(schedule.optString("card_status", "N/A")).append(")\n");
                    }
                    detailsText.append("\n");
                }
                
                detailsText.append("📊 Statistics:\n");
                detailsText.append("   • Total Activities: ").append(statistics.optInt("total_activities", 0)).append("\n");
                detailsText.append("   • Payments Handled: ").append(statistics.optInt("total_payments_handled", 0)).append("\n");
                detailsText.append("   • Last Activity: ").append(formatDateTimeFromString(statistics.optString("last_activity", ""))).append("\n\n");
                
                if (handledPayments.length() > 0) {
                    detailsText.append("💰 Recent Payments Handled:\n");
                    int count = Math.min(handledPayments.length(), 5);
                    for (int i = 0; i < count; i++) {
                        JSONObject payment = handledPayments.getJSONObject(i);
                        detailsText.append("   • ").append(payment.getString("subscriber_name"))
                                  .append(": ").append(String.format("%,.2f", payment.getDouble("amount")))
                                  .append(" ").append(payment.getString("currency"))
                                  .append(" (").append(payment.getString("payment_type")).append(")\n");
                    }
                    detailsText.append("\n");
                }
                
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Receptionist Details", detailsText.toString());
                
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not parse receptionist details: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            showErrorDialog("Error", "Could not load receptionist details: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadReceptionistDetailsTask").start();
    }

    private void showTrainerDetails(Trainer trainer) {
        showLoadingOverlay("Loading trainer details...");
        
        Task<JSONObject> task = new Task<JSONObject>() {
            @Override
            protected JSONObject call() throws Exception {
                return getCompleteTrainerDetails(trainer.getId());
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            
            try {
                JSONObject details = task.getValue();
                if (details == null) {
                    showErrorDialog("Error", "Could not load trainer details");
                    return;
                }
                
                JSONObject personalInfo = details.getJSONObject("personal_info");
                JSONObject professionalInfo = details.getJSONObject("professional_info");
                JSONArray workSchedule = details.getJSONArray("work_schedule");
                JSONArray assignedGroupSessions = details.getJSONArray("assigned_group_sessions");
                JSONArray assignedSubscriptions = details.getJSONArray("assigned_subscriptions");
                JSONArray attendanceHistory = details.getJSONArray("attendance_history");
                JSONObject statistics = details.getJSONObject("statistics");
                
                StringBuilder detailsText = new StringBuilder();
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                detailsText.append("            TRAINER DETAILS            \n");
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
                
                detailsText.append("👤 Personal Information:\n");
                detailsText.append("   • ID: ").append(personalInfo.getInt("id")).append("\n");
                detailsText.append("   • Name: ").append(personalInfo.getString("full_name")).append("\n");
                detailsText.append("   • Birth Date: ").append(personalInfo.optString("birth_date", "N/A")).append("\n");
                detailsText.append("   • Age: ").append(personalInfo.optInt("age", 0)).append(" years\n");
                detailsText.append("   • Phone: ").append(personalInfo.optString("phone", "N/A")).append("\n");
                detailsText.append("   • Guardian Phone: ").append(personalInfo.optString("parent_phone", "N/A")).append("\n");
                detailsText.append("   • Email: ").append(personalInfo.optString("email", "N/A")).append("\n");
                detailsText.append("   • Joined: ").append(formatDateFromString(personalInfo.optString("joined_date", ""))).append("\n\n");
                
                detailsText.append("💼 Professional Information:\n");
                detailsText.append("   • Employee ID: ").append(professionalInfo.getInt("employee_id")).append("\n");
                detailsText.append("   • Job Type: ").append(professionalInfo.getString("job_type")).append("\n");
                detailsText.append("   • Specialty: ").append(professionalInfo.optString("specialty", "General")).append("\n");
                detailsText.append("   • Experience: ").append(professionalInfo.optInt("experience_years", 0)).append(" years\n\n");
                
                if (workSchedule.length() > 0) {
                    detailsText.append("📅 Work Schedule:\n");
                    for (int i = 0; i < workSchedule.length(); i++) {
                        JSONObject schedule = workSchedule.getJSONObject(i);
                        detailsText.append("   • Days: ").append(schedule.optString("work_days", "N/A")).append("\n");
                        detailsText.append("   • Time: ").append(schedule.optString("work_time", "N/A")).append("\n");
                        detailsText.append("   • Card: ").append(schedule.optString("card_code", "N/A")).append(" (").append(schedule.optString("card_status", "N/A")).append(")\n");
                    }
                    detailsText.append("\n");
                }
                
                if (assignedGroupSessions.length() > 0) {
                    detailsText.append("👥 Assigned Group Sessions:\n");
                    for (int i = 0; i < assignedGroupSessions.length(); i++) {
                        JSONObject session = assignedGroupSessions.getJSONObject(i);
                        detailsText.append("   ").append(i + 1).append(". ").append(session.getString("session_name")).append("\n");
                        detailsText.append("      • Specialty: ").append(session.optString("specialty", "N/A")).append("\n");
                        detailsText.append("      • Schedule: ").append(session.optString("schedule_days", "N/A"))
                                  .append(" at ").append(session.optString("schedule_time", "N/A")).append("\n");
                        detailsText.append("      • Participants: ").append(session.getInt("current_participants"))
                                  .append("/").append(session.getInt("max_participants")).append("\n");
                        detailsText.append("      • Price: ").append(String.format("%,.2f", session.getDouble("price")))
                                  .append(" ").append(session.getString("currency")).append("\n");
                    }
                    detailsText.append("\n");
                }
                
                if (assignedSubscriptions.length() > 0) {
                    detailsText.append("📋 Assigned Subscriptions:\n");
                    for (int i = 0; i < assignedSubscriptions.length(); i++) {
                        JSONObject sub = assignedSubscriptions.getJSONObject(i);
                        detailsText.append("   • ").append(sub.getString("subscription_name"))
                                  .append(" (").append(String.format("%,.2f", sub.getDouble("price")))
                                  .append(" ").append(sub.getString("currency")).append(")\n");
                    }
                    detailsText.append("\n");
                }
                
                detailsText.append("📊 Statistics:\n");
                detailsText.append("   • Total Sessions: ").append(statistics.optInt("total_sessions_assigned", 0)).append("\n");
                detailsText.append("   • Total Subscriptions: ").append(statistics.optInt("total_subscriptions_assigned", 0)).append("\n");
                detailsText.append("   • Total Attendance: ").append(statistics.optInt("total_attendance", 0)).append("\n");
                detailsText.append("   • Last Attendance: ").append(formatDateTimeFromString(statistics.optString("last_attendance", ""))).append("\n\n");
                
                detailsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Trainer Details", detailsText.toString());
                
            } catch (Exception ex) {
                showErrorDialog("Error", "Could not parse trainer details: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            showErrorDialog("Error", "Could not load trainer details: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "LoadTrainerDetailsTask").start();
    }

    private void showSubscriptionDetails(GymSubscription subscription) {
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
                        detailsText.append("      • Phone: ").append(trainer.optString("phone", "N/A")).append("\n");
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
                
                DetailsDialog.show(primaryStage, "Subscription Details", detailsText.toString());
                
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

    private void showGroupClassDetails(GroupClass groupClass) {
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
                    for (int i = 0; i < activeMembers.length(); i++) {
                        JSONObject member = activeMembers.getJSONObject(i);
                        detailsText.append("   ").append(i + 1).append(". ").append(member.getString("member_name")).append("\n");
                        detailsText.append("      • Joined: ").append(member.getString("joined_date")).append("\n");
                        detailsText.append("      • Sessions: ").append(member.getInt("sessions_used"))
                                  .append("/").append(member.getInt("sessions_purchased"))
                                  .append(" (").append(member.getInt("remaining_sessions")).append(" left)\n");
                        detailsText.append("      • Status: ").append(member.getString("status")).append("\n");
                    }
                }
                
                detailsText.append("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                
                DetailsDialog.show(primaryStage, "Group Class Details", detailsText.toString());
                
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

    private void showEquipmentDetails(Equipment equipment) {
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
                
                DetailsDialog.show(primaryStage, "Equipment Details", detailsText.toString());
                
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

    private void showCleaningStaffDetails(CleaningStaff staff) {
        String details = "Name: " + staff.getFullName() + 
                        "\nBirth Date: " + (staff.getBirthDate() != null ? staff.getBirthDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A") +
                        "\nPhone: " + staff.getPhone() + "\nGuardian Phone: " + staff.getGuardianPhone() +
                        "\nEmail: " + staff.getEmail() + "\nWork Days: " + staff.getWorkDays() +
                        "\nWork Hours: " + staff.getWorkHours();
        DetailsDialog.show(primaryStage, "Cleaning Staff Details", details);
    }

    private void showObserverDetails(Observer observer) {
        String details = "Name: " + observer.getFullName() + 
                        "\nBirth Date: " + (observer.getBirthDate() != null ? observer.getBirthDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A") +
                        "\nPhone: " + observer.getPhone() + "\nGuardian Phone: " + observer.getGuardianPhone() +
                        "\nEmail: " + observer.getEmail() + "\nWork Days: " + observer.getWorkDays() +
                        "\nWork Hours: " + observer.getWorkHours();
        DetailsDialog.show(primaryStage, "Observer Details", details);
    }

    private void showOtherStaffDetails(OtherStaff staff) {
        String details = "Name: " + staff.getFullName() + 
                        "\nJob: " + staff.getJobTitle() + "\nBirth Date: " + (staff.getBirthDate() != null ? staff.getBirthDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A") +
                        "\nPhone: " + staff.getPhone() + "\nGuardian Phone: " + staff.getGuardianPhone() +
                        "\nEmail: " + staff.getEmail() + "\nWork Days: " + staff.getWorkDays() +
                        "\nWork Hours: " + staff.getWorkHours();
        DetailsDialog.show(primaryStage, "Staff Details", details);
    }

    private void showReportDetails(Report report) {
        String details = "Report #: " + report.getId() + "\nDate: " + report.getDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) +
                        "\nReported By: " + report.getReporterName() + 
                        "\nSubject: " + report.getSubject() + "\n\nDescription:\n" + report.getDescription();
        DetailsDialog.show(primaryStage, "Report Details", details);
    }

    private void showIncomeEntryDetails(IncomeEntry entry) {
        String details = "Subscription: " + entry.getSubscriptionName() + "\nAmount: " + entry.getFormattedAmount() + 
                        "\nDate: " + entry.getDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        DetailsDialog.show(primaryStage, "Income Details", details);
    }

    private void showLogDetails(LogEntry log) {
        String details = "ID: " + log.getId() + 
                        "\nOperator: " + log.getOperatorName() +
                        "\nAction: " + log.getFormattedActionType() + 
                        "\nTarget: " + log.getTargetName() +
                        "\nTime: " + log.getFormattedActionTime();
        DetailsDialog.show(primaryStage, "Log Details", details);
    }

    // ========== Helper Methods for Date Formatting ==========
    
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

    // ========== Edit Methods ==========

    private void editAdmin(Admin admin) {
        try {
            add_admin editPage = new add_admin();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(admin.getId(), "user");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Admin page: " + ex.getMessage());
        }
    }

    private void editMember(Member member) {
        try {
            add_member editPage = new add_member();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(member.getId(), "subscriber");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Member page: " + ex.getMessage());
        }
    }

    private void editReceptionist(Receptionist rec) {
        try {
            add_receptionist editPage = new add_receptionist();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(rec.getId(), "receptionist");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Receptionist page: " + ex.getMessage());
        }
    }

    private void editTrainer(Trainer trainer) {
        try {
            add_trainer editPage = new add_trainer();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(trainer.getId(), "employee");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Trainer page: " + ex.getMessage());
        }
    }

    private void editCleaningStaff(CleaningStaff staff) {
        try {
            add_cleaning_staff editPage = new add_cleaning_staff();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(staff.getId(), "employee");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Staff page: " + ex.getMessage());
        }
    }

    private void editObserver(Observer observer) {
        try {
            add_observer editPage = new add_observer();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(observer.getId(), "employee");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Observer page: " + ex.getMessage());
        }
    }

    private void editOtherStaff(OtherStaff staff) {
        try {
            add_other_staff editPage = new add_other_staff();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(staff.getId(), "employee");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Staff page: " + ex.getMessage());
        }
    }

    private void editSubscription(GymSubscription subscription) {
        try {
            add_subscription editPage = new add_subscription();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(subscription.getId(), "subscription");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Subscription page: " + ex.getMessage());
        }
    }

    private void editGroupClass(GroupClass groupClass) {
        try {
            add_group_class editPage = new add_group_class();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(groupClass.getId(), "group_session");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Group Class page: " + ex.getMessage());
        }
    }

    private void editEquipment(Equipment equipment) {
        try {
            add_equipment editPage = new add_equipment();
            editPage.setUserData(currentUserId, currentGymId, currentUsername);
            editPage.setEditId(equipment.getId(), "machine");
            Stage stage = new Stage();
            editPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Edit Equipment page: " + ex.getMessage());
        }
    }

    // ========== Add Page Methods ==========

    private void openAddAdmin() {
        try {
            add_admin addPage = new add_admin();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Admin page: " + ex.getMessage());
        }
    }

    private void openAddMember() {
        try {
            add_member addPage = new add_member();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Member page: " + ex.getMessage());
        }
    }

    private void openAddReceptionist() {
        try {
            add_receptionist addPage = new add_receptionist();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Receptionist page: " + ex.getMessage());
        }
    }

    private void openAddTrainer() {
        try {
            add_trainer addPage = new add_trainer();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Trainer page: " + ex.getMessage());
        }
    }

    private void openAddCleaningStaff() {
        try {
            add_cleaning_staff addPage = new add_cleaning_staff();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Cleaning Staff page: " + ex.getMessage());
        }
    }

    private void openAddObserver() {
        try {
            add_observer addPage = new add_observer();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Observer page: " + ex.getMessage());
        }
    }

    private void openAddOtherStaff() {
        try {
            add_other_staff addPage = new add_other_staff();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Staff page: " + ex.getMessage());
        }
    }

    private void openAddSubscription() {
        try {
            add_subscription addPage = new add_subscription();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Subscription page: " + ex.getMessage());
        }
    }

    private void openAddGroupClass() {
        try {
            add_group_class addPage = new add_group_class();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Group Class page: " + ex.getMessage());
        }
    }

    private void openAddEquipment() {
        try {
            add_equipment addPage = new add_equipment();
            addPage.setUserData(currentUserId, currentGymId, currentUsername);
            Stage stage = new Stage();
            addPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Add Equipment page: " + ex.getMessage());
        }
    }

    private void openManageSubscriptionsPage(Member member) {
        try {
            manage_subscriptions subscriptionsPage = new manage_subscriptions();
            subscriptionsPage.setMemberData(member, currentGymId, currentUserId);
            Stage stage = new Stage();
            subscriptionsPage.start(stage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Manage Subscriptions page: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    
    private void openManageGroupClassesPage(Member member) {
        try {
            controller.manage_group_classes managePage = new controller.manage_group_classes();
            Stage manageStage = new Stage();
            
            controller.receptionist_dashboard.Member recMember = 
                new controller.receptionist_dashboard.Member(
                    member.getId(), 
                    member.getFullName(),
                    member.getBirthDate(), 
                    member.getPhone(), 
                    member.getGuardianPhone(), 
                    member.getEmail(),
                    null
                );
            
            managePage.setMemberData(recMember, currentGymId, currentUserId);
            
            manageStage.setOnHiding(event -> {
                loadSubscribersAsync();
                loadGroupSessionsAsync();
                loadAttendanceAsync();
            });
            
            managePage.start(manageStage);
        } catch (Exception ex) {
            showErrorDialog("Error", "Could not open Manage Group Classes page: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // ========== دالة التسجيل المباشر في Java (اسم مختلف عن دالة BaseDashboard) ==========

    /**
     * تسجيل عملية في سجل النشاطات (إصدار خاص بالـ manager)
     * استخدام: logActivityDirect("DELETE_ADMIN", "users", admin.getId(), admin.getFullName());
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

    // ========== Delete Methods مع التسجيل المباشر في Java أولاً ==========

    private void deleteAdminAsync(Admin admin) {
        showConfirmDialog("Delete Admin", "Are you sure you want to delete " + admin.getFullName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_ADMIN", "users", admin.getId(), admin.getFullName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط (بدون تسجيل)
                    JSONObject params = new JSONObject();
                    params.put("p_user_id", admin.getId());
                    params.put("p_operator_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_user", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadAdminsAsync();
                showInfoDialog("Success", "Admin deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete admin: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteAdminTask").start();
        });
    }

    private void deleteMemberAsync(Member member) {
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
                loadSubscribersAsync();
                showInfoDialog("Success", "Member deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete member: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteMemberTask").start();
        });
    }

    private void deleteReceptionistAsync(Receptionist rec) {
        showConfirmDialog("Delete Receptionist", "Are you sure you want to delete " + rec.getFullName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_RECEPTIONIST", "users", rec.getId(), rec.getFullName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_user_id", rec.getId());
                    params.put("p_operator_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_user", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadReceptionistsAsync();
                showInfoDialog("Success", "Receptionist deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete receptionist: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteReceptionistTask").start();
        });
    }

    private void deleteTrainerAsync(Trainer trainer) {
        showConfirmDialog("Delete Trainer", "Are you sure you want to delete " + trainer.getFullName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_TRAINER", "employees", trainer.getId(), trainer.getFullName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_employee_id", trainer.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_employee", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadTrainersAsync();
                showInfoDialog("Success", "Trainer deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete trainer: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteTrainerTask").start();
        });
    }

    private void deleteCleaningStaffAsync(CleaningStaff staff) {
        showConfirmDialog("Delete Staff", "Are you sure you want to delete " + staff.getFullName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_CLEANING", "employees", staff.getId(), staff.getFullName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_employee_id", staff.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_employee", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadEmployeesAsync();
                showInfoDialog("Success", "Staff deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete staff: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteCleaningStaffTask").start();
        });
    }

    private void deleteObserverAsync(Observer observer) {
        showConfirmDialog("Delete Observer", "Are you sure you want to delete " + observer.getFullName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_OBSERVER", "employees", observer.getId(), observer.getFullName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_employee_id", observer.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_employee", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadEmployeesAsync();
                showInfoDialog("Success", "Observer deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete observer: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteObserverTask").start();
        });
    }

    private void deleteOtherStaffAsync(OtherStaff staff) {
        showConfirmDialog("Delete Staff", "Are you sure you want to delete " + staff.getFullName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_STAFF", "employees", staff.getId(), staff.getFullName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_employee_id", staff.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_employee", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadEmployeesAsync();
                showInfoDialog("Success", "Staff deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete staff: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteOtherStaffTask").start();
        });
    }

    private void deleteSubscriptionAsync(GymSubscription subscription) {
        showConfirmDialog("Delete Subscription", "Are you sure you want to delete this subscription?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_SUBSCRIPTION", "subscriptions", subscription.getId(), subscription.getName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_subscription_id", subscription.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_subscription", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadSubscriptionsAsync();
                showInfoDialog("Success", "Subscription deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete subscription: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteSubscriptionTask").start();
        });
    }

    private void deleteGroupClassAsync(GroupClass groupClass) {
        showConfirmDialog("Delete Group Class", "Are you sure you want to delete " + groupClass.getClassName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_GROUP_CLASS", "group_sessions", groupClass.getId(), groupClass.getClassName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_session_id", groupClass.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_group_session", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadGroupSessionsAsync();
                showInfoDialog("Success", "Group class deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete group class: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteGroupClassTask").start();
        });
    }

    private void deleteEquipmentAsync(Equipment equipment) {
        showConfirmDialog("Delete Equipment", "Are you sure you want to delete " + equipment.getName() + "?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_EQUIPMENT", "machines", equipment.getId(), equipment.getName());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_machine_id", equipment.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_machine", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadMachinesAsync();
                showInfoDialog("Success", "Equipment deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete equipment: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteEquipmentTask").start();
        });
    }

    private void deleteIncomeEntryAsync(IncomeEntry entry) {
        showConfirmDialog("Delete Income Entry", "Are you sure you want to delete this income entry?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    String entryName = entry.getSubscriptionName() + " - " + entry.getFormattedAmount();
                    logActivityDirect("DELETE_PAYMENT", "payments", entry.getId(), entryName);
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_payment_id", entry.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_payment", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadIncomeAsync();
                showInfoDialog("Success", "Income entry deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete income entry: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteIncomeEntryTask").start();
        });
    }

    private void deleteLogEntryAsync(LogEntry log) {
        showConfirmDialog("Delete Log Entry", "Are you sure you want to delete this log entry?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // سجلات العمليات لا تحتاج تسجيل (حذف سجل)
                    JSONObject params = new JSONObject();
                    params.put("p_log_id", log.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    callRPC("delete_log_entry", params);
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadActivityLogsAsync();
                showInfoDialog("Success", "Log entry deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete log entry: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteLogEntryTask").start();
        });
    }

    private void deleteReportAsync(Report report) {
        showConfirmDialog("Delete Report", "Are you sure you want to delete this report?", () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // 1️⃣ تسجيل العملية أولاً في Java
                    logActivityDirect("DELETE_REPORT", "reports", report.getId(), report.getSubject());
                    
                    // 2️⃣ ثم استدعاء RPC للحذف فقط
                    JSONObject params = new JSONObject();
                    params.put("p_report_id", report.getId());
                    params.put("p_user_id", currentUserId);
                    params.put("p_gym_id", currentGymId);
                    
                    JSONObject result = callRPC("delete_report", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadReportsAsync();
                showInfoDialog("Success", "Report deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete report: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteReportTask").start();
        });
    }

    private void deleteAllIncomeEntriesAsync() {
        if (incomeEntries.isEmpty()) {
            showWarningDialog("No Entries", "There are no income entries to delete.");
            return;
        }
        
        int count = incomeEntries.size();
        String message = count == 1 ? "Are you sure you want to delete the only income entry?" : 
                                      "Are you sure you want to delete all " + count + " income entries?";
        
        showConfirmDialog("Delete All Income Entries", message, () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    // حذف كل المدفوعات (سيتم تسجيل كل دفعة على حدة)
                    JSONObject params = new JSONObject();
                    params.put("p_gym_id", currentGymId);
                    params.put("p_user_id", currentUserId);
                    
                    JSONObject result = callRPC("delete_all_payments", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadIncomeAsync();
                showInfoDialog("Success", "All income entries deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete income entries: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteAllIncomeTask").start();
        });
    }

    private void deleteAllReportsAsync() {
        if (reports.isEmpty()) {
            showWarningDialog("No Entries", "There are no reports to delete.");
            return;
        }
        
        int count = reports.size();
        String message = count == 1 ? "Are you sure you want to delete the only report?" : 
                                      "Are you sure you want to delete all " + count + " reports?";
        
        showConfirmDialog("Delete All Reports", message, () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    JSONObject params = new JSONObject();
                    params.put("p_gym_id", currentGymId);
                    params.put("p_user_id", currentUserId);
                    
                    JSONObject result = callRPC("delete_all_reports", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadReportsAsync();
                showInfoDialog("Success", "All reports deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete reports: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteAllReportsTask").start();
        });
    }

    private void deleteAllLogsAsync(String logType) {
        if (logEntries.isEmpty()) {
            showWarningDialog("No Entries", "There are no log entries to delete.");
            return;
        }
        
        int count = logEntries.size();
        String message = "Are you sure you want to delete all " + count + " log entries?";
        
        showConfirmDialog("Delete All Logs", message, () -> {
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    JSONObject params = new JSONObject();
                    params.put("p_gym_id", currentGymId);
                    params.put("p_user_id", currentUserId);
                    
                    JSONObject result = callRPC("delete_all_logs", params);
                    
                    return null;
                }
            };
            
            task.setOnSucceeded(e -> {
                loadActivityLogsAsync();
                showInfoDialog("Success", "All log entries deleted successfully!");
            });
            
            task.setOnFailed(e -> {
                Throwable ex = task.getException();
                showErrorDialog("Error", "Could not delete logs: " + ex.getMessage());
            });
            
            new Thread(task, "DeleteAllLogsTask").start();
        });
    }

    private void markReportAsReadAsync(Report report) {
        showLoadingOverlay("Marking report as read...");
        
        Task<Boolean> task = new Task<Boolean>() {
            @Override
            protected Boolean call() throws Exception {
                JSONObject params = new JSONObject();
                params.put("p_report_id", report.getId());
                params.put("p_user_id", currentUserId);
                params.put("p_gym_id", currentGymId);
                
                JSONObject result = callRPC("mark_report_as_read", params);
                return result != null && result.optBoolean("success", false);
            }
        };
        
        task.setOnSucceeded(e -> {
            hideLoadingOverlay();
            boolean success = task.getValue();
            if (success) {
                report.setRead(true);
                
                if (reportsTable != null) {
                    reportsTable.refresh();
                }
                
                long unreadCount = reports.stream().filter(r -> !r.isRead()).count();
                updateReportsNotification(unreadCount);
            }
        });
        
        task.setOnFailed(e -> {
            hideLoadingOverlay();
            Throwable ex = task.getException();
            System.err.println("Error marking report as read: " + ex.getMessage());
            ex.printStackTrace();
        });
        
        new Thread(task, "MarkReportAsReadTask").start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}