package com.dms.faultagent.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.dms.faultagent.common.BusinessException;
import com.dms.faultagent.entity.AgentRepairProposal;
import com.dms.faultagent.entity.Device;
import com.dms.faultagent.entity.DeviceRepair;
import com.dms.faultagent.entity.ProposalStatus;
import com.dms.faultagent.mapper.AgentRepairProposalMapper;
import com.dms.faultagent.mapper.DeviceMapper;
import com.dms.faultagent.mapper.DeviceRepairMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 报修写入分两步：Agent 只能生成待确认提案；人工确认后才插入 device_repair。
 */
@Service
public class RepairProposalService {

    private final AgentRepairProposalMapper proposalMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceRepairMapper repairMapper;

    public RepairProposalService(AgentRepairProposalMapper proposalMapper, DeviceMapper deviceMapper,
                                 DeviceRepairMapper repairMapper) {
        this.proposalMapper = proposalMapper;
        this.deviceMapper = deviceMapper;
        this.repairMapper = repairMapper;
    }

    @Transactional
    public AgentRepairProposal propose(String sessionId, Long deviceId, String faultDesc, String reporter) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException("报修设备不存在");
        }
        if (faultDesc == null || faultDesc.isBlank()) {
            throw new BusinessException("故障描述不能为空");
        }
        AgentRepairProposal proposal = new AgentRepairProposal();
        proposal.setSessionId(sessionId);
        proposal.setDeviceId(deviceId);
        proposal.setFaultDesc(faultDesc.trim());
        proposal.setReporter(reporter == null || reporter.isBlank() ? "故障排查助手" : reporter.trim());
        proposal.setStatus(ProposalStatus.PENDING.getCode());
        proposal.setCreateTime(LocalDateTime.now());
        proposal.setUpdateTime(LocalDateTime.now());
        proposalMapper.insert(proposal);
        return proposal;
    }

    @Transactional
    public AgentRepairProposal confirm(Long proposalId) {
        AgentRepairProposal proposal = requirePending(proposalId);
        Device device = deviceMapper.selectById(proposal.getDeviceId());
        if (device == null) {
            throw new BusinessException("报修设备不存在");
        }
        DeviceRepair repair = new DeviceRepair();
        repair.setDeviceId(device.getId());
        repair.setDeptId(device.getDeptId());
        repair.setFaultDesc(proposal.getFaultDesc());
        repair.setRepairStatus(0);
        repair.setReporter(proposal.getReporter());
        repair.setCreateTime(LocalDateTime.now());
        repair.setUpdateTime(LocalDateTime.now());
        repairMapper.insert(repair);

        proposal.setStatus(ProposalStatus.CONFIRMED.getCode());
        proposal.setRepairId(repair.getId());
        proposal.setUpdateTime(LocalDateTime.now());
        proposalMapper.updateById(proposal);
        return proposal;
    }

    @Transactional
    public AgentRepairProposal reject(Long proposalId) {
        AgentRepairProposal proposal = requirePending(proposalId);
        proposal.setStatus(ProposalStatus.REJECTED.getCode());
        proposal.setUpdateTime(LocalDateTime.now());
        proposalMapper.updateById(proposal);
        return proposal;
    }

    public AgentRepairProposal get(Long id) {
        AgentRepairProposal proposal = proposalMapper.selectById(id);
        if (proposal == null) {
            throw new BusinessException("报修提案不存在");
        }
        return proposal;
    }

    public List<AgentRepairProposal> listBySession(String sessionId) {
        return proposalMapper.selectList(Wrappers.<AgentRepairProposal>lambdaQuery()
                .eq(AgentRepairProposal::getSessionId, sessionId)
                .orderByDesc(AgentRepairProposal::getId));
    }

    public List<AgentRepairProposal> listPending() {
        return proposalMapper.selectList(Wrappers.<AgentRepairProposal>lambdaQuery()
                .eq(AgentRepairProposal::getStatus, ProposalStatus.PENDING.getCode())
                .orderByDesc(AgentRepairProposal::getId));
    }

    private AgentRepairProposal requirePending(Long proposalId) {
        AgentRepairProposal proposal = get(proposalId);
        ProposalStatus status = ProposalStatus.fromCode(proposal.getStatus());
        switch (status) {
            case PENDING -> {
                return proposal;
            }
            case CONFIRMED -> throw new BusinessException("该提案已确认，不能重复写入工单");
            case REJECTED -> throw new BusinessException("该提案已拒绝");
            default -> throw new IllegalStateException("未处理的提案状态: " + status);
        }
    }
}
