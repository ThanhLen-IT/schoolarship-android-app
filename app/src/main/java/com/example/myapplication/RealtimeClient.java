package com.example.myapplication;

import android.app.*;
import android.content.*;
import android.os.*;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import io.socket.client.IO;
import io.socket.client.Socket;

import org.json.JSONObject;

import java.util.*;

/** One authenticated connection per app process. Never embeds JWT in URL. */
final class RealtimeClient implements Application.ActivityLifecycleCallbacks {
    interface Listener {
        void onEvent(String event, JSONObject data);
    }

    private static RealtimeClient instance;
    private final Application app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<Listener> listeners = new HashSet<>();
    private Socket socket;
    private String token;
    private int visible;
    private boolean background, catchingUp;
    private String activeConversation;
    private java.lang.ref.WeakReference<Activity> resumed = new java.lang.ref.WeakReference<>(null);

    private RealtimeClient(Application a) {
        app = a;
        a.registerActivityLifecycleCallbacks(this);
    }

    static void install(Application app) {
        if (instance != null && instance.app != app) instance.disconnect();
        if (instance == null || instance.app != app) instance = new RealtimeClient(app);
    }

    static RealtimeClient get() {
        return instance;
    }

    void add(Listener listener) {
        listeners.add(listener);
        refresh();
    }

    void remove(Listener listener) {
        listeners.remove(listener);
    }

    void conversation(String id) {
        activeConversation = id;
    }

    boolean connected() {
        return socket != null && socket.connected();
    }

    void background(boolean enabled) {
        background = enabled;
        refresh();
    }

    void refresh() {
        String next = new TokenManager(app).getToken();
        if (next == null
                || next.isEmpty()
                || owner(next).isEmpty()
                || (visible == 0 && !background)) {
            disconnect();
            return;
        }
        if (socket != null && Objects.equals(token, next)) {
            if (!socket.connected()) socket.connect();
            return;
        }
        disconnect();
        token = next;
        IO.Options opts = new IO.Options();
        opts.forceNew = true;
        opts.auth = Collections.singletonMap("token", next);
        opts.transports = new String[] {"websocket"};
        opts.reconnection = true;
        opts.reconnectionDelay = 1000;
        opts.reconnectionDelayMax = 15000;
        try {
            Socket created = IO.socket(ApiClient.getClient().baseUrl().toString(), opts);
            socket = created;
            created.on(
                    Socket.EVENT_CONNECT,
                    args ->
                            main.post(
                                    () -> {
                                        if (socket != created) return;
                                        dispatch("connected", null);
                                        catchUp(next);
                                    }));
            created.on(
                    Socket.EVENT_DISCONNECT,
                    args ->
                            main.post(
                                    () -> {
                                        if (socket == created) dispatch("disconnected", null);
                                    }));
            created.on(
                    Socket.EVENT_CONNECT_ERROR,
                    args ->
                            main.post(
                                    () -> {
                                        if (socket != created) return;
                                        if (args.length > 0 && args[0] instanceof JSONObject) {
                                            JSONObject error = (JSONObject) args[0];
                                            JSONObject data = error.optJSONObject("data");
                                            if (data != null
                                                    && "SESSION_INVALID"
                                                            .equals(data.optString("code")))
                                                invalidate();
                                        }
                                    }));
            created.on(
                    "session_invalid",
                    args ->
                            main.post(
                                    () -> {
                                        if (socket == created) invalidate();
                                    }));
            for (String event :
                    new String[] {"new_message", "conversation_updated", "new_notification"})
                created.on(
                        event,
                        args ->
                                main.post(
                                        () -> {
                                            if (socket != created
                                                    || args.length == 0
                                                    || !(args[0] instanceof JSONObject)) return;
                                            JSONObject data = (JSONObject) args[0];
                                            dispatch(event, data);
                                            if ("new_notification".equals(event)) show(data, next);
                                        }));
            created.connect();
        } catch (java.net.URISyntaxException e) {
            dispatch("disconnected", null);
        }
    }

