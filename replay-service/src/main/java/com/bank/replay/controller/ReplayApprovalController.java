package com.bank.replay.controller;
import com.bank.replay.model.ReplayApprovalRequest;
import com.bank.replay.service.ReplayApprovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/replay-approvals")
@RequiredArgsConstructor
public class ReplayApprovalController {
  private final ReplayApprovalService service;
  @PostMapping
  public ResponseEntity<ReplayApprovalRequest> submit(@RequestBody ReplayApprovalRequest request) { return ResponseEntity.ok(service.submit(request)); }
  @PostMapping("/{id}/approve")
  public ResponseEntity<?> approve(@PathVariable Long id, @RequestParam String approver) { service.approve(id, approver); return ResponseEntity.ok().build(); }
  @PostMapping("/{id}/reject")
  public ResponseEntity<?> reject(@PathVariable Long id, @RequestParam String approver) { service.reject(id, approver); return ResponseEntity.ok().build(); }
  @GetMapping
  public ResponseEntity<?> list() { return ResponseEntity.ok(service.list()); }
}
