package com.moewadeul.common.architecture.fixture.visibility.compliant.member.domain;

import java.util.List;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface LoginHistoryRepository extends Repository<Object, Long> {

    List<LoginFailure> findFailures(String email);

    List<LoginWindow.Entry> findWindows(String email);
}