    private void invalidate() {
        SessionStore.clear(app);
        dispatch("session_invalid", null);
        Activity activity = resumed.get();
        if (activity != null && ApiUi.alive(activity))
            activity.startActivity(
                    new Intent(activity, SignInActivity.class)
                            .addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private void dispatch(String event, JSONObject data) {
        for (Listener l : new ArrayList<>(listeners)) l.onEvent(event, data);
    }

    void disconnect() {
        if (socket != null) {
            socket.off();
            socket.disconnect();
            socket = null;
        }
        token = null;
        catchingUp = false;
    }

    private void catchUp(String expected) {
        if (catchingUp) return;
        catchingUp = true;
        // Inbox is authoritative. Fetch unread recent notices after reconnect,
        // deduplicate per account/device; opening the inbox provides all pages.
        ApiClient.getApiService()
                .unreadNotifications("Bearer " + expected, 1, 100)
                .enqueue(
                        new retrofit2.Callback<ApiResponse<List<MobileData.Notice>>>() {
                            public void onResponse(
                                    retrofit2.Call<ApiResponse<List<MobileData.Notice>>> c,
                                    retrofit2.Response<ApiResponse<List<MobileData.Notice>>> r) {
                                if (!Objects.equals(expected, token)) return;
                                catchingUp = false;
                                if (r.isSuccessful()
                                        && r.body() != null
                                        && r.body().isSuccess()
                                        && r.body().getData() != null) {
                                    List<MobileData.Notice> rows =
                                            new ArrayList<>(r.body().getData());
                                    Collections.reverse(rows);
                                    for (MobileData.Notice n : rows)
                                        try {
                                            show(
                                                    new JSONObject(
                                                            new com.google.gson.Gson().toJson(n)),
                                                    expected);
                                        } catch (org.json.JSONException ignored) {
                                        }
                                } else if (r.code() == 401 || r.code() == 403) invalidate();
                            }

                            public void onFailure(
                                    retrofit2.Call<ApiResponse<List<MobileData.Notice>>> c,
                                    Throwable e) {
                                if (Objects.equals(expected, token)) catchingUp = false;
                            }
                        });
    }

    private String owner(String jwt) {
        try {
            return new JSONObject(
                            new String(
                                    android.util.Base64.decode(
                                            jwt.split("\\.")[1], android.util.Base64.URL_SAFE),
                                    java.nio.charset.StandardCharsets.UTF_8))
                    .optString("id");
        } catch (Exception e) {
            return "";
        }
    }

    private void show(JSONObject n, String expected) {
        if (!Objects.equals(expected, new TokenManager(app).getToken()) || n.optBoolean("is_read"))
            return;
        String id = n.optString("id"), owner = owner(expected);
        if (id.isEmpty() || owner.isEmpty()) return;
        android.content.SharedPreferences prefs =
                app.getSharedPreferences("notice_seen_" + owner, 0);
        Set<String> seen = new HashSet<>(prefs.getStringSet("ids", Collections.emptySet()));
        if (seen.contains(id)) return;
        boolean viewing =
                "chat".equals(n.optString("type"))
                        && Objects.equals(activeConversation, n.optString("reference_id"));
        if (!viewing) {
            NotificationManagerCompat manager = NotificationManagerCompat.from(app);
            if (!manager.areNotificationsEnabled()) return;
            if (Build.VERSION.SDK_INT >= 33
                    && androidx.core.content.ContextCompat.checkSelfPermission(
                                    app, android.Manifest.permission.POST_NOTIFICATIONS)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
            channels(app);
            PendingIntent open =
                    PendingIntent.getActivity(
                            app,
                            0,
                            new Intent(app, NotificationsActivity.class)
                                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification notice =
                    new NotificationCompat.Builder(app, "updates")
                            .setSmallIcon(R.drawable.ic_bell)
                            .setContentTitle(n.optString("title", "Global Success"))
                            .setContentText(n.optString("content", "Mở ứng dụng để xem."))
                            .setContentIntent(open)
                            .setAutoCancel(true)
                            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                            .build();
            try {
                manager.notify("notice-" + owner + "-" + id, 0, notice);
            } catch (SecurityException e) {
                return;
            }
        }
        seen.add(id);
        if (seen.size() > 1000) {
            List<String> sorted = new ArrayList<>(seen);
            sorted.sort((a, b) -> Long.compare(Long.parseLong(a), Long.parseLong(b)));
            seen = new HashSet<>(sorted.subList(sorted.size() - 800, sorted.size()));
        }
        prefs.edit().putStringSet("ids", seen).apply();
    }

    static void channels(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager m = c.getSystemService(NotificationManager.class);
            m.createNotificationChannel(
                    new NotificationChannel(
                            "updates",
                            "Tin nhắn và thông báo",
                            NotificationManager.IMPORTANCE_DEFAULT));
            m.createNotificationChannel(
                    new NotificationChannel(
                            "connection",
                            "Kết nối nhận thông báo",
                            NotificationManager.IMPORTANCE_LOW));
        }
    }

    public void onActivityStarted(Activity a) {
        visible++;
        refresh();
    }

    public void onActivityStopped(Activity a) {
        visible = Math.max(0, visible - 1);
        main.postDelayed(
                () -> {
                    if (visible == 0) refresh();
                },
                700);
    }

    public void onActivityCreated(Activity a, Bundle b) {}

    public void onActivityResumed(Activity a) {
        resumed = new java.lang.ref.WeakReference<>(a);
        if (!background
                && BackgroundNotificationService.enabled(app)
                && new TokenManager(app).isLoggedIn()) {
            try {
                androidx.core.content.ContextCompat.startForegroundService(
                        a, new Intent(a, BackgroundNotificationService.class));
            } catch (RuntimeException e) {
                BackgroundNotificationService.disable(app);
            }
        }
    }

    public void onActivityPaused(Activity a) {
        if (resumed.get() == a) resumed.clear();
    }

    public void onActivitySaveInstanceState(Activity a, Bundle b) {}

    public void onActivityDestroyed(Activity a) {}
}
