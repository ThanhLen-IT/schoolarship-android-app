package com.example.myapplication;

import org.junit.Test;
import static org.junit.Assert.*;
import com.google.gson.Gson;

public class UsernameFeatureTest {
    @Test public void handlesAreNormalizedWithoutChangingDisplayNames() {
        assertEquals("len123", UsernameText.normalize(" @LeN123 "));
        assertEquals("@len123", UsernameText.display("LeN123"));
        assertEquals("Lên\n@len123", UsernameText.name("Lên", "len123"));
        assertEquals("Lên", UsernameText.name("Lên", null));
        assertTrue(UsernameText.valid("@LEN_123"));
        assertFalse(UsernameText.valid("@ab"));
        assertFalse(UsernameText.valid("bad-handle"));
        assertFalse(UsernameText.valid("@@len123"));
    }
    @Test public void oldMentionKeepsItsUserIdAndUtf16OffsetsAfterHandleChanges() {
        CommunityPost post = new Gson().fromJson("{\"title\":\"Xin chào\",\"content\":\"🎓 @len123\","
                + "\"author_name\":\"Lên\",\"author_username\":\"newlen123\",\"mentions\":[{"
                + "\"user_id\":42,\"username\":\"len123\",\"field\":\"content\",\"start_index\":3,\"end_index\":10}]}", CommunityPost.class);
        PostMention mention = post.getMentions().get(0);
        assertEquals("42", mention.user_id);
        assertEquals("@len123", post.getRawContent().substring(mention.start_index, mention.end_index));
        assertEquals("Lên\n@newlen123", post.getAuthorName());
    }
    @Test public void rankingIncludesPublicHandle() {
        MentorRankingItem mentor = new Gson().fromJson("{\"mentor_id\":1,\"full_name\":\"Lên\",\"username\":\"len123\",\"rank\":1}", MentorRankingItem.class);
        assertEquals("Lên\n@len123", mentor.getMentorName());
    }
}
