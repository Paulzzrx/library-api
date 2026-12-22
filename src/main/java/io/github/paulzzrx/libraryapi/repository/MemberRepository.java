package io.github.paulzzrx.libraryapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.paulzzrx.libraryapi.model.Member;

public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
