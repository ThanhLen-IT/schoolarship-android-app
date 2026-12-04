package com.example.myapplication;

public class UserProfile {
    private String scholarship_id;
    public String getScholarshipId() { return scholarship_id; }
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

    private String phone, birth_date, experience_role, experience_organization;
    private boolean is_following;
    private Integer follower_count, following_count, post_count;
    public boolean hasSocialCounts() { return follower_count != null; }
    public int getPostCount() { return post_count == null ? 0 : post_count; }
    public String getPhone() { return phone; }
    public String getBirthDate() { return birth_date; }
    public String getExperienceRole() { return experience_role; }
    public String getExperienceOrganization() { return experience_organization; }
    public boolean isFollowing() { return is_following; }
    public int getFollowerCount() { return follower_count == null ? 0 : follower_count; }
    public int getFollowingCount() { return following_count == null ? 0 : following_count; }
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
