package splitter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    void deleteByDateLessThanEqual(LocalDate date);
}
