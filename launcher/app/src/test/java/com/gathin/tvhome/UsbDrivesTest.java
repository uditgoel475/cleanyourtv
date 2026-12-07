package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UsbDrivesTest {
    @Test
    public void aVolumeLabelGetsUsbAfterIt() {
        assertEquals("TOSHIBA · USB", UsbDrives.label("TOSHIBA"));
    }

    @Test
    public void aNameThatSaysUsbStays() {
        assertEquals("SanDisk USB drive", UsbDrives.label("SanDisk USB drive"));
        assertEquals("USB drive", UsbDrives.label(" USB drive "));
    }

    @Test
    public void noNameReadsUsb() {
        assertEquals("USB", UsbDrives.label(null));
        assertEquals("USB", UsbDrives.label("  "));
    }
}
