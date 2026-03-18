package controller;

import controller.dialogs.ConfirmationDialog;
import controller.dialogs.InfoDialog;
import controller.dialogs.ErrorDialog;
import controller.dialogs.WarningDialog;
import controller.dialogs.DetailsDialog;
import controller.login;
import util.SupabaseConnection;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Interpolator;
import javafx.util.Duration;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.collections.transformation.FilteredList;
import javafx.util.Callback;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

public abstract class BaseDashboard extends Application {

    // ==================== SHARED COLORS ====================
    protected static final Color ORANGE_PRIMARY = Color.rgb(255, 107, 53);
    protected static final Color ORANGE_DARK = Color.rgb(255, 140, 0);
    protected static final Color ORANGE_HOVER = Color.rgb(255, 228, 214);
    protected static final Color GRAY_LIGHT = Color.rgb(248, 249, 250);
    protected static final Color GRAY_DARK = Color.rgb(108, 117, 125);
    protected static final Color WHITE_COLOR = Color.rgb(255, 255, 255);
    protected static final Color GREEN_NEUTRAL = Color.rgb(40, 167, 69);
    protected static final Color RED_NEUTRAL = Color.rgb(220, 53, 69);
    protected static final Color ORANGE_WARNING_NEUTRAL = Color.rgb(255, 193, 7);
    protected static final Color BLUE_INFO = Color.rgb(0, 123, 255);

    // ==================== SHARED UI COMPONENTS ====================
    protected VBox sidebar;
    protected StackPane contentArea;
    protected Label selectedMenuItem;
    protected Label selectedSubMenuItem;
    protected Stage primaryStage;
    protected DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    
    // Loading indicators
    protected ProgressIndicator loadingIndicator;
    protected Label loadingLabel;
    protected VBox loadingOverlay;
    
    // User data
    protected int currentUserId;
    protected int currentGymId;
    protected String currentUsername;
    protected String currentUserFullName;
    protected boolean isDataLoaded = false;

    // ==================== ABSTRACT METHODS ====================
    protected abstract void loadAllDataAsync();
    protected abstract String getDashboardTitle();
    protected abstract String getUserRole();
    protected abstract VBox createSidebar();
    protected abstract void refreshCurrentView();

    // ==================== SHARED UTILITY METHODS ====================

    public void setUserData(int userId, int gymId, String username) {
        this.currentUserId = userId;
        this.currentGymId = gymId;
        this.currentUsername = username;
        loadUserFullName();
    }

    private void loadUserFullName() {
        try {
            String filter = "id=eq." + currentUserId;
            // تصحيح: استخدام executeQueryWithFilter بدلاً من executeQuery
            JSONArray users = SupabaseConnection.executeQueryWithFilter(
                "users", 
                "*,person:person_id(first_name,last_name)", 
                filter
            );
            if (users != null && users.length() > 0) {
                JSONObject user = users.getJSONObject(0);
                JSONObject person = user.getJSONObject("person");
                String firstName = person.optString("first_name", "");
                String lastName = person.optString("last_name", "");
                currentUserFullName = (firstName + " " + lastName).trim();
                if (currentUserFullName.isEmpty()) {
                    currentUserFullName = currentUsername;
                }
            } else {
                currentUserFullName = currentUsername;
            }
        } catch (Exception e) {
            currentUserFullName = currentUsername;
        }
    }

    // ==================== SHARED SUPABASE HELPERS ====================
    
    protected JSONArray executeQuery(String table, String select, String filter) throws Exception {
        return SupabaseConnection.executeQueryWithFilter(table, select, filter);
    }
    
    protected JSONArray executeQueryWithFilter(String table, String filter) throws Exception {
        return SupabaseConnection.executeQueryWithFilter(table, "*", filter);
    }
    
    protected int executeDelete(String table, String filter) throws Exception {
        return SupabaseConnection.deleteFromTable(table, filter);
    }
    
    protected JSONObject executeInsert(String table, JSONObject data) throws Exception {
        return SupabaseConnection.insertIntoTable(table, data);
    }
    
    protected JSONObject callRPC(String functionName, JSONObject params) throws Exception {
        return SupabaseConnection.callRPC(functionName, params);
    }
    
