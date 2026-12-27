package com.dms.faultagent.agent;

import com.dms.faultagent.entity.Device;
import com.dms.faultagent.llm.ToolDefinition;
import com.dms.faultagent.service.DeviceLedgerService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LookupDeviceTool implements AgentTool {

    private final DeviceLedgerService ledgerService;

    public LookupDeviceTool(DeviceLedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @Override
    public String name() {
        return "lookup_device";
    }

    @Override
    public ToolDefinition definition() {
        return new ToolDefinition(
                name(),
                "按设备编号、设备名称或关键字查询设备管理系统台账 device，并带出 device_category 分类名。",
                """
                        {"type":"object","properties":{
                          "deviceCode":{"type":"string","description":"设备编号，如 SB-2024-0003"},
                          "deviceName":{"type":"string","description":"设备名称"},
                          "keyword":{"type":"string","description":"编号、名称、品牌、型号或场所关键字"}
                        }}
                        """
        );
    }

    @Override
    public String execute(String sessionId, JsonNode arguments) {
        String deviceCode = text(arguments, "deviceCode");
        String deviceName = text(arguments, "deviceName");
        String keyword = text(arguments, "keyword");
        List<Device> devices = ledgerService.search(deviceCode, deviceName, keyword, 8);
        if (devices.isEmpty()) {
            return "台账中没有匹配的设备。";
        }
        StringBuilder sb = new StringBuilder("查询到 " + devices.size() + " 台设备：");
        for (Device device : devices) {
            sb.append("\n- deviceId=").append(device.getId())
                    .append("，").append(ledgerService.describe(device));
        }
        return sb.toString();
    }

    private static String text(JsonNode arguments, String field) {
        if (arguments == null || arguments.path(field).isMissingNode() || arguments.path(field).isNull()) {
            return null;
        }
        String value = arguments.path(field).asText();
        return value == null || value.isBlank() ? null : value;
    }
}
