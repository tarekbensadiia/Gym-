// ==================== ملف: controller/manage_group_classes.java (معدل بالكامل) ====================
package controller;

import controller.dialogs.*;
import controller.receptionist_dashboard.Member;
import util.SupabaseConnection;

import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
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
import javafx.stage.Modality;
import javafx.stage.StageStyle;
import javafx.util.Callback;
import javafx.animation.FadeTransition;
import javafx.animation.RotateTransition;
import javafx.util.Duration;

import javax.smartcardio.*;
import java.util.List;
import java.util.concurrent.Future;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.net.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class manage_group_classes extends Application {

    private static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    private static final Color ORANGE_DARK = Color.rgb(255, 140, 0);
    private static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    private static final Color GREEN_SUCCESS = Color.rgb(40, 167, 69);
    private static final Color BLUE_INFO = Color.rgb(23, 162, 184);
    private static final Color RED_DANGER = Color.rgb(220, 53, 69);
    
    // ثوابت Supabase
    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    
    // بيانات المستخدم
    private int currentUserId;
    private int currentGymId;
    private Member currentMember;
    
    // قائمة الحصص الجماعية المتاحة للاشتراك
    private ObservableList<GroupClass> availableGroupClasses = FXCollections.observableArrayList();
    
    // قائمة اشتراكات المشترك الحالي مع إمكانية البحث
    private ObservableList<MemberGroupClass> memberClasses = FXCollections.observableArrayList();
    private FilteredList<MemberGroupClass> filteredMemberClasses;
    private TableView<MemberGroupClass> memberClassesTable;
    
    private Stage primaryStage;
    private DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private DateTimeFormatter dbDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    // للتعامل مع قارئ البطاقات
    private ExecutorService cardReaderExecutor;
    private volatile boolean isScanning = false;
    private Future<?> cardReadingFuture;

    // نموذج بيانات الحصة الجماعية (للعرض في نافذة الاختيار)
    public static class GroupClass {
        private int id;
        private final SimpleStringProperty name;
        private final SimpleStringProperty trainerName;
        private final SimpleStringProperty specialty;
        private final SimpleStringProperty days;
        private final SimpleStringProperty timeRange;
        private final SimpleStringProperty price;
        private int trainerId;
        private double priceValue;
        private String currency;
        
        public GroupClass(JSONObject json) {
            this.id = json.optInt("id", -1);
            this.name = new SimpleStringProperty(json.optString("name", ""));
            
            // معلومات المدرب
            JSONObject trainer = json.optJSONObject("trainer");
            if (trainer != null) {
                JSONObject person = trainer.optJSONObject("person");
                if (person != null) {
                    String fullName = person.optString("full_name", "");
                    this.trainerName = new SimpleStringProperty(fullName);
                } else {
                    this.trainerName = new SimpleStringProperty("");
                }
                this.trainerId = trainer.optInt("id", -1);
            } else {
                this.trainerName = new SimpleStringProperty("");
                this.trainerId = -1;
            }
            
            this.specialty = new SimpleStringProperty(json.optString("specialty", ""));
            
            // معالجة الأيام بشكل صحيح
            String daysValue = "";
            if (json.has("days") && !json.isNull("days")) {
                try {
                    JSONArray daysArray = json.getJSONArray("days");
                    List<String> dayList = new ArrayList<>();
                    for (int j = 0; j < daysArray.length(); j++) {
                        dayList.add(daysArray.getString(j));
                    }
                    daysValue = String.join(", ", dayList);
                } catch (Exception e) {
                    daysValue = json.optString("days", "");
                }
            }
            this.days = new SimpleStringProperty(daysValue);
            
            this.timeRange = new SimpleStringProperty(json.optString("time_range", ""));
            
            // السعر والعملة
            this.priceValue = json.optDouble("price", 0.0);
            this.currency = json.optString("currency", "DZD");
            this.price = new SimpleStringProperty(String.format("%.2f %s", priceValue, currency));
        }
        
        public int getId() { return id; }
        public int getTrainerId() { return trainerId; }
        public double getPriceValue() { return priceValue; }
        public String getCurrency() { return currency; }
        public String getName() { return name.get(); }
        public String getTrainerName() { return trainerName.get(); }
        public String getSpecialty() { return specialty.get(); }
        public String getDays() { return days.get(); }
        public String getTimeRange() { return timeRange.get(); }
        public String getPrice() { return price.get(); }
        
        @Override
        public String toString() {
            return getName() + " - " + getTrainerName();
        }
    }
    
    // نموذج بيانات اشتراك المشترك في حصة جماعية
    public static class MemberGroupClass {
        private int id;
        private final SimpleStringProperty memberName;
        private final SimpleStringProperty className;
        private final SimpleStringProperty trainerName;
        private final SimpleStringProperty registrationDate;
        private final SimpleStringProperty sessions;
        private final SimpleStringProperty sessionsUsed;
        private final SimpleStringProperty sessionsPurchased;
        private final SimpleStringProperty price;
        private final SimpleStringProperty status;
        private int memberId;
        private int classId;
        private int purchased;
        private int used;
        
        public MemberGroupClass(JSONObject json) {
            this.id = json.optInt("id", -1);
            this.memberId = json.optInt("subscriber_id", -1);
            this.classId = json.optInt("group_session_id", -1);
            
            this.memberName = new SimpleStringProperty(json.optString("subscriber_name", ""));
            this.className = new SimpleStringProperty(json.optString("class_name", ""));
            this.trainerName = new SimpleStringProperty(json.optString("trainer_name", ""));
            this.registrationDate = new SimpleStringProperty(formatDate(json.optString("registration_date", "")));
            
            this.purchased = json.optInt("sessions_purchased", 0);
            this.used = json.optInt("sessions_used", 0);
            
            this.sessionsPurchased = new SimpleStringProperty(String.valueOf(purchased));
            this.sessionsUsed = new SimpleStringProperty(String.valueOf(used));
            
            this.sessions = new SimpleStringProperty(used + "/" + purchased);
            
            double priceValue = json.optDouble("price_paid", 0.0);
            String currency = json.optString("currency", "DZD");
            this.price = new SimpleStringProperty(String.format("%.2f %s", priceValue, currency));
            
            int remaining = purchased - used;
            String statusValue = remaining <= 0 ? "Completed" : "Active";
            this.status = new SimpleStringProperty(statusValue);
        }
        
        private static String formatDate(String dateStr) {
            if (dateStr == null || dateStr.isEmpty() || dateStr.equals("null")) return "";
            try {
                return LocalDate.parse(dateStr).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            } catch (Exception e) {
                return dateStr;
            }
        }
        
        public int getId() { return id; }
        public int getMemberId() { return memberId; }
        public int getClassId() { return classId; }
        public int getPurchased() { return purchased; }
        public int getUsed() { return used; }
        public int getRemaining() { return purchased - used; }
        public String getMemberName() { return memberName.get(); }
        public String getClassName() { return className.get(); }
        public String getTrainerName() { return trainerName.get(); }
        public String getRegistrationDate() { return registrationDate.get(); }
        public String getSessions() { return sessions.get(); }
        public String getSessionsUsed() { return sessionsUsed.get(); }
        public String getSessionsPurchased() { return sessionsPurchased.get(); }
        public String getPrice() { return price.get(); }
        public String getStatus() { return status.get(); }
        
        public void updateSessions(int newUsed) {
            this.used = newUsed;
            this.sessionsUsed.set(String.valueOf(newUsed));
            this.sessions.set(newUsed + "/" + purchased);
            
            int remaining = purchased - newUsed;
            String statusValue = remaining <= 0 ? "Completed" : "Active";
            this.status.set(statusValue);
        }
    }

    public void setMemberData(Member member, int gymId, int userId) {
        this.currentMember = member;
        this.currentGymId = gymId;
        this.currentUserId = userId;
        
        String fullName = member.getFullName();
        System.out.println("Member data set: " + fullName + " (ID: " + member.getId() + ")");
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        
        loadAvailableGroupClasses();
        loadMemberGroupClasses();
        
        filteredMemberClasses = new FilteredList<>(memberClasses, p -> true);
        
        String memberFullName = currentMember != null ? currentMember.getFullName() : "";
        
        String title = currentMember != null ? 
            "Group Class Subscriptions - " + memberFullName : 
            "Group Class Subscriptions";
        primaryStage.setTitle("GYM POWER PRO - " + title);

        BorderPane root = new BorderPane();
        
        Stop[] stops = new Stop[] {
            new Stop(0, Color.rgb(248, 249, 250)),
            new Stop(1, Color.rgb(255, 255, 255))
        };
        root.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops), 
            CornerRadii.EMPTY, Insets.EMPTY)));

        Pane backgroundPane = new Pane();
        backgroundPane.getChildren().addAll(
            createCircle(100, 100, 150, Color.rgb(255, 107, 53, 0.03)),
            createCircle(400, 200, 200, Color.rgb(54, 162, 235, 0.03))
        );
        root.getChildren().add(backgroundPane);

        VBox mainContainer = new VBox(15);
        mainContainer.setAlignment(Pos.TOP_CENTER);
        mainContainer.setPadding(new Insets(20));
        
        HBox headerBox = createHeader();
        VBox memberClassesCard = createMemberClassesCard();

        mainContainer.getChildren().addAll(headerBox, memberClassesCard);
        VBox.setVgrow(memberClassesCard, Priority.ALWAYS);
        
        root.setCenter(mainContainer);

        // جعل النافذة الرئيسية قابلة للتصغير والتكبير بالكامل
        Scene scene = new Scene(root, 1100, 700);
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(500);
        primaryStage.setMaxWidth(Double.MAX_VALUE);
        primaryStage.setMaxHeight(Double.MAX_VALUE);
        
        // ==================== دعم Keyboard للنافذة الرئيسية ====================
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.F5) {
                refreshData();
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                if (ConfirmationDialog.show(primaryStage, "Confirm Exit", "Are you sure you want to exit?")) {
                    primaryStage.close();
                }
                event.consume();
            }
        });
        
        primaryStage.setScene(scene);
        primaryStage.show();

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), root);
        fadeIn.setFromValue(0); fadeIn.setToValue(1); fadeIn.play();
    }

    @Override
    public void stop() throws Exception {
        super.stop();
        // تنظيف الموارد عند الإغلاق
        if (cardReaderExecutor != null && !cardReaderExecutor.isShutdown()) {
            cardReaderExecutor.shutdownNow();
        }
    }

    private void refreshData() {
        loadAvailableGroupClasses();
        loadMemberGroupClasses();
        InfoDialog.show(primaryStage, "Refresh", "Data refreshed successfully!");
    }

    private HBox createHeader() {
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setPadding(new Insets(0, 0, 10, 0));

        HBox logoContainer = new HBox(5);
        logoContainer.setAlignment(Pos.CENTER_LEFT);

        Text gymText = createGradientText("GYM", 20, 
            new Stop[] { new Stop(0, Color.rgb(40,40,40)), new Stop(1, Color.rgb(80,80,80)) });
        Text powerText = createGradientText("POWER", 20,
            new Stop[] { new Stop(0, Color.rgb(255,100,0)), new Stop(0.5, Color.rgb(255,150,0)), new Stop(1, Color.rgb(255,200,0)) });
        
        Text classIcon = new Text("👥");
        classIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 26));
        classIcon.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
            new Stop[] { new Stop(0, Color.rgb(255,100,0)), new Stop(1, Color.rgb(255,200,0)) }));

        logoContainer.getChildren().addAll(gymText, powerText, classIcon);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Text pageTitle = new Text("Group Class Subscriptions");
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        pageTitle.setFill(ORANGE_PRIMARY);
        
        headerBox.getChildren().addAll(logoContainer, spacer, pageTitle);
        return headerBox;
    }

    private VBox createMemberClassesCard() {
        VBox card = new VBox(15);
        card.setPadding(new Insets(25, 30, 30, 30));
        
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

        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPadding(new Insets(0, 0, 10, 0));
        
        Label searchLabel = new Label("🔍");
        searchLabel.setFont(Font.font("Segoe UI Emoji", 16));
        searchLabel.setTextFill(GRAY_DARK);
        
        TextField searchField = new TextField();
        searchField.setPromptText("Search by class name, trainer, status...");
        searchField.setPrefHeight(35);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 15;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 15;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-size: 13px;"
        );
        
        searchBox.getChildren().addAll(searchLabel, searchField);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredMemberClasses.setPredicate(mgc -> {
                if (newVal == null || newVal.isEmpty()) {
                    return true;
                }
                String lowerFilter = newVal.toLowerCase();
                return mgc.getClassName().toLowerCase().contains(lowerFilter) ||
                       mgc.getTrainerName().toLowerCase().contains(lowerFilter) ||
                       mgc.getStatus().toLowerCase().contains(lowerFilter);
            });
        });

        memberClassesTable = new TableView<>();
        memberClassesTable.setItems(filteredMemberClasses);
        memberClassesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(memberClassesTable, Priority.ALWAYS);

        // ==================== دعم Keyboard للجدول ====================
        memberClassesTable.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                MemberGroupClass selected = memberClassesTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    showClassDetails(selected);
                }
                event.consume();
            } else if (event.getCode() == KeyCode.DELETE) {
                MemberGroupClass selected = memberClassesTable.getSelectionModel().getSelectedItem();
                if (selected != null && selected.getStatus().equals("Completed")) {
                    deleteMemberClass(selected);
                }
                event.consume();
            } else if (event.getCode() == KeyCode.SPACE) {
                MemberGroupClass selected = memberClassesTable.getSelectionModel().getSelectedItem();
                if (selected != null && selected.getStatus().equals("Active")) {
                    attendClass(selected);
                }
                event.consume();
            }
        });

        TableColumn<MemberGroupClass, Integer> serialCol = createSerialColumn();
        TableColumn<MemberGroupClass, String> classCol = createStringColumnWithTooltip("Class Name", "className", 200);
        TableColumn<MemberGroupClass, String> registrationCol = createStringColumn("Registration Date", "registrationDate", 120);
        TableColumn<MemberGroupClass, String> sessionsCol = createSessionsColumn("Sessions", "sessions", 100);
        TableColumn<MemberGroupClass, String> statusCol = createStatusColumn("Status", "status", 100);

        memberClassesTable.getColumns().addAll(serialCol, classCol, registrationCol, sessionsCol, statusCol);
        
        setupMemberClassesContextMenu(memberClassesTable);

        HBox bottomButtonsBox = new HBox(20);
        bottomButtonsBox.setAlignment(Pos.CENTER);
        bottomButtonsBox.setPadding(new Insets(20, 0, 0, 0));

        Button backButton = new Button("← Back");
        backButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        backButton.setPrefWidth(120);
        backButton.setPrefHeight(40);
        backButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #FF8C00;" +
            "-fx-border-color: #FF8C00;" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-border-width: 2;"
        );
        
        backButton.setOnMouseEntered(e -> 
            backButton.setStyle("-fx-background-color: #FFF4E6; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 2;"));
        backButton.setOnMouseExited(e -> 
            backButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF8C00; -fx-border-color: #FF8C00; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-width: 2;"));
        
        backButton.setOnAction(e -> {
            if (ConfirmationDialog.show(primaryStage, "Confirm Exit", "Are you sure you want to go back?")) {
                primaryStage.close();
            }
        });

        // ==================== دعم Keyboard لزر Back ====================
        backButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                backButton.fire();
                event.consume();
            }
        });

        Button addButton = new Button("➕ Add Subscription");
        addButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        addButton.setPrefWidth(150);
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
            addButton.setStyle("-fx-background-color: #FFA500; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(Color.rgb(255, 140, 0, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            addButton.setEffect(hoverShadow);
        });

        addButton.setOnMouseExited(e -> {
            addButton.setStyle("-fx-background-color: #FF8C00; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
            addButton.setEffect(addButtonShadow);
        });

        addButton.setOnAction(e -> openSubscribeDialog());

        // ==================== دعم Keyboard لزر Add ====================
        addButton.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                addButton.fire();
                event.consume();
            }
        });

        Region leftSpacer = new Region();
        HBox.setHgrow(leftSpacer, Priority.ALWAYS);
        
        HBox leftBox = new HBox(backButton);
        leftBox.setAlignment(Pos.CENTER_LEFT);
        
        HBox rightBox = new HBox(addButton);
        rightBox.setAlignment(Pos.CENTER_RIGHT);
        
        bottomButtonsBox.getChildren().addAll(leftBox, leftSpacer, rightBox);

        card.getChildren().addAll(searchBox, memberClassesTable, bottomButtonsBox);
        return card;
    }

    private TableColumn<MemberGroupClass, String> createSessionsColumn(String title, String property, double width) {
        TableColumn<MemberGroupClass, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        
        col.setCellFactory(column -> new TableCell<MemberGroupClass, String>() {
            private final HBox container = new HBox(5);
            private final ProgressBar progressBar = new ProgressBar();
            private final Label sessionsLabel = new Label();
            
            {
                container.setAlignment(Pos.CENTER_LEFT);
                progressBar.setPrefWidth(60);
                progressBar.setPrefHeight(8);
                progressBar.setStyle("-fx-accent: " + toRgbString(ORANGE_PRIMARY) + ";");
                container.getChildren().addAll(progressBar, sessionsLabel);
            }
            
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    MemberGroupClass mgc = (MemberGroupClass) getTableRow().getItem();
                    if (mgc != null) {
                        int purchased = mgc.getPurchased();
                        int used = mgc.getUsed();
                        double progress = purchased > 0 ? (double) used / purchased : 0;
                        progressBar.setProgress(progress);
                        sessionsLabel.setText(used + "/" + purchased);
                        
                        if (progress >= 1.0) {
                            progressBar.setStyle("-fx-accent: " + toRgbString(GREEN_SUCCESS) + ";");
                        } else if (progress >= 0.7) {
                            progressBar.setStyle("-fx-accent: " + toRgbString(ORANGE_PRIMARY) + ";");
                        } else {
                            progressBar.setStyle("-fx-accent: " + toRgbString(BLUE_INFO) + ";");
                        }
                        
                        setGraphic(container);
                    }
                }
            }
        });
        
        return col;
    }

    // ==================== دوال RPC (لجلب البيانات والعمليات الرئيسية) ====================
    
    private JSONObject callRPC(String functionName, JSONObject params) throws Exception {
        String url = SUPABASE_URL + "/rest/v1/rpc/" + functionName;
        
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
        
        if (responseCode == 200 || responseCode == 201) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
                return new JSONObject(response.toString());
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
    
    private void loadAvailableGroupClasses() {
        try {
            JSONObject params = new JSONObject();
            params.put("p_gym_id", currentGymId);
            
            JSONArray results = callRPCArray("get_available_group_classes", params);
            
            availableGroupClasses.clear();
            for (int i = 0; i < results.length(); i++) {
                JSONObject row = results.getJSONObject(i);
                availableGroupClasses.add(new GroupClass(row));
            }
            
            System.out.println("Loaded " + availableGroupClasses.size() + " available group classes using RPC");
        } catch (Exception e) {
            System.err.println("Error loading available group classes via RPC: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void loadMemberGroupClasses() {
        if (currentMember == null) return;
        
        try {
            JSONObject params = new JSONObject();
            params.put("p_subscriber_id", currentMember.getId());
            
            JSONArray results = callRPCArray("get_member_group_classes", params);
            
            memberClasses.clear();
            for (int i = 0; i < results.length(); i++) {
                JSONObject row = results.getJSONObject(i);
                memberClasses.add(new MemberGroupClass(row));
            }
            
            System.out.println("Loaded " + memberClasses.size() + " member group classes using RPC");
        } catch (Exception e) {
            System.err.println("Error loading member group classes via RPC: " + e.getMessage());
            e.printStackTrace();
            if (primaryStage != null) {
                ErrorDialog.show(primaryStage, "Database Error", "Could not load member group classes: " + e.getMessage());
            }
        }
    }

    /**
     * دالة قراءة البطاقة من القارئ الفعلي - تنتظر إلى أجل غير مسمى
     */
    private String readCardFromReader() throws Exception {
        TerminalFactory factory = TerminalFactory.getDefault();
        List<CardTerminal> terminals = factory.terminals().list();
        
        if (terminals.isEmpty()) {
            throw new Exception("No card reader found");
        }
        
        CardTerminal terminal = terminals.get(0);
        System.out.println("Using card reader: " + terminal.getName());
        
        // انتظار وجود بطاقة إلى أجل غير مسمى (بدون timeout)
        terminal.waitForCardPresent(0); // 0 يعني انتظار غير محدود
        
        // إذا وصلنا إلى هنا، هذا يعني أنه تم تقريب بطاقة
        Card card = terminal.connect("*");
        CardChannel channel = card.getBasicChannel();
        
        // قراءة UID (معرف البطاقة)
        byte[] uid = card.getATR().getBytes();
        
        // تحويل UID إلى نص
        StringBuilder uidHex = new StringBuilder();
        for (byte b : uid) {
            uidHex.append(String.format("%02X", b));
        }
        
        card.disconnect(false);
        
        System.out.println("Card UID: " + uidHex.toString());
        return uidHex.toString();
    }

    /**
     * نافذة مسح البطاقة - تبقى في حالة انتظار دائمة حتى المسح
     */
    private void showScannerDialog(TextField targetField) {
        // إنشاء نافذة المسح
        Stage scannerStage = new Stage();
        scannerStage.initModality(Modality.APPLICATION_MODAL);
        scannerStage.initStyle(StageStyle.TRANSPARENT);
        scannerStage.setAlwaysOnTop(true);
        
        // الحاوية الرئيسية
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
        
        // تأثير الظل
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(0, 0, 0, 0.2));
        shadow.setRadius(20);
        container.setEffect(shadow);
        
        // عنوان النافذة
        Label titleLabel = new Label("📷 RFID Scanner");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(ORANGE_PRIMARY);
        
        // أيقونة الماسح الضوئي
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
        
        // حركة دوران لا نهائية
        RotateTransition rotateTransition = new RotateTransition(Duration.seconds(2), outerCircle);
        rotateTransition.setByAngle(360);
        rotateTransition.setCycleCount(RotateTransition.INDEFINITE);
        rotateTransition.play();
        
        // حركة نبض لا نهائية
        FadeTransition fadeTransition = new FadeTransition(Duration.seconds(1), innerCircle);
        fadeTransition.setFromValue(0.5);
        fadeTransition.setToValue(1.0);
        fadeTransition.setCycleCount(FadeTransition.INDEFINITE);
        fadeTransition.setAutoReverse(true);
        fadeTransition.play();
        
        // نص التعليمات
        Label instructionLabel = new Label("Waiting for card...");
        instructionLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 16));
        instructionLabel.setTextFill(GRAY_DARK);
        
        // نص فرعي
        Label subLabel = new Label("Please tap your card on the reader");
        subLabel.setFont(Font.font("Segoe UI", 14));
        subLabel.setTextFill(GRAY_DARK.deriveColor(0, 1, 1, 0.7));
        
        // مؤشر حالة القارئ (يظهر فقط في حالة وجود مشكلة)
        Label readerStatusLabel = new Label();
        readerStatusLabel.setFont(Font.font("Segoe UI", 12));
        readerStatusLabel.setVisible(false);
        
        // التحقق من وجود قارئ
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
        
        // حقل إدخال يدوي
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
        
        // دعم الإدخال اليدوي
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
        
        // زر الإلغاء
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
        
        // دعم مفتاح ESC للإلغاء
        scannerStage.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                isScanning = false;
                scannerStage.close();
            }
        });
        
        // تجميع العناصر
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
        
        // تمركز النافذة
        scannerStage.setOnShown(e -> {
            scannerStage.setX(primaryStage.getX() + (primaryStage.getWidth() - container.getWidth()) / 2);
            scannerStage.setY(primaryStage.getY() + (primaryStage.getHeight() - container.getHeight()) / 2);
            
            // بدء قراءة البطاقة في خيط منفصل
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

    /**
     * نافذة اختيار الحصة - قابلة للتصغير والتكبير بالكامل
     */
    private void openSubscribeDialog() {
        if (currentMember == null) {
            ErrorDialog.show(primaryStage, "Error", "No member selected");
            return;
        }
        
        // تحميل الحصص المتاحة
        loadAvailableGroupClasses();

        String memberFullName = currentMember.getFullName();

        // ✅ إنشاء نافذة حوار مخصصة (بدون Dialog الجاهز)
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initOwner(primaryStage);
        dialogStage.setTitle("Subscribe to Group Class - " + memberFullName);
        
        // ✅ جعل النافذة قابلة للتصغير والتكبير بالكامل
        dialogStage.setMinWidth(800);
        dialogStage.setMinHeight(550);
        dialogStage.setWidth(1000);
        dialogStage.setHeight(750);
        dialogStage.setMaxWidth(Double.MAX_VALUE);
        dialogStage.setMaxHeight(Double.MAX_VALUE);
        
        // الحاوية الرئيسية
        BorderPane mainContent = new BorderPane();
        mainContent.setPadding(new Insets(20));
        mainContent.setStyle("-fx-background-color: white; -fx-background-radius: 20;");
        
        // تأثير الظل
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(0, 0, 0, 0.1));
        shadow.setRadius(20);
        shadow.setOffsetY(5);
        mainContent.setEffect(shadow);

        // الهيدر
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.setPadding(new Insets(0, 0, 15, 0));
        headerBox.setStyle("-fx-border-color: transparent transparent #f0f0f0 transparent; -fx-border-width: 0 0 2 0;");

        Text titleText = new Text("Select a Class");
        titleText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleText.setFill(ORANGE_PRIMARY);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        Label memberLabel = new Label("Member: " + memberFullName);
        memberLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        memberLabel.setTextFill(GRAY_DARK);
        memberLabel.setStyle("-fx-background-color: #f8f9fa; -fx-padding: 5 15; -fx-background-radius: 15;");
        
        headerBox.getChildren().addAll(titleText, spacer, memberLabel);

        // المحتوى الرئيسي
        VBox contentBox = new VBox(20);
        contentBox.setPadding(new Insets(20, 0, 0, 0));
        VBox.setVgrow(contentBox, Priority.ALWAYS);

        // قسم البحث والجدول
        VBox tableSection = new VBox(10);
        VBox.setVgrow(tableSection, Priority.ALWAYS);

        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        
        Label searchIcon = new Label("🔍");
        searchIcon.setFont(Font.font("Segoe UI Emoji", 16));
        
        TextField searchField = new TextField();
        searchField.setPromptText("Search by class name, trainer, days...");
        searchField.setPrefHeight(40);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setStyle(
            "-fx-background-color: #f8f9fa;" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: #e9ecef;" +
            "-fx-border-radius: 12;" +
            "-fx-padding: 10 15 10 15;" +
            "-fx-font-size: 14px;"
        );
        
        searchBox.getChildren().addAll(searchIcon, searchField);

        TableView<GroupClass> classesTable = new TableView<>();
        classesTable.setItems(availableGroupClasses);
        classesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(classesTable, Priority.ALWAYS);
        classesTable.setPlaceholder(new Label("No group classes available"));
        classesTable.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border-color: #f0f0f0;" +
            "-fx-border-radius: 12;" +
            "-fx-background-radius: 12;"
        );
        
        // أعمدة الجدول
        TableColumn<GroupClass, Integer> serialCol = new TableColumn<>("#");
        serialCol.setCellFactory(new Callback<TableColumn<GroupClass, Integer>, TableCell<GroupClass, Integer>>() {
            @Override
            public TableCell<GroupClass, Integer> call(TableColumn<GroupClass, Integer> param) {
                return new TableCell<GroupClass, Integer>() {
                    @Override
                    protected void updateItem(Integer item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setText(null);
                        } else {
                            setText(String.valueOf(getIndex() + 1));
                        }
                    }
                };
            }
        });
        serialCol.setPrefWidth(60);
        serialCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
        
        TableColumn<GroupClass, String> nameCol = new TableColumn<>("Class Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(200);
        nameCol.setStyle("-fx-font-weight: bold;");
        
        TableColumn<GroupClass, String> trainerCol = new TableColumn<>("Trainer");
        trainerCol.setCellValueFactory(new PropertyValueFactory<>("trainerName"));
        trainerCol.setPrefWidth(180);
        
        TableColumn<GroupClass, String> daysCol = new TableColumn<>("Days");
        daysCol.setCellValueFactory(new PropertyValueFactory<>("days"));
        daysCol.setPrefWidth(150);
        daysCol.setCellFactory(column -> new TableCell<GroupClass, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                } else {
                    setText(item);
                    Tooltip tooltip = new Tooltip(item);
                    tooltip.setWrapText(true);
                    tooltip.setMaxWidth(300);
                    tooltip.setStyle("-fx-font-size: 12px;");
                    setTooltip(tooltip);
                }
            }
        });
        
        TableColumn<GroupClass, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(new PropertyValueFactory<>("timeRange"));
        timeCol.setPrefWidth(120);
        
        TableColumn<GroupClass, String> priceCol = new TableColumn<>("Price/Session");
        priceCol.setCellValueFactory(new PropertyValueFactory<>("price"));
        priceCol.setPrefWidth(130);
        priceCol.setStyle("-fx-alignment: CENTER-RIGHT; -fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + "; -fx-font-weight: bold;");
        
        classesTable.getColumns().addAll(serialCol, nameCol, trainerCol, daysCol, timeCol, priceCol);
        
        classesTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        FilteredList<GroupClass> filteredClasses = new FilteredList<>(availableGroupClasses, p -> true);
        classesTable.setItems(filteredClasses);
        
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredClasses.setPredicate(gc -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String lowerFilter = newVal.toLowerCase();
                return gc.getName().toLowerCase().contains(lowerFilter) ||
                       gc.getTrainerName().toLowerCase().contains(lowerFilter) ||
                       gc.getDays().toLowerCase().contains(lowerFilter) ||
                       gc.getSpecialty().toLowerCase().contains(lowerFilter);
            });
        });

        tableSection.getChildren().addAll(searchBox, classesTable);

        // قسم إدخال كود البطاقة
        VBox cardSection = new VBox(15);
        cardSection.setPadding(new Insets(15, 0, 0, 0));
        cardSection.setStyle("-fx-border-color: #f0f0f0 transparent transparent transparent; -fx-border-width: 2;");
        
        Label cardLabel = new Label("Card Information");
        cardLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        cardLabel.setTextFill(ORANGE_PRIMARY);
        
        HBox cardInputBox = new HBox(20);
        cardInputBox.setAlignment(Pos.CENTER_LEFT);
        
        TextField cardCodeField = new TextField();
        cardCodeField.setPromptText("Enter card code manually");
        cardCodeField.setPrefWidth(300);
        cardCodeField.setPrefHeight(40);
        HBox.setHgrow(cardCodeField, Priority.NEVER);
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

        // قسم عدد الحصص
        HBox sessionsSection = new HBox(20);
        sessionsSection.setAlignment(Pos.CENTER_LEFT);
        sessionsSection.setPadding(new Insets(15, 0, 0, 0));
        sessionsSection.setStyle("-fx-border-color: #f0f0f0 transparent transparent transparent; -fx-border-width: 2;");

        Label sessionsLabel = new Label("Number of Sessions:");
        sessionsLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 14));
        
        HBox spinnerBox = new HBox(10);
        spinnerBox.setAlignment(Pos.CENTER_LEFT);
        
        Spinner<Integer> sessionsSpinner = new Spinner<>(1, 100, 1);
        sessionsSpinner.setEditable(true);
        sessionsSpinner.setPrefWidth(120);
        sessionsSpinner.setPrefHeight(40);
        sessionsSpinner.getStyleClass().add(Spinner.STYLE_CLASS_SPLIT_ARROWS_HORIZONTAL);
        
        Label sessionsHint = new Label("sessions");
        sessionsHint.setFont(Font.font("Segoe UI", 14));
        sessionsHint.setTextFill(GRAY_DARK);
        
        spinnerBox.getChildren().addAll(sessionsSpinner, sessionsHint);
        
        Region sessionsSpacer = new Region();
        HBox.setHgrow(sessionsSpacer, Priority.ALWAYS);
        
        Label totalPriceLabel = new Label("Total: 0.00 DZD");
        totalPriceLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        totalPriceLabel.setTextFill(ORANGE_PRIMARY);
        
        sessionsSection.getChildren().addAll(sessionsLabel, spinnerBox, sessionsSpacer, totalPriceLabel);

        // تحديث السعر
        Runnable updateTotalPrice = () -> {
            GroupClass selected = classesTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                int sessions = sessionsSpinner.getValue();
                double total = selected.getPriceValue() * sessions;
                totalPriceLabel.setText("Total: " + String.format("%.2f %s", total, selected.getCurrency()));
            } else {
                totalPriceLabel.setText("Total: 0.00 DZD");
            }
        };

        classesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> updateTotalPrice.run());
        sessionsSpinner.valueProperty().addListener((obs, oldVal, newVal) -> updateTotalPrice.run());

        contentBox.getChildren().addAll(tableSection, cardSection, sessionsSection);
        mainContent.setTop(headerBox);
        mainContent.setCenter(contentBox);

        // الأزرار السفلية
        HBox bottomButtons = new HBox(20);
        bottomButtons.setAlignment(Pos.CENTER_RIGHT);
        bottomButtons.setPadding(new Insets(20, 0, 0, 0));

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        cancelBtn.setPrefWidth(120);
        cancelBtn.setPrefHeight(40);
        cancelBtn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + toRgbString(GRAY_DARK) + ";" +
            "-fx-border-color: " + toRgbString(GRAY_DARK) + ";" +
            "-fx-border-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 10 20 10 20;" +
            "-fx-border-width: 2;"
        );
        
        cancelBtn.setOnMouseEntered(e -> {
            cancelBtn.setStyle("-fx-background-color: #f8f9fa; -fx-text-fill: " + toRgbString(GRAY_DARK) + "; -fx-border-color: " + toRgbString(GRAY_DARK) + "; -fx-border-radius: 8; -fx-cursor: hand; -fx-padding: 10 20 10 20; -fx-border-width: 2;");
        });
        
        cancelBtn.setOnMouseExited(e -> {
            cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + toRgbString(GRAY_DARK) + "; -fx-border-color: " + toRgbString(GRAY_DARK) + "; -fx-border-radius: 8; -fx-cursor: hand; -fx-padding: 10 20 10 20; -fx-border-width: 2;");
        });
        
        cancelBtn.setOnAction(e -> dialogStage.close());
        
        cancelBtn.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                cancelBtn.fire();
                event.consume();
            }
        });

        Button nextBtn = new Button("Next →");
        nextBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        nextBtn.setPrefWidth(120);
        nextBtn.setPrefHeight(40);
        nextBtn.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-border: none;"
        );
        nextBtn.setDisable(true);
        
        DropShadow nextButtonShadow = new DropShadow();
        nextButtonShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.5));
        nextButtonShadow.setRadius(6);
        nextButtonShadow.setOffsetY(3);
        nextBtn.setEffect(nextButtonShadow);
        
        nextBtn.setOnMouseEntered(e -> {
            if (!nextBtn.isDisable()) {
                nextBtn.setStyle("-fx-background-color: " + toRgbString(ORANGE_DARK) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
                DropShadow hoverShadow = new DropShadow();
                hoverShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.6));
                hoverShadow.setRadius(8);
                hoverShadow.setOffsetY(4);
                nextBtn.setEffect(hoverShadow);
            }
        });
        
        nextBtn.setOnMouseExited(e -> {
            if (!nextBtn.isDisable()) {
                nextBtn.setStyle("-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-border: none;");
                nextBtn.setEffect(nextButtonShadow);
            }
        });
        
        nextBtn.setOnAction(e -> {
            GroupClass selected = classesTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                int sessions = sessionsSpinner.getValue();
                String cardCode = cardCodeField.getText().trim();
                dialogStage.close();
                showConfirmationDialog(selected, sessions, cardCode);
            }
        });
        
        nextBtn.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && !nextBtn.isDisable()) {
                nextBtn.fire();
                event.consume();
            }
        });

        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
        
        bottomButtons.getChildren().addAll(bottomSpacer, cancelBtn, nextBtn);
        mainContent.setBottom(bottomButtons);

        // دعم Keyboard
        mainContent.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                if (nextBtn.isFocused() || event.isControlDown()) {
                    GroupClass selected = classesTable.getSelectionModel().getSelectedItem();
                    if (selected != null) {
                        nextBtn.fire();
                    }
                    event.consume();
                }
            } else if (event.getCode() == KeyCode.ESCAPE) {
                dialogStage.close();
                event.consume();
            }
        });

        classesTable.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                GroupClass selected = classesTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    nextBtn.fire();
                }
                event.consume();
            }
        });

        searchField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DOWN) {
                classesTable.requestFocus();
                event.consume();
            }
        });

        cardCodeField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                sessionsSpinner.requestFocus();
                event.consume();
            }
        });

        classesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            nextBtn.setDisable(newVal == null);
        });

        Scene dialogScene = new Scene(mainContent);
        dialogStage.setScene(dialogScene);
        dialogStage.showAndWait();
    }

    /**
     * نافذة التأكيد
     */
    private void showConfirmationDialog(GroupClass groupClass, int sessions, String cardCode) {
        String memberFullName = currentMember.getFullName();
        double totalPrice = groupClass.getPriceValue() * sessions;
        LocalDate startDate = LocalDate.now();
        
        StringBuilder message = new StringBuilder();
        message.append("Please confirm the following subscription details:\n\n");
        message.append("👤 Member: ").append(memberFullName).append("\n");
        message.append("🏋️ Class: ").append(groupClass.getName()).append("\n");
        message.append("👨‍🏫 Trainer: ").append(groupClass.getTrainerName()).append("\n");
        message.append("📅 Schedule: ").append(groupClass.getDays()).append(" ").append(groupClass.getTimeRange()).append("\n");
        message.append("💰 Price/Session: ").append(groupClass.getPrice()).append("\n");
        message.append("📊 Sessions: ").append(sessions).append("\n");
        if (cardCode != null && !cardCode.isEmpty()) {
            message.append("💳 Card Code: ").append(cardCode).append("\n");
        }
        message.append("📆 Start Date: ").append(startDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append("\n");
        message.append("───────────────────\n");
        message.append("💵 TOTAL: ").append(String.format("%.2f %s", totalPrice, groupClass.getCurrency()));
        
        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Subscription",
            message.toString()
        );
        
        if (confirmed) {
            subscribeToGroupClass(groupClass, sessions, startDate, cardCode);
        }
    }

    // ==================== دوال تسجيل العمليات (تستخدم استعلام INSERT مباشر للإضافة والحذف فقط) ====================
    
    /**
     * تسجيل عملية في سجل العمليات - تستخدم استعلام INSERT مباشر
     * تستخدم فقط لعمليات الإضافة والحذف
     */
    private void logActivity(String actionType, String targetTable, int targetId, String targetName) {
        try {
            JSONObject logData = new JSONObject();
            logData.put("user_id", currentUserId);
            logData.put("action_type", actionType);
            logData.put("target_table", targetTable);
            logData.put("target_id", targetId);
            logData.put("target_name", targetName);
            logData.put("action_time", LocalDateTime.now().toString());
            
            // استعلام INSERT مباشر إلى جدول activity_logs
            String url = SUPABASE_URL + "/rest/v1/activity_logs";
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
            if (responseCode == 201) {
                System.out.println("Activity logged successfully: " + actionType + " - " + targetName);
            } else {
                System.err.println("Failed to log activity. Response code: " + responseCode);
            }
        } catch (Exception e) {
            System.err.println("Error logging activity: " + e.getMessage());
        }
    }

    // ==================== دالة الإضافة (مع تسجيل في السجل) ====================
    
    private void subscribeToGroupClass(GroupClass groupClass, int sessions, LocalDate startDate, String cardCode) {
        try {
            double totalPrice = groupClass.getPriceValue() * sessions;

            JSONObject rpcParams = new JSONObject();
            rpcParams.put("p_subscriber_id", currentMember.getId());
            rpcParams.put("p_group_session_id", groupClass.getId());
            rpcParams.put("p_start_date", startDate.format(dbDateFormatter));
            rpcParams.put("p_sessions_purchased", sessions);
            rpcParams.put("p_price_paid", totalPrice);
            rpcParams.put("p_currency", groupClass.getCurrency());
            rpcParams.put("p_created_by", currentUserId);
            rpcParams.put("p_gym_id", currentGymId);
            
            if (cardCode != null && !cardCode.isEmpty()) {
                rpcParams.put("p_card_code", cardCode);
            }

            System.out.println("Calling RPC add_member_group_class with params: " + rpcParams.toString());
            
            JSONObject result = callRPC("add_member_group_class", rpcParams);

            if (result != null) {
                boolean success = result.optBoolean("success", false);
                if (success) {
                    int newId = result.optInt("id", -1);
                    String memberFullName = currentMember.getFullName();
                    String targetName = memberFullName + " - " + groupClass.getName() + " (" + sessions + " sessions)";
                    
                    // ✅ تسجيل عملية الإضافة في السجل فقط
                    logActivity("ADD_GROUP_CLASS_SUBSCRIPTION", "member_group_sessions", newId, targetName);
                    
                    loadMemberGroupClasses();
                    
                    String successMessage = String.format(
                        "Class: %s\nSessions: %d\nTotal: %.2f %s",
                        groupClass.getName(),
                        sessions,
                        totalPrice,
                        groupClass.getCurrency()
                    );
                    
                    if (cardCode != null && !cardCode.isEmpty()) {
                        successMessage += "\nCard Code: " + cardCode;
                    }
                    
                    InfoDialog.show(primaryStage, "Subscription Successful!", successMessage);
                } else {
                    String errorMsg = result.optString("message", "Unknown error");
                    ErrorDialog.show(primaryStage, "Subscription Failed", errorMsg);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            ErrorDialog.show(primaryStage, "Error", "Could not subscribe: " + e.getMessage());
        }
    }

    // ==================== دالة الحضور (بدون تسجيل في السجل - تبقى RPC فقط) ====================
    
    private void attendClass(MemberGroupClass mgc) {
        if (!mgc.getStatus().equals("Active")) {
            ErrorDialog.show(primaryStage, "Error", "Cannot attend: Subscription is " + mgc.getStatus());
            return;
        }

        int remaining = mgc.getRemaining();
        if (remaining <= 0) {
            ErrorDialog.show(primaryStage, "Error", "No sessions remaining");
            return;
        }

        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Attendance",
            "Are you sure you want to mark attendance for this class?\n\n" +
            "Class: " + mgc.getClassName() + "\n" +
            "Sessions remaining: " + remaining
        );

        if (confirmed) {
            try {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_member_class_id", mgc.getId());

                JSONObject result = callRPC("attend_group_class", rpcParams);

                if (result != null && result.optBoolean("success", false)) {
                    int used = result.optInt("sessions_used", 0);
                    
                    // ❌ لا يوجد تسجيل في السجل هنا - تبقى RPC فقط
                    
                    mgc.updateSessions(used);
                    memberClassesTable.refresh();
                    
                    InfoDialog.show(primaryStage, "Success", 
                        "Attendance recorded!\n" +
                        "Sessions used: " + used + "/" + mgc.getPurchased());
                } else {
                    String errorMsg = result != null ? 
                        result.optString("message", "Unknown error") : "Failed to record attendance";
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            } catch (Exception e) {
                e.printStackTrace();
                ErrorDialog.show(primaryStage, "Error", "Could not record attendance: " + e.getMessage());
            }
        }
    }

    // ==================== دالة الحذف (مع تسجيل في السجل) ====================
    
    private void deleteMemberClass(MemberGroupClass mgc) {
        if (!mgc.getStatus().equals("Completed")) {
            ErrorDialog.show(primaryStage, "Error", "Only completed subscriptions can be deleted");
            return;
        }

        boolean confirmed = ConfirmationDialog.show(
            primaryStage,
            "Confirm Delete",
            "Are you sure you want to delete this completed subscription?\n\n" +
            "Class: " + mgc.getClassName() + "\n" +
            "Sessions: " + mgc.getSessions() + "\n\n" +
            "This action cannot be undone."
        );

        if (confirmed) {
            try {
                JSONObject rpcParams = new JSONObject();
                rpcParams.put("p_member_class_id", mgc.getId());
                rpcParams.put("p_hard_delete", true);

                JSONObject result = callRPC("delete_member_group_class", rpcParams);

                if (result != null && result.optBoolean("success", false)) {
                    String memberFullName = currentMember.getFullName();
                    
                    // ✅ تسجيل عملية الحذف في السجل فقط
                    logActivity("DELETE_GROUP_CLASS_SUBSCRIPTION", "member_group_sessions", mgc.getId(),
                               memberFullName + " - " + mgc.getClassName());
                    
                    memberClasses.remove(mgc);
                    
                    InfoDialog.show(primaryStage, "Success", "Subscription deleted successfully!");
                } else {
                    String errorMsg = result != null ? 
                        result.optString("message", "Unknown error") : "Failed to delete";
                    ErrorDialog.show(primaryStage, "Error", errorMsg);
                }
            } catch (Exception e) {
                e.printStackTrace();
                ErrorDialog.show(primaryStage, "Error", "Could not delete: " + e.getMessage());
            }
        }
    }

    private void showClassDetails(MemberGroupClass mgc) {
        String details = "Member: " + mgc.getMemberName() + 
                        "\nClass: " + mgc.getClassName() +
                        "\nTrainer: " + mgc.getTrainerName() +
                        "\nRegistration Date: " + mgc.getRegistrationDate() +
                        "\nSessions: " + mgc.getSessions() +
                        "\nPrice: " + mgc.getPrice() +
                        "\nStatus: " + mgc.getStatus();

        DetailsDialog.show(primaryStage, "Subscription Details", details);
    }

    private void setupMemberClassesContextMenu(TableView<MemberGroupClass> table) {
        ContextMenu contextMenu = new ContextMenu();
        
        MenuItem viewItem = new MenuItem("👁️ View Details");
        viewItem.setOnAction(e -> {
            MemberGroupClass selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) showClassDetails(selected);
        });
        
        MenuItem attendItem = new MenuItem("✅ Mark Attendance");
        attendItem.setOnAction(e -> {
            MemberGroupClass selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) attendClass(selected);
        });
        
        MenuItem deleteItem = new MenuItem("🗑️ Delete");
        deleteItem.setOnAction(e -> {
            MemberGroupClass selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) deleteMemberClass(selected);
        });
        
        table.setOnContextMenuRequested(event -> {
            MemberGroupClass selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                contextMenu.getItems().clear();
                
                String status = selected.getStatus();
                
                if (status.equals("Active")) {
                    contextMenu.getItems().addAll(viewItem, attendItem);
                } else if (status.equals("Completed")) {
                    contextMenu.getItems().addAll(viewItem, deleteItem);
                }
                
                if (!contextMenu.getItems().isEmpty()) {
                    contextMenu.show(table, event.getScreenX(), event.getScreenY());
                }
            }
        });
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

    private <T> TableColumn<T, Integer> createSerialColumn() {
        TableColumn<T, Integer> col = new TableColumn<>("#");
        col.setCellFactory(new Callback<TableColumn<T, Integer>, TableCell<T, Integer>>() {
            @Override
            public TableCell<T, Integer> call(TableColumn<T, Integer> param) {
                return new TableCell<T, Integer>() {
                    @Override
                    protected void updateItem(Integer item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) setText(null);
                        else setText(String.valueOf(getIndex() + 1));
                    }
                };
            }
        });
        col.setPrefWidth(50);
        col.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
        return col;
    }

    private <T> TableColumn<T, String> createStringColumn(String title, String property, double width) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        return col;
    }

    private <T> TableColumn<T, String> createStringColumnWithTooltip(String title, String property, double width) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        
        col.setCellFactory(new Callback<TableColumn<T, String>, TableCell<T, String>>() {
            @Override
            public TableCell<T, String> call(TableColumn<T, String> param) {
                return new TableCell<T, String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                            setTooltip(null);
                        } else {
                            setText(item);
                            Tooltip tooltip = new Tooltip(item);
                            tooltip.setWrapText(true);
                            tooltip.setMaxWidth(300);
                            tooltip.setStyle("-fx-font-size: 12px;");
                            setTooltip(tooltip);
                        }
                    }
                };
            }
        });
        
        return col;
    }

    private TableColumn<MemberGroupClass, String> createStatusColumn(String title, String property, double width) {
        TableColumn<MemberGroupClass, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        col.setCellFactory(column -> new TableCell<MemberGroupClass, String>() {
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
                    setTooltip(null);
                } else {
                    statusText.setText(item);
                    
                    switch (item) {
                        case "Active":
                            statusDot.setFill(BLUE_INFO);
                            break;
                        case "Completed":
                            statusDot.setFill(GREEN_SUCCESS);
                            break;
                        default:
                            statusDot.setFill(GRAY_DARK);
                    }
                    
                    Tooltip tooltip = new Tooltip("Status: " + item);
                    tooltip.setStyle("-fx-font-size: 12px;");
                    setTooltip(tooltip);
                    
                    setGraphic(container);
                }
            }
        });
        return col;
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