package com.gathin.tvhome;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.pm.PackageManager;

import org.junit.Test;

/** quick_app_alert: the row shows only while the app is on. */
public class AppAlertTest {
    @Test
    public void everyDisabledStateHidesTheRow() {
        assertTrue(QuickSettingsActivity.isOff(PackageManager.COMPONENT_ENABLED_STATE_DISABLED));
        assertTrue(QuickSettingsActivity.isOff(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER));
        assertTrue(QuickSettingsActivity.isOff(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED));
    }

    @Test
    public void anEnabledAppKeepsTheRow() {
        assertFalse(QuickSettingsActivity.isOff(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT));
        assertFalse(QuickSettingsActivity.isOff(PackageManager.COMPONENT_ENABLED_STATE_ENABLED));
    }
}
