/** One planned study session in the Study Planner. */
public class StudyTask {
    private final String date;
    private final String subject;
    private final String topic;
    private final double hours;
    private String status; // "Pending" or "Done"

    public StudyTask(String date, String subject, String topic, double hours, String status) {
        this.date = date;
        this.subject = subject;
        this.topic = topic;
        this.hours = hours;
        this.status = status;
    }

    public String getDate() { return date; }
    public String getSubject() { return subject; }
    public String getTopic() { return topic; }
    public double getHours() { return hours; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isDone() { return "Done".equals(status); }

    public String toCSV() {
        return date + "," + subject.replace(",", " ") + "," + topic.replace(",", " ")
                + "," + hours + "," + status;
    }

    public static StudyTask fromCSV(String line) {
        String[] p = line.split(",");
        return new StudyTask(p[0].trim(), p[1].trim(), p[2].trim(),
                Double.parseDouble(p[3].trim()), p[4].trim());
    }
}
