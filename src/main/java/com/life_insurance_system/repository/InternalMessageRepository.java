package com.life_insurance_system.repository;

import com.life_insurance_system.model.InternalMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InternalMessageRepository extends JpaRepository<InternalMessage, Integer> {
}