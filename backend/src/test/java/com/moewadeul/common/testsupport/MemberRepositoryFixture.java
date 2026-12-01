package com.moewadeul.common.testsupport;

import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.account.domain.Nickname;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/** member.account 밖의 테스트가 회원 엔티티를 저장하고 읽는 자리다. 운영 포트에 없는 조회는 JPQL로 읽는다. */
public class MemberRepositoryFixture {

    private final MemberRepository repository;
    private final EntityManager entityManager;
    private final TransactionTemplate transaction;

    public MemberRepositoryFixture(
            MemberRepository repository, EntityManager entityManager, TransactionTemplate transaction) {
        this.repository = repository;
        this.entityManager = entityManager;
        this.transaction = transaction;
    }

    public Member save(Member member) {
        return repository.save(member);
    }

    public Member saveAndFlush(Member member) {
        return transaction.execute(status -> {
            Member saved = repository.save(member);
            repository.flush();
            return saved;
        });
    }

    public Optional<Member> findById(Long id) {
        return repository.findById(id);
    }

    public Optional<Member> findByIdForUpdate(long id) {
        return repository.findByIdForUpdate(id);
    }

    public Optional<Member> findByEmail(String email) {
        return repository.findByEmail(email);
    }

    public boolean existsByEmail(String email) {
        return repository.existsByEmail(email);
    }

    public boolean existsByNickname(Nickname nickname) {
        return repository.existsByNickname(nickname);
    }

    public long count() {
        return entityManager
                .createQuery("SELECT COUNT(m) FROM Member m", Long.class)
                .getSingleResult();
    }

    public List<Member> findAll() {
        return entityManager.createQuery("SELECT m FROM Member m", Member.class).getResultList();
    }

    public List<Member> findAllById(Iterable<Long> ids) {
        return entityManager
                .createQuery("SELECT m FROM Member m WHERE m.id IN :ids", Member.class)
                .setParameter("ids", ids)
                .getResultList();
    }
}
