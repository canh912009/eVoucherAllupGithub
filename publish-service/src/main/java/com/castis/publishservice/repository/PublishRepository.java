package com.castis.publishservice.repository;

import com.castis.publishservice.entity.Publish;
import com.castis.publishservice.utils.status.PublishStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface PublishRepository extends JpaRepository<Publish, Long> {
    List<Publish> findByPublishStatusCodeAndUpdtDtBefore(PublishStatus publishStatusCode, Date cutoff);
}
