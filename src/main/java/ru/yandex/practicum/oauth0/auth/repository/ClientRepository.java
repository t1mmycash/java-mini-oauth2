package ru.yandex.practicum.oauth0.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.yandex.practicum.oauth0.auth.model.Client;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, String> {

    @Query("SELECT c FROM Client c WHERE c.id = :clientId")
    Optional<Client> findByIdWithInfo(@Param("clientId") String clientId);

    boolean existsById(String clientId);
}
