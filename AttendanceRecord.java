/** One attendance entry: a single class on a single day. */
public class AttendanceRecord {
    private final String date;
    private final String subject;
    private final String status; // "Present" or "Absent"

    public AttendanceRecord(String date, String subject, String status) {
        this.date = date;
        this.subject = subject;
        this.status = status;
    }

    public String getDate() { return date; }
    public String getSubject() { return subject; }
    public String getStatus() { return status; }
    public boolean isPresent() { return "Present".equals(status); }

    public String toCSV() {
        return date + "," + subject.replace(",", " ") + "," + status;
    }

    public static AttendanceRecord fromCSV(String line) {
        String[] p = line.split(",");
        return new AttendanceRecord(p[0].trim(), p[1].trim(), p[2].trim());
    }
}
