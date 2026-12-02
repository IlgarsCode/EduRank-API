package com.ilgarscode.edurank.repository;

import com.ilgarscode.edurank.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    /** Picks random questions in the database instead of loading all of them. */
    @Query(value = "select * from question order by random() limit :limit",
            nativeQuery = true)
    List<Question> findRandom(@Param("limit") int limit);
}
