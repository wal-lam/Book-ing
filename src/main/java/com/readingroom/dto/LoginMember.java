package com.readingroom.dto;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.readingroom.domain.Member;

import lombok.Getter;

// 로그인에 성공하면 세션에 저장되는 회원 정보.
// CredentialsContainer를 구현하면 Spring Security가 로그인 확인이 끝난 직후 eraseCredentials()를 불러
// 비밀번호 해시를 지운다. 세션에는 비밀번호 없이 회원 정보만 남는다.
@Getter
public class LoginMember implements UserDetails, CredentialsContainer {

    private final Long id;
    private final String loginId;
    private String password; // 로그인 확인 뒤 지워야 하므로 final이 아니다
    private final String name;
    private final String role;

    public LoginMember(Member member) {
        this.id = member.getId();
        this.loginId = member.getLoginId();
        this.password = member.getPassword();
        this.name = member.getName();
        this.role = member.getRole();
    }

    // hasRole("ADMIN")은 "ROLE_ADMIN" 권한을 확인하므로 앞에 ROLE_을 붙인다
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getUsername() {
        return loginId;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public void eraseCredentials() {
        this.password = null;
    }
}
