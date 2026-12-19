package com.parttimejobs.job.repository;

import com.parttimejobs.job.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    @Query("""
            select j from Job j
            where j.active = true
              and (:q is null or lower(j.title) like lower(concat('%', :q, '%'))
                   or lower(j.company) like lower(concat('%', :q, '%'))
                   or lower(j.description) like lower(concat('%', :q, '%')))
              and (:category is null or j.category = :category)
              and (:city is null or lower(j.city) like lower(concat('%', :city, '%')))
            order by j.postedAt desc
            """)
    List<Job> search(@Param("q") String q,
                     @Param("category") String category,
                     @Param("city") String city);

    @Query("select distinct j.category from Job j where j.active = true order by j.category")
    List<String> findDistinctCategories();

    @Query("select distinct j.city from Job j where j.active = true order by j.city")
    List<String> findDistinctCities();

    List<Job> findByPosterIdOrderByPostedAtDesc(Long posterId);

    List<Job> findAllByOrderByPostedAtDesc();
}
