package com.example.myapplication;

public class UserProfile {
    private String avg_rating, hourly_rate, calendly_link, qr_payment_url, scholarship_name;
    private int total_reviews;
    public String getAverageRating() { return avg_rating; }
    public int getTotalReviews() { return total_reviews; }
    public String getHourlyRate() { return hourly_rate; }
    public String getBookingUrl() { return calendly_link; }
    public String getPaymentUrl() { return qr_payment_url; }
    public String getScholarshipName() { return scholarship_name; }
    private Boolean can_apply_for_mentoring;

    public boolean canApplyForMentoring() {
        return !Boolean.FALSE.equals(can_apply_for_mentoring);
    }

    private String id;
    private String email;
    private String full_name;
    private String username;
    private String university;
    private String major;
    private String bio;
    private java.util.List<String> skills;
    private boolean is_mentor;
    private String avatar_url;
    private String role;

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return full_name;
    }

    public String getUsername() {
        return username;
    }

    public String getUniversity() {
        return university;
    }

    public String getMajor() {
        return major;
    }

    public String getBio() {
        return bio;
    }

    public java.util.List<String> getSkills() {
        return skills;
    }

    public boolean isVerifiedMentor() {
        return is_mentor && "mentor".equals(role);
    }

    public String getAvatarUrl() {
        return avatar_url;
    }

    public String getRole() {
        return role;
    }
}