    protected JSONObject logActivity(String actionType, String targetTable, int targetId, String targetName) {
        try {
            JSONObject data = new JSONObject();
            data.put("actor_id", currentUserId);
            data.put("gym_id", currentGymId);
            data.put("action_type", actionType);
            data.put("target_table", targetTable);
            data.put("target_id", targetId);
            data.put("target_name", targetName);
            data.put("action_time", LocalDateTime.now().toString());
            
            return executeInsert("activity_logs", data);
        } catch (Exception e) {
            System.err.println("Error logging activity: " + e.getMessage());
            return null;
        }
    }
    
    protected JSONObject logActivitySimple(String actionType, String targetName) {
        return logActivity(actionType, "none", -1, targetName);
    }

    // ==================== SHARED LOADING METHODS ====================
    
    protected void showLoadingOverlay(String message) {
        if (loadingOverlay == null) {
            loadingOverlay = new VBox(20);
            loadingOverlay.setAlignment(Pos.CENTER);
            loadingOverlay.setStyle("-fx-background-color: rgba(255, 255, 255, 0.9); -fx-background-radius: 15;");
            loadingOverlay.setPadding(new Insets(30));
            
            loadingIndicator = new ProgressIndicator();
            loadingIndicator.setPrefSize(60, 60);
            
            loadingLabel = new Label(message);
            loadingLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 16));
            loadingLabel.setTextFill(ORANGE_PRIMARY);
            
