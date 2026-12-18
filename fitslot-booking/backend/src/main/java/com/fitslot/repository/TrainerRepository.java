package com.fitslot.repository;

import com.fitslot.model.Trainer;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {
  @Override
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<Trainer> findById(Long id);

  List<Trainer> findAllByOrderByIdAsc();
}
