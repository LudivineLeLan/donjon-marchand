package fr.epsi.donjon_marchand.repository;

import fr.epsi.donjon_marchand.entity.Commande;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommandeRepository extends JpaRepository<Commande, Long> {
}
