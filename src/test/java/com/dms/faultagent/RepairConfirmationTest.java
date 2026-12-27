package com.dms.faultagent;

import com.dms.faultagent.agent.FaultTroubleshootingAgent;
import com.dms.faultagent.dto.ChatRequestDto;
import com.dms.faultagent.dto.ChatResponseDto;
import com.dms.faultagent.entity.AgentRepairProposal;
import com.dms.faultagent.entity.ProposalStatus;
import com.dms.faultagent.mapper.DeviceRepairMapper;
import com.dms.faultagent.service.DeviceLedgerService;
import com.dms.faultagent.service.RepairProposalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepairConfirmationTest {

    @Autowired
    private FaultTroubleshootingAgent agent;
    @Autowired
    private DeviceLedgerService ledgerService;
    @Autowired
    private RepairProposalService proposalService;
    @Autowired
    private DeviceRepairMapper repairMapper;

    @Test
    void proposalDoesNotInsertUntilHumanConfirms() {
        long before = ledgerService.countRepairs();

        ChatRequestDto request = new ChatRequestDto();
        request.setSessionId("confirm-session");
        request.setDeviceCode("SB-2024-0005");
        request.setMessage("宿舍空调不制冷，请提交报修");
        ChatResponseDto response = agent.chat(request);

        assertNotNull(response.getPendingProposalId());
        assertEquals(before, ledgerService.countRepairs());
        AgentRepairProposal pending = proposalService.get(response.getPendingProposalId());
        assertEquals(ProposalStatus.PENDING.getCode(), pending.getStatus());

        AgentRepairProposal confirmed = proposalService.confirm(pending.getId());
        assertEquals(ProposalStatus.CONFIRMED.getCode(), confirmed.getStatus());
        assertNotNull(confirmed.getRepairId());
        assertEquals(before + 1, ledgerService.countRepairs());
        assertNotNull(repairMapper.selectById(confirmed.getRepairId()));
        assertTrue(repairMapper.selectById(confirmed.getRepairId()).getFaultDesc().contains("报修")
                || repairMapper.selectById(confirmed.getRepairId()).getFaultDesc().contains("空调"));
    }

    @Test
    void rejectedProposalNeverWritesRepairTable() {
        long before = ledgerService.countRepairs();
        AgentRepairProposal proposal = proposalService.propose("reject-session", 5L, "门锁无法开锁", "测试");
        proposalService.reject(proposal.getId());
        assertEquals(before, ledgerService.countRepairs());
        assertEquals(ProposalStatus.REJECTED.getCode(), proposalService.get(proposal.getId()).getStatus());
    }
}
