package com.example.kaoyankg.repository;

import com.example.kaoyankg.entity.Department;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CollegeRepository extends Neo4jRepository<Department, String> {

    @Query("MATCH (u:University {name: $schoolName})-[:HAS_DEPARTMENT]->(d:Department) RETURN d")
    List<Department> findByProvinceName(@Param("schoolName") String schoolName);
}
