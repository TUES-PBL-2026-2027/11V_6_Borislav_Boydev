package com.example.myapplication.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import com.example.myapplication.domain.device.DeviceCode;

import org.junit.Test;

public class DeviceCodeTest {

    @Test
    public void splitsIdAndSecret() {
        DeviceCode code = DeviceCode.parse("SIPY-4F2A-7K3M");
        assertEquals("SIPY-4F2A", code.deviceId());
        assertEquals("7K3M", code.secret());
    }

    @Test
    public void forgivesCaseSpacesAndMissingDashes() {
        assertEquals("SIPY-4F2A", DeviceCode.parse(" sipy 4f2a 7k3m ").deviceId());
        assertEquals("7K3M", DeviceCode.parse("SIPY4F2A7K3M").secret());
    }

    @Test
    public void rejectsOtherFormats() {
        assertNull(DeviceCode.parse(""));
        assertNull(DeviceCode.parse("SIPY-4F2A"));
        assertNull(DeviceCode.parse("ABCD-4F2A-7K3M"));
        assertNull(DeviceCode.parse("SIPY-4F2A-7K3M-1"));
    }

    @Test
    public void neverPrintsTheSecret() {
        assertFalse(DeviceCode.parse("SIPY-4F2A-7K3M").toString().contains("7K3M"));
    }
}
