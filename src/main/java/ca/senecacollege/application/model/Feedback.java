package ca.senecacollege.application.model;

public class Feedback {
    private final int feedbackId;
    private final int reservationId;
    private final String name;
    private final String phone;
    private final String comments;
    private final int rating;

    public Feedback(int feedbackId, int reservationId, String name, String phone, String comments, int rating) {
        this.feedbackId = feedbackId;
        this.reservationId = reservationId;
        this.name = name;
        this.phone = phone;
        this.comments = comments;
        this.rating = rating;
    }

    public int getFeedbackId() { return feedbackId; }
    public int getReservationId() { return reservationId; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getComments() { return comments; }
    public int getRating() { return rating; }
}
