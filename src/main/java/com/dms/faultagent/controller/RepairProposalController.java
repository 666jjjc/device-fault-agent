package com.dms.faultagent.controller;

import com.dms.faultagent.common.ApiResult;
import com.dms.faultagent.entity.AgentRepairProposal;
import com.dms.faultagent.service.RepairProposalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/repairs/proposals")
public class RepairProposalController {

    private final RepairProposalService proposalService;

    public RepairProposalController(RepairProposalService proposalService) {
        this.proposalService = proposalService;
    }

    @GetMapping
    public ApiResult<List<AgentRepairProposal>> pending() {
        return ApiResult.ok(proposalService.listPending());
    }

    @GetMapping("/{id}")
    public ApiResult<AgentRepairProposal> get(@PathVariable Long id) {
        return ApiResult.ok(proposalService.get(id));
    }

    @PostMapping("/{id}/confirm")
    public ApiResult<AgentRepairProposal> confirm(@PathVariable Long id) {
        return ApiResult.ok(proposalService.confirm(id));
    }

    @PostMapping("/{id}/reject")
    public ApiResult<AgentRepairProposal> reject(@PathVariable Long id) {
        return ApiResult.ok(proposalService.reject(id));
    }
}
