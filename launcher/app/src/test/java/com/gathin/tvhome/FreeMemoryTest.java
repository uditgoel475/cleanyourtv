package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.HashSet;

import org.junit.Test;

public class FreeMemoryTest {
    @Test
    public void sparesHomeTheKeyboardAndAccessibilityPackages() {
        assertEquals(new HashSet<>(Arrays.asList("com.gathin.tvhome", "com.google.android.inputmethod.latin",
                        "com.example.remote")),
                QuickSettingsActivity.keptPackages("com.gathin.tvhome",
                        "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME",
                        "com.gathin.tvhome/.InputKeyService:com.example.remote/.Helper"));
    }

    @Test
    public void unsetSettingsLeaveOnlyHome() {
        assertEquals(new HashSet<>(Arrays.asList("com.gathin.tvhome")),
                QuickSettingsActivity.keptPackages("com.gathin.tvhome", null, ""));
    }

    @Test
    public void aMalformedEntryIsIgnored() {
        assertEquals(new HashSet<>(Arrays.asList("com.gathin.tvhome")),
                QuickSettingsActivity.keptPackages("com.gathin.tvhome", "/nopackage", "garbage"));
    }
}
