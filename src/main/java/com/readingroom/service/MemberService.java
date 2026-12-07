package com.readingroom.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.readingroom.domain.AdminAction;
import com.readingroom.domain.Member;
import com.readingroom.dto.AdminActionResponse;
import com.readingroom.dto.MemberResponse;
import com.readingroom.dto.SignupRequest;
import com.readingroom.exception.BusinessException;
import com.readingroom.mapper.AdminActionMapper;
import com.readingroom.mapper.MemberMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberMapper memberMapper;
    private final PasswordEncoder passwordEncoder;
    private final AdminActionMapper adminActionMapper;

    public void signup(SignupRequest request) {
        if (!request.getPassword().equals(request.getPasswordConfirm())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "비밀번호가 일치하지 않습니다.");
        }

        if (memberMapper.countByLoginId(request.getLoginId()) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_LOGIN_ID", "이미 사용 중인 아이디입니다.");
        }

        Member member = new Member();
        member.setLoginId(request.getLoginId());
        member.setPassword(passwordEncoder.encode(request.getPassword()));
        member.setName(request.getName());
        member.setEmail(request.getEmail());

        memberMapper.insert(member);
    }

    public List<MemberResponse> getMembers() {
        LocalDateTime now = LocalDateTime.now();
        List<MemberResponse> members = memberMapper.findAll();
        for (MemberResponse member : members) {
            // 정지 기간이 지났으면 값이 남아 있어도 정지 아님
            member.setSuspended(member.getSuspendedUntil() != null && member.getSuspendedUntil().isAfter(now));
        }
        return members;
    }

    // days가 0이면 정지 해제, 1/3/7/30이면 지금부터 그 기간만큼 정지.
    // 정지 변경과 조치 기록 저장을 한 트랜잭션으로 묶는다
    @Transactional
    public void suspend(Long adminId, Long memberId, int days, String reason) {
        if (days != 0 && days != 1 && days != 3 && days != 7 && days != 30) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DAYS", "정지 기간은 1일, 3일, 7일, 30일 중에서 선택하세요.");
        }

        // 회원 행을 잠가 두 관리자가 동시에 처리하거나, 그 회원이 좌석을 배정받는 중이어도 순서대로 처리되게 한다
        Member member = memberMapper.findByIdForUpdate(memberId);
        if (member == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "존재하지 않는 회원입니다.");
        }
        if ("ADMIN".equals(member.getRole())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CANNOT_SUSPEND_ADMIN", "관리자는 이용 정지할 수 없습니다.");
        }

        LocalDateTime now = LocalDateTime.now().withNano(0);
        boolean suspended = member.getSuspendedUntil() != null && member.getSuspendedUntil().isAfter(now);
        // 정지 중이 아닌 회원을 해제하면 의미 없는 기록만 남으므로 막는다
        if (days == 0 && !suspended) {
            throw new BusinessException(HttpStatus.CONFLICT, "MEMBER_NOT_SUSPENDED", "이용 정지 중인 회원이 아닙니다.");
        }

        if (days == 0) {
            member.setSuspendedUntil(null);
        } else {
            member.setSuspendedUntil(now.plusDays(days));
        }
        memberMapper.updateSuspendedUntil(member);

        AdminAction action = new AdminAction();
        action.setAdminId(adminId);
        action.setActionType(days == 0 ? "UNSUSPEND" : "SUSPEND");
        action.setMemberId(memberId);
        action.setSuspendDays(days == 0 ? null : days);
        action.setReason(reason.trim());
        action.setCreatedAt(now);
        adminActionMapper.insert(action);
    }

    public List<AdminActionResponse> getRecentActions() {
        return adminActionMapper.findRecent();
    }
}
