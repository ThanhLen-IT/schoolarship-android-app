package com.example.myapplication;

/** Old entry point now forwards to the single persisted mentoring application flow. */
public class MenteeRegistrationActivity extends androidx.appcompat.app.AppCompatActivity {
    @Override
    protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        startActivity(new android.content.Intent(this, MentorDirectoryActivity.class));
        finish();
    }
}
