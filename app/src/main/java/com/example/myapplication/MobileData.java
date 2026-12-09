package com.example.myapplication;

import java.util.List;

public final class MobileData {
    public static class FeaturedMentorCriteria {
        public int minimum_reviews;
        public boolean active_scholarship_required;
    }
    public static class Option { public String value, label; }
    public static class Filters {
        public List<String> countries, types, majors, study_levels, program_types;
        public List<Option> country_options, type_options, program_options, major_options;
    }

    public static class Conversation {
        public String id, peer_id, peer_name, avatar_url, last_message, last_message_at;
        public int unread_count;
    }

    public static class Message {
        public String id, sender_id, message, created_at, client_message_id;
        public boolean is_read;
    }

    public static class NotificationPreferences { public boolean deadline_reminders; }

    public static class MentorHighlight {
        public String scholarship_id, title, ranking_status;
        public Integer rank;
        public Double ranking_score;
    }

    public static class Notice {
        public String id, title, content, type, reference_id, created_at;
        public boolean is_read;
    }

    public static class Ticket {
        public String id, subject, message, status, admin_response, created_at;
    }

    public static class Avatar {
        public String avatar_url;
    }

    public static class Mentor {
        public UserProfile mentor;
        public List<Review> reviews;
    }

    public static class Review {
        public String id, rating, comment, created_at, mentee_name, mentee_avatar;
    }

    public static class Request {
        public String id, request_note, requested_at, responded_at, response_note;
    }
}
