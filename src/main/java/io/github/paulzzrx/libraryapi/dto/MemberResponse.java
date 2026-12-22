package io.github.paulzzrx.libraryapi.dto;

import io.github.paulzzrx.libraryapi.model.Member;

/** What the API returns for a member. */
public record MemberResponse(Long id, String name, String email) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getName(), member.getEmail());
    }
}
