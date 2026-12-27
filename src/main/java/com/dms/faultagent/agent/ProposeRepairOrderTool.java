package com.dms.faultagent.agent;

import com.dms.faultagent.entity.AgentRepairProposal;
import com.dms.faultagent.entity.Device;
import com.dms.faultagent.llm.ToolDefinition;
import com.dms.faultagent.service.DeviceLedgerService;
import com.dms.faultagent.service.RepairProposalService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

@Component
public class ProposeRepairOrderTool implements AgentTool {

    private final DeviceLedgerService ledgerService;
    private final RepairProposalService proposalService;

    public ProposeRepairOrderTool(DeviceLedgerService ledgerService, RepairProposalService proposalService) {
        this.ledgerService = ledgerService;
        this.proposalService = proposalService;
    }

    @Override
    public String name() {
        return "propose_repair_order";
    }

    @Override
    public ToolDefinition definition() {
        return new ToolDefinition(
                name(),
                "仅生成待确认的报修提案，不会写入 device_repair。正式工单必须由人工确认后创建。",
                """
                        {"type":"object","properties":{
                          "deviceId":{"type":"integer"},
                          "deviceCode":{"type":"string"},
                          "faultDesc":{"type":"string"},
                          "reporter":{"type":"string"}
                        },"required":["faultDesc"]}
                        """
        );
    }

    @Override
    public String execute(String sessionId, JsonNode arguments) {
        Long deviceId = null;
        if (arguments.hasNonNull("deviceId")) {
            deviceId = arguments.get("deviceId").asLong();
        } else if (arguments.hasNonNull("deviceCode")) {
            Device device = ledgerService.findByCode(arguments.get("deviceCode").asText());
            if (device != null) {
                deviceId = device.getId();
            }
        }
        if (deviceId == null) {
            throw new IllegalArgumentException("propose_repair_order 需要有效的 deviceId 或 deviceCode");
        }
        Device device = ledgerService.requireById(deviceId);
        AgentRepairProposal proposal = proposalService.propose(
                sessionId,
                deviceId,
                arguments.path("faultDesc").asText(""),
                arguments.path("reporter").asText("故障排查助手")
        );
        return "已生成待确认提案 proposalId=" + proposal.getId()
                + "，设备 " + device.getDeviceCode() + " / " + device.getDeviceName()
                + "，故障：" + proposal.getFaultDesc()
                + "。当前状态=待确认，尚未插入 device_repair。";
    }
}
