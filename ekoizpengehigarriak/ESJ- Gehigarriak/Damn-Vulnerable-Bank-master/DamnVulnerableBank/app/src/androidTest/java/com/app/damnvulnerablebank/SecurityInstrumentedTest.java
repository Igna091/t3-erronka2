package com.app.damnvulnerablebank;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.security.NetworkSecurityPolicy;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SecurityInstrumentedTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test
    public void bankingActivitiesArePrivateAndCleartextIsBlocked() throws Exception {
        PackageManager manager = context.getPackageManager();
        ActivityInfo[] activities =
                manager.getPackageInfo(context.getPackageName(), PackageManager.GET_ACTIVITIES).activities;
        for (ActivityInfo activity : activities) {
            assertEquals(activity.name, activity.name.equals(SplashScreen.class.getName()), activity.exported);
        }
        assertFalse(NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted());
        assertFalse((context.getApplicationInfo().flags & ApplicationInfo.FLAG_ALLOW_BACKUP) != 0);
    }

    @Test
    public void legacyCredentialsAreRemovedAndNewSessionStaysInMemory() throws Exception {
        context.getSharedPreferences("jwt", Context.MODE_PRIVATE).edit()
                .putString("accesstoken", "legacy-test-token").commit();
        BankApi.removeLegacySession(context);
        try {
            JSONObject data = new JSONObject().put("accessToken", "memory-only-test-token").put("isAdmin", false);
            BankApi.acceptSession(new JSONObject().put("data", data));
            assertTrue(BankApi.hasSession());
            assertTrue(context.getSharedPreferences("jwt", Context.MODE_PRIVATE).getAll().isEmpty());
            assertFalse(context.getSharedPreferences("apiurl", Context.MODE_PRIVATE)
                    .contains("accesstoken"));
        } finally {
            BankApi.clearSession();
        }
        assertFalse(BankApi.hasSession());
    }
}
