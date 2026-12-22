package io.github.paulzzrx.libraryapi.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.paulzzrx.libraryapi.dto.MemberRequest;
import io.github.paulzzrx.libraryapi.dto.MemberResponse;
import io.github.paulzzrx.libraryapi.exception.BusinessRuleException;
import io.github.paulzzrx.libraryapi.exception.ResourceNotFoundException;
import io.github.paulzzrx.libraryapi.model.Member;
import io.github.paulzzrx.libraryapi.repository.LoanRepository;
import io.github.paulzzrx.libraryapi.repository.MemberRepository;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;

    public MemberService(MemberRepository memberRepository, LoanRepository loanRepository) {
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> findAll() {
        return memberRepository.findAll().stream()
                .map(MemberResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MemberResponse findById(Long id) {
        return MemberResponse.from(getMember(id));
    }

    @Transactional
    public MemberResponse create(MemberRequest request) {
        String email = normalizeEmail(request.email());
        if (memberRepository.existsByEmail(email)) {
            throw new BusinessRuleException("A member with email " + email + " already exists");
        }
        Member member = new Member(request.name(), email);
        return MemberResponse.from(memberRepository.save(member));
    }

    @Transactional
    public MemberResponse update(Long id, MemberRequest request) {
        Member member = getMember(id);
        String email = normalizeEmail(request.email());
        if (memberRepository.existsByEmailAndIdNot(email, id)) {
            throw new BusinessRuleException("A member with email " + email + " already exists");
        }
        member.setName(request.name());
        member.setEmail(email);
        return MemberResponse.from(memberRepository.save(member));
    }

    @Transactional
    public void delete(Long id) {
        Member member = getMember(id);
        if (loanRepository.existsByMemberId(id)) {
            throw new BusinessRuleException("Member has loan history and cannot be deleted");
        }
        memberRepository.delete(member);
    }

    private Member getMember(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member " + id + " not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
