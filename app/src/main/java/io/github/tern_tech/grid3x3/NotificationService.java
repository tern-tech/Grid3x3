package io.github.tern_tech.grid3x3;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class NotificationService extends NotificationListenerService {
    static NotificationService instance;
    static Runnable onChange;   // set while the panel is open

    @Override
    public void onListenerConnected() {
        instance = this;
        changed();
    }

    @Override
    public void onListenerDisconnected() {
        instance = null;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification n) {
        changed();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification n) {
        changed();
    }

    private void changed() {
        if (onChange != null) onChange.run();
    }
}