            loadingOverlay.getChildren().addAll(loadingIndicator, loadingLabel);
        } else {
            loadingLabel.setText(message);
        }
        
        if (!contentArea.getChildren().contains(loadingOverlay)) {
            loadingOverlay.setMaxWidth(300);
            loadingOverlay.setMaxHeight(200);
            contentArea.getChildren().add(loadingOverlay);
            StackPane.setAlignment(loadingOverlay, Pos.CENTER);
        }
    }
    
    protected void hideLoadingOverlay() {
        if (loadingOverlay != null && contentArea.getChildren().contains(loadingOverlay)) {
            contentArea.getChildren().remove(loadingOverlay);
        }
    }

    // ==================== SHARED UI BUILDING METHODS ====================

    protected BorderPane createRoot() {
        BorderPane root = new BorderPane();
        setupBackground(root);
        return root;
    }

    protected void setupBackground(BorderPane root) {
        Stop[] stops = new Stop[] { new Stop(0, GRAY_LIGHT), new Stop(1, WHITE_COLOR) };
        LinearGradient gradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops);
        root.setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, Insets.EMPTY)));
    }

    protected HBox createHeader() {
        HBox topBar = new HBox();
        topBar.setAlignment(Pos.CENTER);
        topBar.setPadding(new Insets(15, 20, 15, 20));
        topBar.setStyle("-fx-background-color: transparent;");

        HBox logoContainer = new HBox(10);
        logoContainer.setAlignment(Pos.CENTER_LEFT);

        Text gymText = new Text("GYM");
        gymText.setFont(Font.font("Montserrat", FontWeight.EXTRA_BOLD, 28));
        gymText.setFill(Color.rgb(40, 40, 40));

        Text powerText = new Text("POWER");
        powerText.setFont(Font.font("Montserrat", FontWeight.BLACK, 28));
        powerText.setFill(ORANGE_PRIMARY);

        Text muscleIcon = new Text("💪");
        muscleIcon.setFont(Font.font("Segoe UI Emoji", FontWeight.BLACK, 35));
        muscleIcon.setFill(ORANGE_PRIMARY);
        applyMuscleEmojiAnimation(muscleIcon);

        logoContainer.getChildren().addAll(gymText, powerText, muscleIcon);

        HBox welcomeBox = new HBox();
        welcomeBox.setAlignment(Pos.CENTER);
        HBox.setHgrow(welcomeBox, Priority.ALWAYS);
        
        String displayName = (currentUserFullName != null && !currentUserFullName.isEmpty()) ? currentUserFullName : getUserRole();
        Text welcomeText = new Text("Welcome, " + displayName);
        welcomeText.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 15));
        welcomeText.setFill(GRAY_DARK);
        
        welcomeBox.getChildren().add(welcomeText);

        HBox logoutBox = new HBox();
        logoutBox.setAlignment(Pos.CENTER_RIGHT);
        
        Button logoutButton = new Button("Logout");
        logoutButton.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-border-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-border-radius: 6;" +
            "-fx-background-radius: 6;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 5 12 5 12;" +
            "-fx-font-size: 13px;"
        );
        
        logoutButton.setOnMouseEntered(e -> {
            logoutButton.setStyle(
                "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
                "-fx-text-fill: white;" +
                "-fx-border: none;" +
                "-fx-background-radius: 6;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 5 12 5 12;" +
                "-fx-font-size: 13px;"
            );
        });
        
        logoutButton.setOnMouseExited(e -> {
            logoutButton.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: " + toRgbString(ORANGE_PRIMARY) + ";" +
                "-fx-border-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
                "-fx-border-radius: 6;" +
                "-fx-background-radius: 6;" +
                "-fx-cursor: hand;" +
                "-fx-padding: 5 12 5 12;" +
                "-fx-font-size: 13px;"
            );
        });
        
        logoutButton.setOnAction(e -> handleLogout());
        
        logoutBox.getChildren().add(logoutButton);

        topBar.getChildren().addAll(logoContainer, welcomeBox, logoutBox);
        return topBar;
    }

    protected void handleLogout() {
        if (ConfirmationDialog.show(primaryStage, "Logout", "Are you sure you want to logout?")) {
            login loginScreen = new login();
            try {
                loginScreen.start(new Stage());
                primaryStage.close();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    protected HBox createMainContainer() {
        HBox mainContainer = new HBox();
        mainContainer.setPadding(new Insets(10));
        mainContainer.setSpacing(10);
        HBox.setHgrow(mainContainer, Priority.ALWAYS);

        sidebar = createSidebar();
        
        ScrollPane sidebarScrollPane = new ScrollPane(sidebar);
        sidebarScrollPane.setFitToWidth(true);
        sidebarScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sidebarScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sidebarScrollPane.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;" +
            "-fx-padding: 0;"
        );
        
        final double SIDEBAR_WIDTH = 270;
        sidebarScrollPane.setPrefWidth(SIDEBAR_WIDTH);
        sidebarScrollPane.setMaxWidth(SIDEBAR_WIDTH);
        sidebarScrollPane.setMinWidth(SIDEBAR_WIDTH);
        
        sidebar.prefWidthProperty().bind(sidebarScrollPane.widthProperty().subtract(15));
        
        contentArea = new StackPane();
        contentArea.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 15;" +
            "-fx-border-color: rgba(255, 107, 53, 0.1);" +
            "-fx-border-radius: 15;" +
            "-fx-border-width: 1;"
        );
        
        DropShadow contentShadow = new DropShadow();
        contentShadow.setColor(Color.rgb(0, 0, 0, 0.05));
        contentShadow.setRadius(15);
        contentShadow.setOffsetY(5);
        contentArea.setEffect(contentShadow);
        
        VBox welcomeBox = new VBox(20);
        welcomeBox.setAlignment(Pos.CENTER);
        welcomeBox.setPadding(new Insets(50));
        
        Text welcomeText = new Text("Welcome to " + getDashboardTitle());
        welcomeText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        welcomeText.setFill(ORANGE_PRIMARY);
        
        Label loadingMessage = new Label("Loading data, please wait...");
        loadingMessage.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 16));
        loadingMessage.setTextFill(GRAY_DARK);
        
        ProgressIndicator indicator = new ProgressIndicator();
        indicator.setPrefSize(50, 50);
        
        welcomeBox.getChildren().addAll(welcomeText, indicator, loadingMessage);
        contentArea.getChildren().add(welcomeBox);

        HBox.setHgrow(contentArea, Priority.ALWAYS);
        mainContainer.getChildren().addAll(sidebarScrollPane, contentArea);
        return mainContainer;
    }

    protected Label createMenuItem(String text, String id, Node icon) {
        HBox itemContent = new HBox(8);
        itemContent.setAlignment(Pos.CENTER_LEFT);
        
        if (icon != null) {
            itemContent.getChildren().add(icon);
        }
        
        Label textLabel = new Label(text);
        textLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 14));
        textLabel.setTextFill(GRAY_DARK);
        
        itemContent.getChildren().add(textLabel);
        
        Label item = new Label();
        item.setGraphic(itemContent);
        item.setId(id);
        item.setPadding(new Insets(8, 15, 8, 15));
        item.setMaxWidth(Double.MAX_VALUE);
        
        updateMenuItemStyle(item, false);
        
        item.setOnMouseEntered(e -> {
            if (item != selectedMenuItem) {
                item.setStyle("-fx-background-color: " + toRgbString(ORANGE_HOVER) + "; -fx-background-radius: 8; -fx-cursor: hand;");
            }
        });
        
        item.setOnMouseExited(e -> {
            if (item != selectedMenuItem) {
                updateMenuItemStyle(item, false);
            }
        });
        
        return item;
    }

    protected Label createSubMenuItem(String text, String id) {
        Label item = new Label(text);
        item.setId(id);
        item.setFont(Font.font("Segoe UI", 13));
        item.setTextFill(GRAY_DARK);
        item.setPadding(new Insets(8, 15, 8, 15));
        item.setMaxWidth(Double.MAX_VALUE);
        
        updateSubMenuItemStyle(item, false);
        
        item.setOnMouseEntered(e -> {
            if (item != selectedSubMenuItem) {
                item.setStyle("-fx-background-color: " + toRgbString(ORANGE_HOVER) + "; -fx-background-radius: 6; -fx-cursor: hand;");
                item.setTextFill(ORANGE_PRIMARY);
            }
        });
        
        item.setOnMouseExited(e -> {
            if (item != selectedSubMenuItem) {
                updateSubMenuItemStyle(item, false);
            }
        });
        
        return item;
    }

    protected void selectMenuItem(Label item) {
        if (selectedMenuItem != null) {
            updateMenuItemStyle(selectedMenuItem, false);
        }
        selectedMenuItem = item;
        updateMenuItemStyle(selectedMenuItem, true);
    }

    protected void selectSubMenuItem(Label item) {
        if (selectedSubMenuItem != null) {
            updateSubMenuItemStyle(selectedSubMenuItem, false);
        }
        selectedSubMenuItem = item;
        updateSubMenuItemStyle(selectedSubMenuItem, true);
    }

    protected void updateMenuItemStyle(Label item, boolean selected) {
        if (selected) {
            item.setStyle("-fx-background-color: " + toRgbString(ORANGE_HOVER) + "; -fx-background-radius: 8; -fx-cursor: hand;");
            if (item.getGraphic() instanceof HBox) {
                HBox hbox = (HBox) item.getGraphic();
                for (Node node : hbox.getChildren()) {
                    if (node instanceof Label) {
                        ((Label) node).setTextFill(ORANGE_PRIMARY);
                    }
                }
            }
        } else {
            item.setStyle("-fx-background-color: transparent; -fx-background-radius: 8; -fx-cursor: hand;");
            if (item.getGraphic() instanceof HBox) {
                HBox hbox = (HBox) item.getGraphic();
                for (Node node : hbox.getChildren()) {
                    if (node instanceof Label) {
                        ((Label) node).setTextFill(GRAY_DARK);
                    }
                }
            }
        }
    }

    protected void updateSubMenuItemStyle(Label item, boolean selected) {
        if (selected) {
            item.setStyle("-fx-background-color: " + toRgbString(ORANGE_HOVER) + "; -fx-background-radius: 6; -fx-cursor: hand;");
            item.setTextFill(ORANGE_PRIMARY);
        } else {
            item.setStyle("-fx-background-color: transparent; -fx-background-radius: 6; -fx-cursor: hand;");
            item.setTextFill(GRAY_DARK);
        }
    }

    protected void toggleSubMenu(VBox subMenu) {
        boolean visible = subMenu.isVisible();
        subMenu.setVisible(!visible);
        subMenu.setManaged(!visible);
    }

    protected Node createIconFromText(String text) {
        Label iconLabel = new Label(text);
        iconLabel.setFont(Font.font("Segoe UI Emoji", 16));
        iconLabel.setTextFill(GRAY_DARK);
        iconLabel.setPadding(new Insets(0, 5, 0, 0));
        return iconLabel;
    }

    protected Node createAccessControlIcon() {
        StackPane iconContainer = new StackPane();
        iconContainer.setPrefSize(24, 24);
        iconContainer.setPadding(new Insets(0, 5, 0, 0));
        
        Pane iconPane = new Pane();
        iconPane.setPrefSize(24, 24);
        
        double x = 12;
        double y = 8;
        
        Circle center = new Circle(x, y, 3);
        center.setFill(Color.rgb(30, 30, 30));
        
        Line horizontal = new Line(x, y, x - 10, y);
        horizontal.setStrokeWidth(2);
        horizontal.setStroke(Color.rgb(30, 30, 30));
        
        Line tiltedDownLeft = new Line(x, y, x - 5, y + 12);
        tiltedDownLeft.setStrokeWidth(2);
        tiltedDownLeft.setStroke(Color.rgb(30, 30, 30));
        
        Line tiltedUpLeft = new Line(x, y, x - 8, y - 5);
        tiltedUpLeft.setStrokeWidth(2);
        tiltedUpLeft.setStroke(Color.rgb(30, 30, 30));
        
        iconPane.getChildren().addAll(center, horizontal, tiltedDownLeft, tiltedUpLeft);
        iconContainer.getChildren().add(iconPane);
        
        return iconContainer;
    }

    // ==================== SHARED TABLE METHODS ====================

    protected VBox createTableContainer(String titleText) {
        VBox container = new VBox(15);
        container.setPadding(new Insets(20));
        VBox.setVgrow(container, Priority.ALWAYS);
        Text title = new Text(titleText);
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        title.setFill(ORANGE_PRIMARY);
        container.getChildren().add(title);
        return container;
    }

    protected TextField createSearchField(String prompt) {
        TextField searchField = new TextField();
        searchField.setPromptText(prompt);
        searchField.setPrefWidth(300);
        searchField.setStyle(
            "-fx-background-color: #f1f3f5;" +
            "-fx-background-radius: 15;" +
            "-fx-border-color: #dee2e6;" +
            "-fx-border-radius: 15;" +
            "-fx-padding: 8 15 8 15;"
        );
        return searchField;
    }

    protected HBox createTableButtons(String itemType, Runnable refreshAction, Runnable addAction) {
        HBox buttonBar = new HBox(10);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        
        Button addButton = new Button("+ Add " + itemType);
        styleAddButton(addButton);
        addButton.setOnAction(e -> addAction.run());
        
        buttonBar.getChildren().add(addButton);
        return buttonBar;
    }

    protected void styleAddButton(Button button) {
        button.setStyle(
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
        button.setEffect(buttonShadow);
        
        button.setOnMouseEntered(e -> {
            button.setStyle("-fx-background-color: " + toRgbString(ORANGE_DARK) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            DropShadow hoverShadow = new DropShadow();
            hoverShadow.setColor(ORANGE_PRIMARY.deriveColor(0, 1, 1, 0.6));
            hoverShadow.setRadius(8);
            hoverShadow.setOffsetY(4);
            button.setEffect(hoverShadow);
        });
        
        button.setOnMouseExited(e -> {
            button.setStyle("-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;");
            button.setEffect(buttonShadow);
        });
    }

    protected Button createOrangeFilterButton() {
        Button filterButton = new Button("Filter");
        filterButton.setStyle(
            "-fx-background-color: " + toRgbString(ORANGE_PRIMARY) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-weight: bold;"
        );
        filterButton.setPrefWidth(70);
        return filterButton;
    }

    protected Button createRedDeleteAllButton(String text, Runnable action) {
        Button button = new Button("🗑️ " + text);
        button.setStyle(
            "-fx-background-color: " + toRgbString(RED_NEUTRAL) + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 15 8 15;" +
            "-fx-font-weight: bold;"
        );
        button.setPrefWidth(120);
        button.setOnMouseEntered(e -> button.setStyle("-fx-background-color: " + toRgbString(RED_NEUTRAL.darker()) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;"));
        button.setOnMouseExited(e -> button.setStyle("-fx-background-color: " + toRgbString(RED_NEUTRAL) + "; -fx-text-fill: white; -fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 15 8 15; -fx-font-weight: bold;"));
        button.setOnAction(e -> action.run());
        return button;
    }

    protected <T> void setupDoubleClick(TableView<T> table, Consumer<T> action) {
        table.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                T selected = table.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    action.accept(selected);
                }
            }
        });
    }

    protected <T> TableColumn<T, Integer> createSerialColumn() {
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
        col.setStyle("-fx-alignment: CENTER;");
        return col;
    }

    protected <T> TableColumn<T, String> createStringColumn(String title, String property, double width) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        setupCellWithTooltip(col);
        return col;
    }

    protected <T> void setupCellWithTooltip(TableColumn<T, String> column) {
        column.setCellFactory(col -> new TableCell<T, String>() {
            private final Label label = new Label();
            {
                label.setMaxWidth(Double.MAX_VALUE);
                label.setEllipsisString("...");
                Tooltip tooltip = new Tooltip();
                tooltip.setShowDelay(javafx.util.Duration.millis(500));
                label.setTooltip(tooltip);
                
                label.textProperty().addListener((obs, oldVal, newVal) -> {
                    if (newVal != null && !newVal.isEmpty()) {
                        tooltip.setText(newVal);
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
                    label.setText(item);
                    setGraphic(label);
                    setText(null);
                }
            }
        });
    }

    protected <T> TableColumn<T, LocalDate> createDateColumn(String title, String property, double width) {
        TableColumn<T, LocalDate> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        col.setCellFactory(column -> new TableCell<T, LocalDate>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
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
        return col;
    }

    protected <T> TableColumn<T, LocalDateTime> createDateTimeColumn(String title, String property, double width) {
        TableColumn<T, LocalDateTime> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        col.setCellFactory(column -> new TableCell<T, LocalDateTime>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
            private final Label label = new Label();
            private final Tooltip tooltip = new Tooltip();
            
            {
                label.setMaxWidth(Double.MAX_VALUE);
                label.setEllipsisString("...");
                label.setTooltip(tooltip);
                tooltip.setShowDelay(javafx.util.Duration.millis(500));
            }
            
            @Override
            protected void updateItem(LocalDateTime time, boolean empty) {
                super.updateItem(time, empty);
                if (empty || time == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    String formatted = time.format(formatter);
                    label.setText(formatted);
                    tooltip.setText(formatted);
                    setGraphic(label);
                    setText(null);
                }
            }
        });
        return col;
    }

    protected <T> TableColumn<T, Double> createDoubleColumn(String title, String property, double width) {
        TableColumn<T, Double> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        col.setStyle("-fx-alignment: CENTER-RIGHT;");
        return col;
    }

    protected <T> void refreshTable(TableView<T> table) {
        if (table != null) table.refresh();
    }

    // ==================== SHARED DIALOG METHODS ====================

    protected void showConfirmDialog(String title, String message, Runnable onConfirm) {
        if (ConfirmationDialog.show(primaryStage, title, message)) {
            onConfirm.run();
        }
    }

    protected void showInfoDialog(String title, String message) {
        InfoDialog.show(primaryStage, title, message);
    }

    protected void showErrorDialog(String title, String message) {
        ErrorDialog.show(primaryStage, title, message);
    }

    protected void showWarningDialog(String title, String message) {
        WarningDialog.show(primaryStage, title, message);
    }

    // ==================== SHARED ANIMATION METHODS ====================

    protected void applyMuscleEmojiAnimation(Text muscleIcon) {
        ScaleTransition scaleTransition = new ScaleTransition(Duration.seconds(1.5), muscleIcon);
        scaleTransition.setToX(1.1);
        scaleTransition.setToY(1.1);
        scaleTransition.setCycleCount(ScaleTransition.INDEFINITE);
        scaleTransition.setAutoReverse(true);
        scaleTransition.setInterpolator(Interpolator.EASE_BOTH);
        
        RotateTransition rotateTransition = new RotateTransition(Duration.seconds(2), muscleIcon);
        rotateTransition.setByAngle(3);
        rotateTransition.setCycleCount(RotateTransition.INDEFINITE);
        rotateTransition.setAutoReverse(true);
        rotateTransition.setInterpolator(Interpolator.EASE_BOTH);
        
        ParallelTransition parallelTransition = new ParallelTransition(muscleIcon, scaleTransition, rotateTransition);
        parallelTransition.play();
    }

    // ==================== SHARED UTILITY METHODS ====================

    protected String toRgbString(Color color) {
        return String.format("rgb(%d, %d, %d)", 
            (int)(color.getRed() * 255),
            (int)(color.getGreen() * 255), 
            (int)(color.getBlue() * 255));
    }

    protected void setupKeyboardShortcuts(Scene scene) {
        scene.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ESCAPE:
                    handleExit();
                    break;
                case F1:
                    showInfoDialog("Help", "Press F1 for help\nF5 to refresh\nESC to exit");
                    break;
                case F5:
                    refreshCurrentView();
                    break;
                default:
                    break;
            }
        });
    }

    protected void handleExit() {
        showConfirmDialog("Exit", "Are you sure you want to exit?", () -> {
            primaryStage.close();
        });
    }
}