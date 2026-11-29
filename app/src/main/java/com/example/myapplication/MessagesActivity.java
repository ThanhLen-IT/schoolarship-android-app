package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;

import java.util.*;

public class MessagesActivity extends androidx.appcompat.app.AppCompatActivity {
    private MobileScreen ui;
    private int page = 0, pages = 0;
    private boolean loading;
    private final List<MobileData.Conversation> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new MobileScreen(this, "Tin nhắn");
        ui.button(ui.footer, "Làm mới", () -> load(1));
    }

    private void loadContacts() {
        contactList = new ArrayList<>();
        // Thanh phía trên: Chỉ hiển thị những người đang hoạt động (Online)
        contactList.add(new ContactAvatarItem("1", "Tâm Anh", R.drawable.avata_nam, true));
        contactList.add(new ContactAvatarItem("2", "DABI's", R.drawable.avata_nu, true));
        contactList.add(new ContactAvatarItem("4", "Lên", R.drawable.avata_nu, true));
    }

    private void loadConversations() {
        conversationList = new ArrayList<>();
        conversationList.add(new ConversationItem(
                "1",
                "Tâm Anh",
                "Bạn: Chúc em thành công.",
                "10:58",
                R.drawable.avata_nam,
                false,
                true
        ));
        conversationList.add(new ConversationItem(
                "2",
                "DABI's",
                "DABI's đã gửi một file đính kèm.",
                "10:28",
                R.drawable.avata_nu,
                false,
                true
        ));
        conversationList.add(new ConversationItem(
                "3",
                "Kim Ngân",
                "2 tin nhắn mới",
                "09:14",
                R.drawable.avata_nam,
                true,
                false
        ));
        conversationList.add(new ConversationItem(
                "4",
                "Lên",
                "526 tin nhắn mới",
                "T.5",
                R.drawable.avata_nu,
                true,
                true
        ));
        conversationList.add(new ConversationItem(
                "5",
                "Thu Trâm",
                "Đã bày tỏ cảm xúc ❤️ về tin nhắn của...",
                "T.5",
                R.drawable.avata_nam,
                false,
                false
        ));
        conversationList.add(new ConversationItem(
                "6",
                "Thu Vo",
                "Ok bé",
                "T.4",
                R.drawable.avata_nu,
                false,
                false
        ));
    }

    private void render() {
        ui.rows.removeAllViews();
        for (MobileData.Conversation c : items) {
            android.widget.LinearLayout row = ui.card();
            ui.text(
                    row,
                    c.peer_name + (c.unread_count > 0 ? " · " + c.unread_count + " chưa đọc" : ""),
                    18);
            ui.text(row, c.last_message, 14);
            ui.button(
                    row,
                    "Mở trò chuyện",
                    () ->
                            startActivity(
                                    new Intent(this, ChatDetailActivity.class)
                                            .putExtra("conversation_id", c.id)
                                            .putExtra(EXTRA_NAME, c.peer_name)));
        }
        if (page < pages) ui.button(ui.rows, "Tải thêm", () -> load(page + 1));
        ui.ready(items.isEmpty());
    }

    static final String EXTRA_NAME = "peer_name";
}
