import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.Map;

public class SmartStudentHubApp extends Application {

    private static final String ATT_FILE = "attendance.csv";
    private static final String TASK_FILE = "tasks.csv";
    private static final String[] SUBJECTS = {"Java", "DSA", "Math", "COA", "SE"};

    private final ObservableList<AttendanceRecord> attendance = FXCollections.observableArrayList();
    private final ObservableList<StudyTask> tasks = FXCollections.observableArrayList();

    private final Label attSummary = new Label();
    private final Label taskSummary = new Label();
    private final VBox analyticsBox = new VBox(10);

    @Override
    public void start(Stage stage) {
        loadAttendance();
        loadTasks();

        TabPane tabs = new TabPane(
                tab("Attendance", buildAttendanceTab()),
                tab("Study Planner", buildPlannerTab()),
                tab("Analytics", buildAnalyticsTab()));

        refreshAll();

        stage.setTitle("Smart Student Hub - Attendance & Study Planner");
        Scene scene = new Scene(tabs, 800, 520);
        var css = getClass().getResource("/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setScene(scene);
        stage.show();
    }

    private Tab tab(String title, javafx.scene.Node content) {
        Tab t = new Tab(title, content);
        t.setClosable(false);
        return t;
    }

    // ---------------- Attendance tab ----------------
    private VBox buildAttendanceTab() {
        DatePicker datePicker = new DatePicker(LocalDate.now());
        ComboBox<String> subjectBox = new ComboBox<>(FXCollections.observableArrayList(SUBJECTS));
        subjectBox.setValue(SUBJECTS[0]);
        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList("Present", "Absent"));
        statusBox.setValue("Present");
        Button addBtn = new Button("Mark Attendance");
        HBox inputBar = new HBox(10, datePicker, subjectBox, statusBox, addBtn);
        inputBar.setPadding(new Insets(10));

        FilteredList<AttendanceRecord> filtered = new FilteredList<>(attendance, r -> true);
        TableView<AttendanceRecord> table = new TableView<>(filtered);
        table.getColumns().addAll(
                col("Date", "date", 150), col("Subject", "subject", 200), col("Status", "status", 150));

        ComboBox<String> filterBox = new ComboBox<>(FXCollections.observableArrayList(
                "All", SUBJECTS[0], SUBJECTS[1], SUBJECTS[2], SUBJECTS[3], SUBJECTS[4]));
        filterBox.setValue("All");
        filterBox.setOnAction(e -> {
            String sel = filterBox.getValue();
            filtered.setPredicate(r -> sel.equals("All") || r.getSubject().equals(sel));
        });

        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.setOnAction(e -> {
            AttendanceRecord sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                attendance.remove(sel);
                saveAttendance();
                refreshAll();
            }
        });

        addBtn.setOnAction(e -> {
            if (datePicker.getValue() == null) {
                new Alert(Alert.AlertType.ERROR, "Please pick a date.").showAndWait();
                return;
            }
            AttendanceRecord rec = new AttendanceRecord(
                    datePicker.getValue().toString(), subjectBox.getValue(), statusBox.getValue());
            attendance.add(rec);
            appendLine(ATT_FILE, rec.toCSV());
            refreshAll();
        });

