package com.dms.faultagent;

import com.dms.faultagent.entity.Device;
import com.dms.faultagent.entity.DeviceRepair;
import com.dms.faultagent.service.DeviceLedgerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
class DeviceLedgerIntegrationTest {

    @Autowired
    private DeviceLedgerService ledgerService;

    @Test
    void readsRealDeviceCategoryAndRepairTables() {
        Device device = ledgerService.findByCode("SB-2024-0003");
        assertNotNull(device);
        assertEquals("教学台式计算机", device.getDeviceName());
        assertEquals("联想", device.getBrand());
        assertEquals("启天M450", device.getModel());
        assertEquals("台式计算机", device.getCategoryName());
        assertEquals(3, device.getStatus());

        List<DeviceRepair> repairs = ledgerService.repairHistory(device.getId(), 10);
        assertFalse(repairs.isEmpty());
        assertEquals("开机后显示器无信号，疑似显卡接触不良", repairs.getFirst().getFaultDesc());
    }
}
