package edu.sqllab;

import edu.sqllab.data.AppDatabase;
import edu.sqllab.data.DatabaseCatalog;
import edu.sqllab.data.DatabasePaths;
import edu.sqllab.data.DatabaseTable;
import edu.sqllab.data.Exercise;
import edu.sqllab.data.Lab;
import edu.sqllab.data.LabRepository;
import edu.sqllab.data.PracticeDatabase;
import edu.sqllab.data.QueryHistoryEntry;
import edu.sqllab.data.QueryResult;
import edu.sqllab.data.SqlExecutionService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import org.fxmisc.flowless.VirtualizedScrollPane;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SqlLabApp extends Application {
    private static final String STARTER_QUERY = """
            SELECT s.name,
                   c.course_name,
                   e.grade
            FROM Enrollments e
            JOIN Students s ON s.student_id = e.student_id
            JOIN Courses c ON c.course_id = e.course_id
            ORDER BY s.name
            LIMIT 20;
            """;
    private static final String KEYWORDS = String.join("|", List.of(
            "SELECT", "FROM", "WHERE", "JOIN", "LEFT", "RIGHT", "INNER", "OUTER", "ON",
            "GROUP", "BY", "HAVING", "ORDER", "ASC", "DESC", "LIMIT", "OFFSET", "AS",
            "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE",
            "VIEW", "DROP", "ALTER", "ADD", "COLUMN", "DISTINCT", "AND", "OR", "NOT",
            "NULL", "IS", "IN", "EXISTS", "BETWEEN", "LIKE", "CASE", "WHEN", "THEN",
            "ELSE", "END", "UNION", "ALL", "COUNT", "SUM", "AVG", "MIN", "MAX",
            "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "UNIQUE", "DEFAULT", "INTEGER",
            "TEXT", "REAL", "BOOLEAN"));
    private static final Pattern SQL_PATTERN = Pattern.compile(
            "(?<COMMENT>--[^\\n]*|/\\*(?:.|\\R)*?\\*/)"
                    + "|(?<STRING>'(?:''|[^'])*')"
                    + "|(?<KEYWORD>\\b(?:" + KEYWORDS + ")\\b)"
                    + "|(?<NUMBER>\\b\\d+(?:\\.\\d+)?\\b)",
            Pattern.CASE_INSENSITIVE);

    private final Map<String, DatabaseTable> tablesByName = new LinkedHashMap<>();
    private PracticeDatabase practiceDatabase;
    private LabRepository labRepository;
    private SqlExecutionService executionService;
    private DatabaseCatalog databaseCatalog;
    private Stage stage;
    private CodeArea codeArea;
    private Button runButton;
    private Button cancelButton;
    private Button refreshSchemaButton;
    private Button restoreDatabaseButton;
    private Label connectionStatus;
    private Circle connectionIndicator;
    private Label executionStatus;
    private Label resultSummary;
    private Label labDescription;
    private Label activeExerciseLabel;
    private Label curriculumProgress;
    private Label exerciseCount;
    private ListView<Lab> labList;
    private ListView<Exercise> exerciseList;
    private ListView<QueryHistoryEntry> historyList;
    private TreeView<String> schemaTree;
    private Button loadQueryButton;
    private Button inspectTableButton;
    private TableView<DisplayRow> resultsTable;
    private TextArea messagesArea;
    private TabPane outputTabs;
    private Tab resultsTab;
    private Tab messagesTab;
    private boolean queryCancellationRequested;
    private boolean practiceDatabaseOperationRunning;

    @Override
    public void start(Stage primaryStage) throws Exception {
        stage = primaryStage;
        DatabasePaths paths = new DatabasePaths(Path.of("data"));
        practiceDatabase = new PracticeDatabase(paths);
        AppDatabase appDatabase = new AppDatabase(paths);
        try {
            practiceDatabase.initialize();
            appDatabase.initialize();
        } catch (SQLException | IOException exception) {
            showStartupError(exception);
            return;
        }

        labRepository = new LabRepository(appDatabase);
        executionService = new SqlExecutionService(practiceDatabase);
        databaseCatalog = new DatabaseCatalog(practiceDatabase, executionService);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-shell");
        root.setTop(createTopBar());
        root.setLeft(createSidebar());
        root.setCenter(createWorkspace());

        Scene scene = new Scene(root, 1440, 900);
        scene.getStylesheets().add(getClass().getResource("/theme.css").toExternalForm());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.isControlDown() && event.getCode() == KeyCode.ENTER) {
                runQuery();
                event.consume();
            }
        });

        stage.setTitle("SQL Lab");
        stage.setMinWidth(980);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();
        codeArea.requestFocus();
        refreshHistory();
    }

    private Node createTopBar() {
        Label title = new Label("SQL LAB");
        title.getStyleClass().add("brand-title");

        HBox brand = new HBox(title);
        brand.setAlignment(Pos.CENTER_LEFT);

        connectionStatus = new Label("Connected");
        connectionStatus.getStyleClass().addAll("connection-status", "status-ready");
        connectionIndicator = new Circle(3, Color.web("#91e64b"));
        connectionStatus.setGraphic(connectionIndicator);
        connectionStatus.setGraphicTextGap(7);

        HBox bar = new HBox(20, brand, connectionStatus);
        bar.getStyleClass().add("top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        return bar;
    }

    private Node createSidebar() {
        TabPane navigation = new TabPane();
        navigation.getStyleClass().add("navigation-tabs");
        navigation.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        Tab databaseTab = new Tab("Database", createDatabasePanel());
        navigation.getTabs().addAll(
                new Tab("Labs", createLabsPanel()),
                databaseTab,
                new Tab("History", createHistoryPanel()));
        navigation.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldTab, selectedTab) -> {
                    if (selectedTab == databaseTab) {
                        refreshExplorer();
                    }
                });
        navigation.getSelectionModel().selectFirst();
        navigation.setPrefWidth(330);
        navigation.setMinWidth(270);
        navigation.setMaxWidth(390);
        return navigation;
    }

    private Node createLabsPanel() {
        labList = new ListView<>();
        labList.getStyleClass().add("navigation-list");
        labList.getSelectionModel().selectedItemProperty().addListener((observable, oldLab, newLab) -> {
            if (newLab == null) {
                exerciseList.getItems().clear();
                labDescription.setText("Choose a lab to see its exercises.");
                exerciseCount.setText("0 tasks");
                clearActiveExercise();
                return;
            }
            clearActiveExercise();
            curriculumProgress.setText(String.format("%02d / %02d",
                    labList.getItems().indexOf(newLab) + 1, labList.getItems().size()));
            labDescription.setText(newLab.description());
            try {
                List<Exercise> exercises = labRepository.listExercises(newLab.id());
                exerciseList.setItems(FXCollections.observableArrayList(exercises));
                exerciseCount.setText(exercises.size() + " tasks");
                exerciseList.getSelectionModel().clearSelection();
            } catch (SQLException exception) {
                exerciseCount.setText("Unavailable");
                showNavigationError("Could not load exercises", exception);
            }
        });
        labList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Lab lab, boolean empty) {
                super.updateItem(lab, empty);
                setText(null);
                setTooltip(lab == null ? null : new javafx.scene.control.Tooltip(lab.description()));
                if (empty || lab == null) {
                    setGraphic(null);
                    return;
                }
                String labNumber = lab.number() == 0 ? "0" : String.format("%02d", lab.number());
                Label number = new Label(labNumber);
                number.getStyleClass().add("list-number");
                Label title = new Label(lab.title());
                title.getStyleClass().add("lab-title");
                title.setWrapText(true);
                title.setMinWidth(0);
                HBox row = new HBox(8, number, title);
                row.getStyleClass().add("lab-row");
                row.setAlignment(Pos.CENTER_LEFT);
                row.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(title, Priority.ALWAYS);
                setGraphic(row);
            }
        });

        Label curriculumHeading = new Label("CURRICULUM");
        curriculumHeading.getStyleClass().add("panel-heading");
        curriculumProgress = new Label("01 / 05");
        curriculumProgress.getStyleClass().add("section-count");
        HBox curriculumHeader = new HBox(8, curriculumHeading, curriculumProgress);
        curriculumHeader.getStyleClass().add("list-section-header");
        curriculumHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(curriculumHeading, Priority.ALWAYS);

        Label exerciseHeading = new Label("Exercises");
        exerciseHeading.getStyleClass().add("panel-heading");
        exerciseCount = new Label("0 tasks");
        exerciseCount.getStyleClass().add("section-count");
        HBox exerciseHeader = new HBox(8, exerciseHeading, exerciseCount);
        exerciseHeader.getStyleClass().add("list-section-header");
        exerciseHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(exerciseHeading, Priority.ALWAYS);

        labDescription = new Label("Choose a lab to see its exercises.");
        labDescription.getStyleClass().add("secondary-copy");
        labDescription.setWrapText(true);
        labDescription.setMinHeight(36);

        exerciseList = new ListView<>();
        exerciseList.getStyleClass().addAll("navigation-list", "exercise-list");
        exerciseList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Exercise exercise, boolean empty) {
                super.updateItem(exercise, empty);
                setText(null);
                setTooltip(exercise == null ? null : new javafx.scene.control.Tooltip(exercise.question()));
                if (empty || exercise == null) {
                    setGraphic(null);
                    return;
                }
                Label number = new Label(String.format("%02d", getIndex() + 1));
                number.getStyleClass().add("list-number");
                Label question = new Label(exercise.question());
                question.getStyleClass().add("exercise-title");
                question.setWrapText(true);
                question.setMinWidth(0);
                HBox row = new HBox(8, number, question);
                row.getStyleClass().add("exercise-row");
                row.setAlignment(Pos.TOP_LEFT);
                row.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(question, Priority.ALWAYS);
                setGraphic(row);
            }
        });
        exerciseList.setOnMouseClicked(event -> {
            Exercise selected = exerciseList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                loadExercise(selected);
            }
        });
        exerciseList.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                Exercise selected = exerciseList.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    loadExercise(selected);
                    event.consume();
                }
            }
        });

        VBox panel = new VBox(8, curriculumHeader, labList, exerciseHeader,
                labDescription, exerciseList);
        panel.getStyleClass().add("side-panel");
        panel.setPadding(new Insets(12));
        VBox.setVgrow(labList, Priority.SOMETIMES);
        VBox.setVgrow(exerciseList, Priority.ALWAYS);
        try {
            labList.setItems(FXCollections.observableArrayList(labRepository.listLabs()));
            if (!labList.getItems().isEmpty()) {
                labList.getSelectionModel().selectFirst();
            }
        } catch (SQLException exception) {
            showNavigationError("Could not load labs", exception);
        }
        return panel;
    }

    private void loadExercise(Exercise exercise) {
        codeArea.replaceText(exercise.exampleQuery());
        codeArea.requestFocus();
        codeArea.moveTo(0);
        activeExerciseLabel.setText(exercise.question());
        activeExerciseLabel.setVisible(true);
        activeExerciseLabel.setManaged(true);
        setExecutionStatus("Exercise loaded", "execution-info");
    }

    private void clearActiveExercise() {
        if (activeExerciseLabel != null) {
            activeExerciseLabel.setText("");
            activeExerciseLabel.setVisible(false);
            activeExerciseLabel.setManaged(false);
        }
    }

    private Node createDatabasePanel() {
        schemaTree = new TreeView<>();
        schemaTree.getStyleClass().add("schema-tree");
        schemaTree.setShowRoot(true);
        schemaTree.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, selected) -> {
                    boolean canInspect = !practiceDatabaseOperationRunning && selected != null
                            && tablesByName.containsKey(selected.getValue());
                    inspectTableButton.setDisable(!canInspect);
                });
        schemaTree.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                inspectSelectedTable();
            }
        });

        Label hint = new Label("Refresh after changing tables. Select a table to inspect its rows.");
        hint.getStyleClass().add("secondary-copy");
        hint.setWrapText(true);
        refreshSchemaButton = new Button("Refresh schema");
        refreshSchemaButton.getStyleClass().add("button");
        refreshSchemaButton.setMaxWidth(Double.MAX_VALUE);
        refreshSchemaButton.setOnAction(event -> refreshExplorer());

        inspectTableButton = new Button("Inspect table");
        inspectTableButton.getStyleClass().addAll("button", "secondary-button");
        inspectTableButton.setMaxWidth(Double.MAX_VALUE);
        inspectTableButton.setDisable(true);
        inspectTableButton.setOnAction(event -> inspectSelectedTable());

        restoreDatabaseButton = new Button("Restore sample database");
        restoreDatabaseButton.getStyleClass().addAll("button", "destructive-button");
        restoreDatabaseButton.setMaxWidth(Double.MAX_VALUE);
        restoreDatabaseButton.setOnAction(event -> restorePracticeDatabase());
        Label restoreHint = new Label(
                "Removes practice changes. Labs and query history are kept.");
        restoreHint.getStyleClass().add("secondary-copy");
        restoreHint.setWrapText(true);

        VBox panel = new VBox(8, refreshSchemaButton, schemaTree,
                hint, inspectTableButton, restoreDatabaseButton, restoreHint);
        panel.getStyleClass().add("side-panel");
        panel.setPadding(new Insets(12));
        VBox.setVgrow(schemaTree, Priority.ALWAYS);
        return panel;
    }

    private Node createHistoryPanel() {
        historyList = new ListView<>();
        historyList.getStyleClass().add("navigation-list");
        historyList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(QueryHistoryEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : entry.toString());
                setTooltip(entry == null ? null : new javafx.scene.control.Tooltip(entry.query()));
                getStyleClass().removeAll("history-success", "history-failure");
                if (!empty && entry != null) {
                    getStyleClass().add(entry.succeeded() ? "history-success" : "history-failure");
                }
            }
        });
        historyList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldEntry, newEntry) -> loadQueryButton.setDisable(newEntry == null));

        Button refreshButton = new Button("Refresh history");
        refreshButton.getStyleClass().add("button");
        refreshButton.setMaxWidth(Double.MAX_VALUE);
        refreshButton.setOnAction(event -> refreshHistory());
        loadQueryButton = new Button("Load query");
        loadQueryButton.getStyleClass().addAll("button", "secondary-button");
        loadQueryButton.setMaxWidth(Double.MAX_VALUE);
        loadQueryButton.setDisable(true);
        loadQueryButton.setOnAction(event -> {
            QueryHistoryEntry selected = historyList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                codeArea.replaceText(selected.query());
                codeArea.requestFocus();
                setExecutionStatus("Query loaded from history", "execution-info");
            }
        });

        VBox panel = new VBox(8, refreshButton, historyList, loadQueryButton);
        panel.getStyleClass().add("side-panel");
        panel.setPadding(new Insets(12));
        VBox.setVgrow(historyList, Priority.ALWAYS);
        return panel;
    }

    private Node createWorkspace() {
        Label editorTitle = new Label("SQL Editor");
        editorTitle.getStyleClass().add("section-title");

        Button clearButton = new Button("Clear");
        clearButton.getStyleClass().add("button");
        clearButton.setOnAction(event -> {
            codeArea.clear();
            codeArea.requestFocus();
            setExecutionStatus("Editor cleared", "execution-info");
        });

        cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().addAll("button", "secondary-button");
        cancelButton.setVisible(false);
        cancelButton.setManaged(false);
        cancelButton.setOnAction(event -> cancelQuery());

        runButton = new Button("Run query");
        runButton.getStyleClass().addAll("button", "primary-button");
        runButton.setTooltip(new javafx.scene.control.Tooltip(
                "Execute the statement in the editor."));
        runButton.setOnAction(event -> runQuery());

        HBox editorActions = new HBox(8, clearButton, cancelButton, runButton);
        editorActions.setAlignment(Pos.CENTER_RIGHT);
        activeExerciseLabel = new Label();
        activeExerciseLabel.getStyleClass().add("active-exercise-copy");
        activeExerciseLabel.setWrapText(true);
        activeExerciseLabel.setVisible(false);
        activeExerciseLabel.setManaged(false);
        VBox editorTitleBlock = new VBox(2, editorTitle, activeExerciseLabel);
        HBox editorHeading = new HBox(12, editorTitleBlock, editorActions);
        editorHeading.getStyleClass().add("workspace-heading");
        editorHeading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(editorTitleBlock, Priority.ALWAYS);

        codeArea = new CodeArea();
        codeArea.getStyleClass().add("sql-code-area");
        codeArea.setParagraphGraphicFactory(LineNumberFactory.get(codeArea));
        codeArea.setWrapText(false);
        codeArea.replaceText(STARTER_QUERY);
        codeArea.multiPlainChanges()
                .successionEnds(Duration.ofMillis(120))
                .subscribe(ignore -> applyHighlighting());
        applyHighlighting();

        Canvas editorGrid = new Canvas();
        StackPane editorSurface = new StackPane(editorGrid, new VirtualizedScrollPane<>(codeArea));
        editorGrid.widthProperty().bind(editorSurface.widthProperty());
        editorGrid.heightProperty().bind(editorSurface.heightProperty());
        editorGrid.widthProperty().addListener((observable, oldValue, newValue) -> drawGrid(editorGrid));
        editorGrid.heightProperty().addListener((observable, oldValue, newValue) -> drawGrid(editorGrid));
        editorGrid.setMouseTransparent(true);
        editorSurface.getStyleClass().add("editor-surface");
        VBox editorPane = new VBox(0, editorHeading, editorSurface);
        editorPane.getStyleClass().add("editor-pane");
        VBox.setVgrow(editorSurface, Priority.ALWAYS);

        resultsTable = new TableView<>();
        resultsTable.getStyleClass().add("results-table");
        resultsTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        resultsTable.setPlaceholder(new Label("Run a query to see its results here."));

        resultSummary = new Label("Ready for your first query");
        resultSummary.getStyleClass().add("secondary-copy");
        HBox resultHeading = new HBox(resultSummary);
        resultHeading.getStyleClass().add("result-heading");
        resultHeading.setAlignment(Pos.CENTER_LEFT);

        VBox resultsContent = new VBox(8, resultHeading, resultsTable);
        resultsContent.setPadding(new Insets(12, 14, 14, 14));
        VBox.setVgrow(resultsTable, Priority.ALWAYS);

        messagesArea = new TextArea("SQL execution messages will appear here.");
        messagesArea.setEditable(false);
        messagesArea.setWrapText(true);
        messagesArea.getStyleClass().add("messages-area");
        VBox messageContent = new VBox(messagesArea);
        messageContent.setPadding(new Insets(12));
        VBox.setVgrow(messagesArea, Priority.ALWAYS);

        resultsTab = new Tab("Results", resultsContent);
        messagesTab = new Tab("Messages", messageContent);
        resultsTab.setClosable(false);
        messagesTab.setClosable(false);
        outputTabs = new TabPane(resultsTab, messagesTab);
        outputTabs.getStyleClass().add("output-tabs");

        executionStatus = new Label();
        executionStatus.getStyleClass().add("execution-status");
        setExecutionStatus("Ready", "execution-ready");
        HBox statusBar = new HBox(executionStatus);
        statusBar.getStyleClass().add("status-bar");
        statusBar.setAlignment(Pos.CENTER_LEFT);

        VBox resultPane = new VBox(0, outputTabs, statusBar);
        resultPane.getStyleClass().add("results-pane");
        VBox.setVgrow(outputTabs, Priority.ALWAYS);

        SplitPane splitPane = new SplitPane(editorPane, resultPane);
        splitPane.setOrientation(Orientation.VERTICAL);
        splitPane.setDividerPositions(0.40);
        splitPane.getStyleClass().add("workspace-split");
        VBox workspace = new VBox(splitPane);
        workspace.getStyleClass().add("workspace");
        VBox.setVgrow(splitPane, Priority.ALWAYS);
        return workspace;
    }

    private void drawGrid(Canvas canvas) {
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        graphics.setStroke(Color.web("#263744", 0.18));
        graphics.setLineWidth(1);
        for (double x = 88; x < canvas.getWidth(); x += 74) {
            graphics.strokeLine(x, 0, x, canvas.getHeight());
        }
        for (double y = 16; y < canvas.getHeight(); y += 26) {
            graphics.strokeLine(0, y, canvas.getWidth(), y);
        }
    }

    private void applyHighlighting() {
        if (codeArea == null) {
            return;
        }
        String text = codeArea.getText();
        Matcher matcher = SQL_PATTERN.matcher(text);
        StyleSpansBuilder<Collection<String>> spansBuilder = new StyleSpansBuilder<>();
        int lastEnd = 0;
        while (matcher.find()) {
            String style = matcher.group("COMMENT") != null ? "sql-comment"
                    : matcher.group("STRING") != null ? "sql-string"
                    : matcher.group("KEYWORD") != null ? "sql-keyword"
                    : "sql-number";
            spansBuilder.add(List.of(), matcher.start() - lastEnd);
            spansBuilder.add(List.of(style), matcher.end() - matcher.start());
            lastEnd = matcher.end();
        }
        spansBuilder.add(List.of(), text.length() - lastEnd);
        StyleSpans<Collection<String>> spans = spansBuilder.create();
        codeArea.setStyleSpans(0, spans);
    }

    private void runQuery() {
        if (runButton == null || runButton.isDisabled()) {
            return;
        }
        String sql = codeArea.getText();
        if (sql.isBlank()) {
            setExecutionStatus("Enter a SQL statement first", "execution-warning");
            messagesArea.setText("Nothing was run. Enter a SQL statement in the editor.");
            messagesTab.setText("Messages  1");
            outputTabs.getSelectionModel().select(1);
            return;
        }

        setQueryRunning(true);
        queryCancellationRequested = false;
        setExecutionStatus("Executing query...", "execution-running");
        setConnectionStatusRunning(true);

        Task<RunOutcome> task = new Task<>() {
            @Override
            protected RunOutcome call() {
                QueryResult result;
                try {
                    result = executionService.execute(sql);
                } catch (SQLException | IllegalArgumentException exception) {
                    try {
                        labRepository.recordQuery(sql, false);
                    } catch (SQLException historyException) {
                        exception.addSuppressed(historyException);
                    }
                    return new RunOutcome(null, exception, null);
                }
                try {
                    labRepository.recordQuery(sql, true);
                } catch (SQLException historyException) {
                    return new RunOutcome(result, null, historyException);
                }
                return new RunOutcome(result, null, null);
            }
        };
        task.setOnSucceeded(event -> {
            setQueryRunning(false);
            setConnectionStatusRunning(false);
            RunOutcome outcome = task.getValue();
            boolean wasCancelled = queryCancellationRequested;
            queryCancellationRequested = false;
            if (outcome.error() == null) {
                showQueryResult(outcome.result());
                if (outcome.historyError() != null) {
                    messagesArea.appendText("\n\nThe query ran, but history could not be saved: "
                            + outcome.historyError().getMessage());
                }
            } else if (wasCancelled) {
                showQueryCancelled(outcome.error());
            } else {
                showQueryError(outcome.error());
            }
            refreshHistory();
        });
        task.setOnFailed(event -> {
            setQueryRunning(false);
            setConnectionStatusRunning(false);
            Throwable failure = task.getException();
            if (queryCancellationRequested) {
                showQueryCancelled(failure);
            } else {
                showQueryError(failure);
            }
            queryCancellationRequested = false;
            refreshHistory();
        });
        Thread worker = new Thread(task, "sql-lab-query");
        worker.setDaemon(true);
        worker.start();
    }

    private void cancelQuery() {
        try {
            if (!executionService.cancelCurrentQuery()) {
                setExecutionStatus("Query is starting or already finishing", "execution-warning");
                return;
            }
            queryCancellationRequested = true;
            cancelButton.setDisable(true);
            setExecutionStatus("Cancelling query...", "execution-warning");
            messagesArea.setText("Cancellation requested. Your SQL remains in the editor.");
        } catch (SQLException exception) {
            setExecutionStatus("Could not cancel query", "execution-error");
            messagesArea.appendText("\n\nCould not cancel query: " + exception.getMessage());
        }
    }

    private void setQueryRunning(boolean running) {
        practiceDatabaseOperationRunning = running;
        runButton.setDisable(running);
        cancelButton.setDisable(false);
        cancelButton.setVisible(running);
        cancelButton.setManaged(running);
        setDatabaseActionsDisabled(running);
    }

    private void setDatabaseActionsDisabled(boolean disabled) {
        refreshSchemaButton.setDisable(disabled);
        restoreDatabaseButton.setDisable(disabled);
        TreeItem<String> selectedItem = schemaTree.getSelectionModel().getSelectedItem();
        boolean canInspectSelectedTable = selectedItem != null
                && tablesByName.containsKey(selectedItem.getValue());
        inspectTableButton.setDisable(disabled || !canInspectSelectedTable);
    }

    private void setConnectionStatusRunning(boolean running) {
        String oldStatus = running ? "status-ready" : "status-running";
        String newStatus = running ? "status-running" : "status-ready";
        connectionStatus.getStyleClass().remove(oldStatus);
        connectionStatus.getStyleClass().add(newStatus);
        connectionIndicator.setFill(Color.web(running ? "#f0df91" : "#91e64b"));
    }

    private void setExecutionStatus(String message, String stateClass) {
        executionStatus.setText(message);
        executionStatus.getStyleClass().removeAll(
                "execution-ready", "execution-running", "execution-success",
                "execution-warning", "execution-error", "execution-info");
        executionStatus.getStyleClass().add(stateClass);
    }

    private void showQueryResult(QueryResult result) {
        setExecutionStatus("Query complete", "execution-success");
        if (result.hasResultSet()) {
            populateResults(result);
            String rowCount = result.truncated()
                    ? result.rows().size() + "+ rows"
                    : result.rows().size() + " rows";
            resultSummary.setText(rowCount + " / " + result.elapsedMillis() + " ms");
            resultsTab.setText("Results  " + (result.truncated()
                    ? result.rows().size() + "+" : result.rows().size()));
            if (result.rows().isEmpty()) {
                resultsTable.setPlaceholder(new Label("No rows matched this query."));
            } else {
                resultsTable.setPlaceholder(new Label("No rows to display."));
            }
            if (result.truncated()) {
                messagesArea.setText("Query completed successfully.\n"
                        + "Showing the first " + result.rows().size()
                        + " rows. Add a LIMIT clause to narrow the results.");
            } else {
                messagesArea.setText("Query completed successfully.\n"
                        + result.rows().size() + " row(s) returned in " + result.elapsedMillis() + " ms.");
            }
        } else {
            resultsTable.getColumns().clear();
            resultsTable.getItems().clear();
            resultSummary.setText(result.affectedRows() + " rows affected / " + result.elapsedMillis() + " ms");
            resultsTab.setText("Results");
            resultsTable.setPlaceholder(new Label("Statement completed. No result rows to display."));
            messagesArea.setText("Statement completed successfully.\n"
                    + result.affectedRows() + " row(s) affected in " + result.elapsedMillis() + " ms.");
        }
        messagesTab.setText("Messages  1");
        outputTabs.getSelectionModel().select(0);
    }

    private void populateResults(QueryResult result) {
        resultsTable.getColumns().clear();
        resultsTable.getItems().clear();
        TableColumn<DisplayRow, Number> rowNumberColumn = new TableColumn<>("#");
        rowNumberColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(cell.getValue().number()));
        rowNumberColumn.setSortable(false);
        rowNumberColumn.setMinWidth(50);
        rowNumberColumn.setPrefWidth(54);
        rowNumberColumn.setMaxWidth(64);
        rowNumberColumn.getStyleClass().add("row-number-column");
        resultsTable.getColumns().add(rowNumberColumn);
        for (int index = 0; index < result.columns().size(); index++) {
            int columnIndex = index;
            String name = result.columns().get(index);
            TableColumn<DisplayRow, Object> column = new TableColumn<>(name);
            column.setCellValueFactory(cell ->
                    new ReadOnlyObjectWrapper<>(cell.getValue().values().get(columnIndex)));
            column.setPrefWidth(preferredColumnWidth(result, columnIndex));
            column.setMinWidth(80);
            column.setCellFactory(ignored -> new TableCell<>() {
                @Override
                protected void updateItem(Object value, boolean empty) {
                    super.updateItem(value, empty);
                    setGraphic(null);
                    getStyleClass().removeAll("null-cell", "row-number-cell");
                    if (empty) {
                        setText(null);
                    } else if (value == null) {
                        setText("NULL");
                        getStyleClass().add("null-cell");
                    } else if ("grade".equalsIgnoreCase(name)) {
                        String formattedValue = formatValue(value);
                        Label grade = new Label(formattedValue);
                        grade.getStyleClass().add("grade-chip");
                        grade.getStyleClass().add(formattedValue.startsWith("A")
                                ? "grade-high" : "grade-standard");
                        setText(null);
                        setGraphic(grade);
                    } else {
                        setText(formatValue(value));
                    }
                }
            });
            resultsTable.getColumns().add(column);
        }

        List<DisplayRow> displayRows = new ArrayList<>(result.rows().size());
        for (int index = 0; index < result.rows().size(); index++) {
            displayRows.add(new DisplayRow(index + 1, result.rows().get(index)));
        }
        resultsTable.getItems().setAll(displayRows);
    }

    private double preferredColumnWidth(QueryResult result, int columnIndex) {
        int longest = result.columns().get(columnIndex).length();
        for (List<Object> row : result.rows()) {
            Object value = row.get(columnIndex);
            if (value != null) {
                longest = Math.max(longest, formatValue(value).length());
            }
        }
        double availablePerColumn = Math.max(110,
                (resultsTable.getWidth() - 90) / result.columns().size());
        double contentWidth = Math.max(100, Math.min(360, longest * 8.0 + 34));
        return Math.max(availablePerColumn, contentWidth);
    }

    private String formatValue(Object value) {
        if (value instanceof byte[] bytes) {
            return "[BLOB, " + bytes.length + " bytes]";
        }
        return value.toString();
    }

    private void showQueryError(Throwable exception) {
        setExecutionStatus("Query failed", "execution-error");
        resultSummary.setText("Query did not run");
        messagesArea.setText("Query failed.\n\n" + exception.getMessage());
        for (Throwable suppressed : exception.getSuppressed()) {
            messagesArea.appendText("\n\nHistory could not be saved: " + suppressed.getMessage());
        }
        resultsTable.getColumns().clear();
        resultsTable.getItems().clear();
        resultsTable.setPlaceholder(new Label("Fix the SQL in the editor, then run it again."));
        resultsTab.setText("Results");
        messagesTab.setText("Messages  1");
        outputTabs.getSelectionModel().select(1);
    }

    private void showQueryCancelled(Throwable exception) {
        setExecutionStatus("Query cancelled", "execution-warning");
        resultSummary.setText("Query cancelled; editor text kept");
        messagesArea.setText("The query was cancelled. Your SQL remains in the editor.");
        for (Throwable suppressed : exception.getSuppressed()) {
            messagesArea.appendText("\n\nHistory could not be saved: " + suppressed.getMessage());
        }
        resultsTable.getColumns().clear();
        resultsTable.getItems().clear();
        resultsTable.setPlaceholder(new Label("The cancelled query has no results to display."));
        resultsTab.setText("Results");
        messagesTab.setText("Messages  1");
        outputTabs.getSelectionModel().select(1);
    }

    private void restorePracticeDatabase() {
        if (practiceDatabaseOperationRunning) {
            return;
        }

        ButtonType restoreButtonType = new ButtonType(
                "Restore sample database", ButtonBar.ButtonData.OK_DONE);
        Alert confirmation = new Alert(Alert.AlertType.WARNING);
        confirmation.setTitle("Restore sample database");
        confirmation.setHeaderText("Discard all practice database changes?");
        confirmation.setContentText(
                "This removes practice tables, views, triggers, and data changes, then restores "
                        + "the original University sample data. Labs and query history are kept.");
        confirmation.getButtonTypes().setAll(ButtonType.CANCEL, restoreButtonType);
        if (confirmation.showAndWait().filter(restoreButtonType::equals).isEmpty()) {
            return;
        }

        practiceDatabaseOperationRunning = true;
        setDatabaseActionsDisabled(true);
        setConnectionStatusRunning(true);
        setExecutionStatus("Restoring sample database...", "execution-running");
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws SQLException {
                practiceDatabase.restoreSampleData();
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            practiceDatabaseOperationRunning = false;
            setDatabaseActionsDisabled(false);
            setConnectionStatusRunning(false);
            refreshExplorer();
            setExecutionStatus("Sample database restored", "execution-success");
            messagesArea.setText("The original University sample data has been restored.\n"
                    + "Labs and query history were kept.");
            outputTabs.getSelectionModel().select(1);
        });
        task.setOnFailed(event -> {
            practiceDatabaseOperationRunning = false;
            setDatabaseActionsDisabled(false);
            setConnectionStatusRunning(false);
            Throwable failure = task.getException();
            setExecutionStatus("Could not restore sample database", "execution-error");
            messagesArea.setText("The sample database could not be restored.\n\n"
                    + failure.getMessage());
            outputTabs.getSelectionModel().select(1);
        });
        Thread worker = new Thread(task, "sql-lab-restore-database");
        worker.setDaemon(true);
        worker.start();
    }

    private void refreshExplorer() {
        if (schemaTree == null || practiceDatabaseOperationRunning) {
            return;
        }
        try {
            List<DatabaseTable> tables = databaseCatalog.listTables();
            tablesByName.clear();
            TreeItem<String> root = new TreeItem<>("University");
            root.setExpanded(true);
            for (DatabaseTable table : tables) {
                String tableLabel = table.name() + (table.view() ? "  [view]" : "");
                tablesByName.put(tableLabel, table);
                TreeItem<String> tableItem = new TreeItem<>(tableLabel);
                tableItem.setExpanded(true);
                for (edu.sqllab.data.TableColumn column : table.columns()) {
                    tableItem.getChildren().add(new TreeItem<>(column.toString()));
                }
                root.getChildren().add(tableItem);
            }
            schemaTree.setRoot(root);
            schemaTree.setShowRoot(true);
        } catch (SQLException exception) {
            showNavigationError("Could not refresh the database schema", exception);
        }
    }

    private void inspectSelectedTable() {
        if (practiceDatabaseOperationRunning) {
            return;
        }
        TreeItem<String> selected = schemaTree.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        DatabaseTable table = tablesByName.get(selected.getValue());
        if (table == null) {
            return;
        }
        try {
            QueryResult result = databaseCatalog.preview(table);
            populateResults(result);
            resultSummary.setText(table.name() + " / " + result.rows().size() + " rows shown");
            resultsTab.setText("Results  " + result.rows().size());
            messagesTab.setText("Messages  1");
            resultsTable.setPlaceholder(new Label("This table has no records yet."));
            messagesArea.setText("Showing up to 200 rows from " + table.name() + ".");
            outputTabs.getSelectionModel().select(0);
            setExecutionStatus("Table preview", "execution-info");
        } catch (SQLException | IllegalArgumentException exception) {
            showQueryError(exception);
        }
    }

    private void refreshHistory() {
        if (historyList == null) {
            return;
        }
        try {
            historyList.setItems(FXCollections.observableArrayList(labRepository.listHistory(100)));
        } catch (SQLException exception) {
            showNavigationError("Could not load query history", exception);
        }
    }

    private void showNavigationError(String title, Exception exception) {
        messagesArea.setText(title + ".\n\n" + exception.getMessage());
        outputTabs.getSelectionModel().select(1);
        setExecutionStatus(title, "execution-error");
    }

    private void showStartupError(Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("SQL Lab could not start");
        alert.setHeaderText("The local databases could not be initialized.");
        alert.setContentText(exception.getMessage());
        alert.showAndWait();
        Platform.exit();
    }

    private record RunOutcome(QueryResult result, Exception error, SQLException historyError) {
    }

    private record DisplayRow(int number, List<Object> values) {
    }

    public static void main(String[] args) {
        launch(args);
    }
}