        HBox bottom = new HBox(15, new Label("Filter:"), filterBox, deleteBtn, attSummary);
        bottom.setPadding(new Insets(10));
        VBox root = new VBox(10, inputBar, table, bottom);
        root.setPadding(new Insets(10));
        return root;
    }

    // ---------------- Study Planner tab ----------------
    private VBox buildPlannerTab() {
        DatePicker datePicker = new DatePicker(LocalDate.now());
        ComboBox<String> subjectBox = new ComboBox<>(FXCollections.observableArrayList(SUBJECTS));
        subjectBox.setValue(SUBJECTS[0]);
        TextField topicField = new TextField();
        topicField.setPromptText("Topic (e.g., JavaFX Charts)");
        TextField hoursField = new TextField();
        hoursField.setPromptText("Hours");
        hoursField.setPrefWidth(70);
        Button addBtn = new Button("Add Task");
        HBox inputBar = new HBox(10, datePicker, subjectBox, topicField, hoursField, addBtn);
        inputBar.setPadding(new Insets(10));

        TableView<StudyTask> table = new TableView<>(tasks);
        TableColumn<StudyTask, String> topicCol = col("Topic", "topic", 200);
        TableColumn<StudyTask, Double> hoursCol = new TableColumn<>("Hours");
        hoursCol.setCellValueFactory(new PropertyValueFactory<>("hours"));
        table.getColumns().addAll(col("Date", "date", 110), col("Subject", "subject", 120),
                topicCol, hoursCol, col("Status", "status", 100));

        Button doneBtn = new Button("Mark Done");
        doneBtn.setOnAction(e -> {
            StudyTask sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                sel.setStatus("Done");
                table.refresh();
                saveTasks();
                refreshAll();
            }
        });
        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.setOnAction(e -> {
            StudyTask sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                tasks.remove(sel);
                saveTasks();
                refreshAll();
            }
        });

        addBtn.setOnAction(e -> {
            try {
                double hrs = Double.parseDouble(hoursField.getText().trim());
                if (hrs <= 0) throw new NumberFormatException();
                if (datePicker.getValue() == null) throw new IllegalStateException();
                String topic = topicField.getText().trim().isEmpty() ? "General revision" : topicField.getText().trim();
                StudyTask t = new StudyTask(datePicker.getValue().toString(),
                        subjectBox.getValue(), topic, hrs, "Pending");
                tasks.add(t);
                appendLine(TASK_FILE, t.toCSV());
                refreshAll();
                topicField.clear();
                hoursField.clear();
            } catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.ERROR, "Enter valid study hours (a number greater than 0).").showAndWait();
            } catch (IllegalStateException ex) {
                new Alert(Alert.AlertType.ERROR, "Please pick a date.").showAndWait();
            }
        });

        HBox bottom = new HBox(15, doneBtn, deleteBtn, taskSummary);
        bottom.setPadding(new Insets(10));
        VBox root = new VBox(10, inputBar, table, bottom);
        root.setPadding(new Insets(10));
        return root;
    }

    // ---------------- Analytics tab ----------------
    private VBox buildAnalyticsTab() {
        analyticsBox.setPadding(new Insets(10));
        return analyticsBox;
    }

    private void refreshAnalytics() {
        // Attendance % per subject
        CategoryAxis x1 = new CategoryAxis();
        NumberAxis y1 = new NumberAxis(0, 100, 25);
        y1.setLabel("Attendance %");
        BarChart<String, Number> attChart = new BarChart<>(x1, y1);
        attChart.setTitle("Attendance by Subject (minimum " + (int) Analytics.REQUIRED_PERCENT + "%)");
        attChart.setLegendVisible(false);
        attChart.setAnimated(false);
        XYChart.Series<String, Number> s1 = new XYChart.Series<>();
        StringBuilder advice = new StringBuilder();
        for (Map.Entry<String, Double> en : Analytics.attendancePercent(attendance).entrySet()) {
            s1.getData().add(new XYChart.Data<>(en.getKey(), en.getValue()));
            int[] c = Analytics.attendedAndTotal(attendance, en.getKey());
            if (en.getValue() < Analytics.REQUIRED_PERCENT) {
                advice.append(String.format("%s: %.1f%% - attend next %d classes to reach 75%%.   ",
                        en.getKey(), en.getValue(), Analytics.classesNeeded(c[0], c[1])));
            } else {
                advice.append(String.format("%s: %.1f%% - can skip %d more.   ",
                        en.getKey(), en.getValue(), Analytics.classesCanSkip(c[0], c[1])));
            }
        }
        attChart.getData().add(s1);

        // Study hours per subject: planned vs completed
        CategoryAxis x2 = new CategoryAxis();
        NumberAxis y2 = new NumberAxis();
        y2.setLabel("Hours");
        BarChart<String, Number> hrsChart = new BarChart<>(x2, y2);
        hrsChart.setTitle("Study Hours by Subject");
        hrsChart.setAnimated(false);
        XYChart.Series<String, Number> planned = new XYChart.Series<>();
        planned.setName("Planned");
        XYChart.Series<String, Number> completed = new XYChart.Series<>();
        completed.setName("Completed");
        Map<String, Double> all = Analytics.studyHours(tasks, false);
        Map<String, Double> done = Analytics.studyHours(tasks, true);
        for (Map.Entry<String, Double> en : all.entrySet()) {
            planned.getData().add(new XYChart.Data<>(en.getKey(), en.getValue()));
            completed.getData().add(new XYChart.Data<>(en.getKey(), done.getOrDefault(en.getKey(), 0.0)));
        }
        hrsChart.getData().addAll(planned, completed);

        Label adviceLabel = new Label(advice.length() == 0 ? "No attendance data yet." : advice.toString());
        adviceLabel.setWrapText(true);
        HBox charts = new HBox(10, attChart, hrsChart);
        analyticsBox.getChildren().setAll(charts, adviceLabel);
    }

    // ---------------- Shared helpers ----------------
    private <S> TableColumn<S, String> col(String title, String property, double width) {
        TableColumn<S, String> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(property));
        c.setPrefWidth(width);
        return c;
    }

    private void refreshAll() {
        double overall = Analytics.overallPercent(attendance);
        attSummary.setText(String.format("Overall attendance: %.1f%%%s", overall,
                (!attendance.isEmpty() && overall < Analytics.REQUIRED_PERCENT) ? "  [ALERT: below 75%!]" : ""));
        boolean low = !attendance.isEmpty() && overall < Analytics.REQUIRED_PERCENT;
        attSummary.setStyle("-fx-font-weight: bold; -fx-text-fill: " + (low ? "red" : "green") + ";");

        taskSummary.setText(String.format("Plan completion: %.0f%%  (%.1f h planned)",
                Analytics.completionPercent(tasks),
                tasks.stream().mapToDouble(StudyTask::getHours).sum()));
        taskSummary.setStyle("-fx-font-weight: bold; -fx-text-fill: #1a4fa0;");

        refreshAnalytics();
    }

    // ---------------- File handling ----------------
    private void loadAttendance() {
        for (String line : readLines(ATT_FILE)) {
            try { attendance.add(AttendanceRecord.fromCSV(line)); }
            catch (RuntimeException e) { System.err.println("Skipping bad line: " + line); }
        }
    }

    private void loadTasks() {
        for (String line : readLines(TASK_FILE)) {
            try { tasks.add(StudyTask.fromCSV(line)); }
            catch (RuntimeException e) { System.err.println("Skipping bad line: " + line); }
        }
    }

    private java.util.List<String> readLines(String file) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        Path path = Paths.get(file);
        if (!Files.exists(path)) return lines;
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) lines.add(line);
            }
        } catch (IOException e) {
            System.err.println("Error loading " + file + ": " + e.getMessage());
        }
        return lines;
    }

    private void appendLine(String file, String csv) {
        try (BufferedWriter w = Files.newBufferedWriter(Paths.get(file),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            w.write(csv);
            w.newLine();
        } catch (IOException e) {
            System.err.println("Error writing " + file + ": " + e.getMessage());
        }
    }

    private void saveAttendance() {
        try (BufferedWriter w = Files.newBufferedWriter(Paths.get(ATT_FILE))) {
            for (AttendanceRecord r : attendance) { w.write(r.toCSV()); w.newLine(); }
        } catch (IOException e) {
            System.err.println("Error updating " + ATT_FILE + ": " + e.getMessage());
        }
    }

    private void saveTasks() {
        try (BufferedWriter w = Files.newBufferedWriter(Paths.get(TASK_FILE))) {
            for (StudyTask t : tasks) { w.write(t.toCSV()); w.newLine(); }
        } catch (IOException e) {
            System.err.println("Error updating " + TASK_FILE + ": " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
