package com.dms.faultagent.controller;

import com.dms.faultagent.common.ApiResult;
import com.dms.faultagent.entity.Device;
import com.dms.faultagent.entity.DeviceRepair;
import com.dms.faultagent.service.DeviceLedgerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
public class DeviceQueryController {

    private final DeviceLedgerService ledgerService;

    public DeviceQueryController(DeviceLedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GetMapping
    public ApiResult<List<Device>> search(@RequestParam(required = false) String deviceCode,
                                          @RequestParam(required = false) String deviceName,
                                          @RequestParam(required = false) String keyword) {
        return ApiResult.ok(ledgerService.search(deviceCode, deviceName, keyword, 20));
    }

    @GetMapping("/{deviceCode}")
    public ApiResult<Device> byCode(@PathVariable String deviceCode) {
        return ApiResult.ok(ledgerService.findByCode(deviceCode));
    }

    @GetMapping("/{deviceCode}/repairs")
    public ApiResult<List<DeviceRepair>> repairs(@PathVariable String deviceCode) {
        Device device = ledgerService.findByCode(deviceCode);
        if (device == null) {
            return ApiResult.ok(List.of());
        }
        return ApiResult.ok(ledgerService.repairHistory(device.getId(), 20));
    }
}
