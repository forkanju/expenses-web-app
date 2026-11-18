package com.forkan.expenses.trip.controller;

import com.forkan.expenses.trip.dto.InvitationClaimResponse;
import com.forkan.expenses.trip.dto.InvitationPreviewResponse;
import com.forkan.expenses.trip.dto.TripInvitationRequest;
import com.forkan.expenses.trip.dto.TripInvitationResponse;
import com.forkan.expenses.trip.dto.TripMemberAddRequest;
import com.forkan.expenses.trip.dto.TripMemberResponse;
import com.forkan.expenses.trip.dto.TripMemberUpdateRequest;
import com.forkan.expenses.trip.service.TripMemberService;
import com.forkan.expenses.trip.service.TripSecurityService;
import com.forkan.expenses.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripMemberController {

    private final TripMemberService memberService;
    private final TripSecurityService securityService;

    public TripMemberController(TripMemberService memberService, TripSecurityService securityService) {
        this.memberService = memberService;
        this.securityService = securityService;
    }

    @GetMapping("/{tripId}/members")
    public ResponseEntity<List<TripMemberResponse>> getMembers(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(memberService.getMembers(tripId, user.getId()));
    }

    @PostMapping("/{tripId}/members")
    public ResponseEntity<TripMemberResponse> addMember(@PathVariable Long tripId,
                                                        @Valid @RequestBody TripMemberAddRequest request) {
        User user = securityService.getCurrentDbUser();
        TripMemberResponse response = memberService.addMember(tripId, request, user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{tripId}/members/{memberId}")
    public ResponseEntity<TripMemberResponse> updateMember(@PathVariable Long tripId,
                                                           @PathVariable Long memberId,
                                                           @Valid @RequestBody TripMemberUpdateRequest request) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(memberService.updateMember(tripId, memberId, request, user.getId()));
    }

    @DeleteMapping("/{tripId}/members/{memberId}")
    public ResponseEntity<Void> removeMember(@PathVariable Long tripId,
                                             @PathVariable Long memberId) {
        User user = securityService.getCurrentDbUser();
        memberService.removeMember(tripId, memberId, user.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{tripId}/invitations")
    public ResponseEntity<TripInvitationResponse> createInvitation(@PathVariable Long tripId,
                                                                   @Valid @RequestBody TripInvitationRequest request) {
        User user = securityService.getCurrentDbUser();
        TripInvitationResponse response = memberService.createInvitation(tripId, request, user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{tripId}/invitations")
    public ResponseEntity<List<TripInvitationResponse>> getPendingInvitations(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(memberService.getPendingInvitations(tripId, user.getId()));
    }

    @DeleteMapping("/{tripId}/invitations/{invitationId}")
    public ResponseEntity<Void> cancelInvitation(@PathVariable Long tripId,
                                                 @PathVariable Long invitationId) {
        User user = securityService.getCurrentDbUser();
        memberService.cancelInvitation(tripId, invitationId, user.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/invitations/{token}")
    public ResponseEntity<InvitationPreviewResponse> previewInvitation(@PathVariable String token) {
        Long currentUserId = null;
        try {
            User user = securityService.getCurrentDbUser();
            currentUserId = user.getId();
        } catch (Exception ignored) {
            // Allows unauthenticated preview before login
        }
        return ResponseEntity.ok(memberService.previewInvitation(token, currentUserId));
    }

    @PostMapping("/invitations/{token}/accept")
    public ResponseEntity<InvitationClaimResponse> acceptInvitation(@PathVariable String token) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(memberService.acceptInvitation(token, user.getId()));
    }

    @PostMapping("/invitations/{token}/decline")
    public ResponseEntity<Void> declineInvitation(@PathVariable String token) {
        User user = securityService.getCurrentDbUser();
        memberService.declineInvitation(token, user.getId());
        return ResponseEntity.noContent().build();
    }
}
