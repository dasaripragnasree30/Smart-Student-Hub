import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Pure calculation helpers (no JavaFX) so the logic is easy to test. */
public class Analytics {
    public static final double REQUIRED_PERCENT = 75.0;

    /** Attendance percentage per subject. */
    public static Map<String, Double> attendancePercent(List<AttendanceRecord> records) {
        Map<String, int[]> counts = new TreeMap<>(); // [attended, total]
        for (AttendanceRecord r : records) {
            int[] c = counts.computeIfAbsent(r.getSubject(), k -> new int[2]);
            if (r.isPresent()) c[0]++;
            c[1]++;
        }
        Map<String, Double> result = new TreeMap<>();
        counts.forEach((s, c) -> result.put(s, 100.0 * c[0] / c[1]));
        return result;
    }

    public static double overallPercent(List<AttendanceRecord> records) {
        if (records.isEmpty()) return 0;
        long present = records.stream().filter(AttendanceRecord::isPresent).count();
        return 100.0 * present / records.size();
    }

    /** Consecutive classes the student must attend to reach 75% (0 if already there). */
    public static int classesNeeded(int attended, int total) {
        return Math.max(0, (int) Math.ceil(3.0 * total - 4.0 * attended));
    }

    /** Classes that can still be missed while staying at or above 75% (0 if below). */
    public static int classesCanSkip(int attended, int total) {
        return Math.max(0, (int) Math.floor((4.0 * attended - 3.0 * total) / 3.0));
    }

    public static int[] attendedAndTotal(List<AttendanceRecord> records, String subject) {
        int attended = 0, total = 0;
        for (AttendanceRecord r : records) {
            if (r.getSubject().equals(subject)) {
                total++;
                if (r.isPresent()) attended++;
            }
        }
        return new int[]{attended, total};
    }

    /** Planned study hours per subject (all tasks, or only completed ones). */
    public static Map<String, Double> studyHours(List<StudyTask> tasks, boolean doneOnly) {
        Map<String, Double> result = new TreeMap<>();
        for (StudyTask t : tasks) {
            if (doneOnly && !t.isDone()) continue;
            result.merge(t.getSubject(), t.getHours(), Double::sum);
        }
        return result;
    }

    public static double completionPercent(List<StudyTask> tasks) {
        if (tasks.isEmpty()) return 0;
        long done = tasks.stream().filter(StudyTask::isDone).count();
        return 100.0 * done / tasks.size();
    }
}
