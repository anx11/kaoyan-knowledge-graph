package com.example.kaoyankg.repository;

import com.example.kaoyankg.entity.University;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SchoolRepository extends Neo4jRepository<University, String> {

    List<University> findAll();

    List<University> findByNameContaining(String name);
}
