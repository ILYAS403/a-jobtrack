package com.aijobassistant.repository;

import com.aijobassistant.entity.JobApplication;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {

    @Override
    @EntityGraph(attributePaths = "emails")
    List<JobApplication> findAll();
}
