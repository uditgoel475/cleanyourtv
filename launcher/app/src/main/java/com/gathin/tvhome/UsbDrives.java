package com.gathin.tvhome;

import android.content.Context;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * inputs_usb_app: the USB drives the Inputs menu lists. A drive is storage, not a TV input, so TvInputManager never
 * reports one; StorageManager does, without any permission. On a TV every removable volume is a USB drive.
 */
final class UsbDrives {
    private UsbDrives() {}

    /** One row label per mounted removable volume, "TOSHIBA · USB". */
    static List<String> mounted(Context context) {
        List<String> labels = new ArrayList<>();
        StorageManager sm = context.getSystemService(StorageManager.class);
        if (sm == null) return labels;
        for (StorageVolume volume : sm.getStorageVolumes()) {
            if (volume.isPrimary() || !volume.isRemovable()) continue;
            String state = volume.getState();
            if (!Environment.MEDIA_MOUNTED.equals(state) && !Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)) continue;
            labels.add(label(volume.getDescription(context)));
        }
        return labels;
    }

    /** The drive's name then "USB", as "Apple TV · HDMI 1"; a name that already says USB ("SanDisk USB drive") stays. */
    static String label(CharSequence description) {
        String name = description == null ? "" : description.toString().trim();
        if (name.isEmpty()) return "USB";
        if (name.toUpperCase(Locale.ROOT).contains("USB")) return name;
        return name + " · USB";
    }
}
