package com.dms.faultagent.agent;

import com.dms.faultagent.entity.Device;
import com.dms.faultagent.entity.DeviceRepair;
import com.dms.faultagent.llm.ToolDefinition;
import com.dms.faultagent.service.DeviceLedgerService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListRepairHistoryTool implements AgentTool {

    private final DeviceLedgerService ledgerService;

    public ListRepairHistoryTool(DeviceLedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @Override
    public String name() {
        return "list_repair_history";
    }

    @Override
    public ToolDefinition definition() {
        return new ToolDefinition(
                name(),
                "按设备主键查询 device_repair 历史维修工单，用于对照既往故障与处理结果。",
                """
                        {"type":"object","properties":{
                          "deviceId":{"type":"integer","description":"device 表主键"},
                          "deviceCode":{"type":"string","description":"若未知主键，可传设备编号"}
                        }}
                        """
        );
    }

    @Override
    public String execute(String sessionId, JsonNode arguments) {
        Long deviceId = null;
        if (arguments != null && arguments.hasNonNull("deviceId")) {
            deviceId = arguments.get("deviceId").asLong();
        } else if (arguments != null && arguments.hasNonNull("deviceCode")) {
            Device device = ledgerService.findByCode(arguments.get("deviceCode").asText());
            if (device == null) {
                return "未找到设备，无法查询维修工单。";
            }
            deviceId = device.getId();
        }
        if (deviceId == null) {
            throw new IllegalArgumentException("list_repair_history 需要 deviceId 或 deviceCode");
        }
        ledgerService.requireById(deviceId);
        List<DeviceRepair> repairs = ledgerService.repairHistory(deviceId, 10);
        return ledgerService.describeRepairs(repairs);
    }
}
